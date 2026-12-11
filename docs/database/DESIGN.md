# `go-ecommerce` — PostgreSQL 19 Database Architecture

- **Business Model:** B2C single-brand store (Egypt, EGP, VAT-inclusive 14% pricing, Cash on Delivery + Paymob/Fawry)
- **Database Engine:** PostgreSQL 19 (native `uuidv7()`)
- **Scale Target:** 10,000 SKUs · 50,000 orders/month (~1.1 orders/min average; designed for 20–50× flash-sale bursts)
- **Framework:** Spring Boot 4.2 / Java 21 (`flyway-database-postgresql` + `spring.jpa.hibernate.ddl-auto=validate`)

---

## Phase 1: Domain & Edge-Case Analysis

### Core Bounded Contexts

| Context | Tables |
|---|---|
| Identity | `governorates`, `users`, `user_addresses` |
| Catalog | `categories`, `tax_categories`, `products`, `product_categories`, `attributes`, `attribute_values`, `product_attributes`, `product_variants`, `variant_attribute_values`, `product_media` |
| Tax & Promotions | `tax_rates`, `promotions`, `promotion_redemptions` |
| Carts | `carts`, `cart_items` |
| Inventory | `inventory_levels`, `inventory_reservations`, `inventory_movements` (partitioned) |
| Orders & Fulfilment | `orders`, `order_items`, `order_discounts`, `order_status_transitions`, `order_status_history`, `shipments`, `shipment_items`, `returns`, `return_items` |
| Payments & Integration | `payments`, `refunds`, `payment_transactions`, `payment_webhook_events`, `idempotency_keys`, `outbox_events` |

### 1. Product Catalog & Variants (No Sparse Tables)

A wide `product_variants` table with nullable `size`, `color`, `material` columns becomes sparse and requires DDL migrations for new attributes. Conversely, pure `JSONB` lacks controlled vocabularies (`"Red"` vs `"red "`), weak facet selectivity, and no foreign-key integrity.

We use a **hybrid relational + JSONB** design (`V3__catalog.sql`):
- **`attributes` & `attribute_values`**: controlled vocabulary shared across the catalog (`color -> black, white, navy`, `size -> s, m, l`).
- **`product_attributes(product_id, attribute_id)`**: declares which axes a product varies on (T-shirt varies on `color × size`; mug varies on `color` only).
- **`variant_attribute_values(variant_id, product_id, attribute_id, attribute_value_id)`**:
  - `PRIMARY KEY (variant_id, attribute_id)` ensures at most one value per axis per variant.
  - Composite FK `(product_id, attribute_id) -> product_attributes` prevents assigning an undeclared axis to a variant.
  - Composite FK `(attribute_id, attribute_value_id) -> attribute_values` prevents invalid pairings such as `size = red`.
- **`product_variants.option_signature`**: trigger-maintained canonical string (e.g. `color=navy;size=l`), guarded by `DEFERRABLE INITIALLY DEFERRED UNIQUE (product_id, option_signature)` so duplicate option combinations are impossible.
- **`products.specs JSONB`**: holds long-tail descriptive specs (fabric GSM, care instructions, dishwasher safety) indexed with GIN `jsonb_path_ops`.

### 2. Historical Immutability

Orders never `JOIN` back to the live catalog or address book for commercial history (`V7__orders_fulfillment_returns.sql`):
- **`order_items` snapshots**: `sku`, `product_title`, `variant_title`, `attributes_snapshot`, `image_url`, `unit_list_price`, `unit_price`, `quantity`, `discount_total`, `tax_category_code`, `tax_rate`, `tax_amount`, `line_total`. `variant_id` is `ON DELETE RESTRICT` and used solely for analytics and restocking.
- **`orders` snapshots**: `customer_email`, `customer_phone`, `shipping_address JSONB`, `billing_address JSONB`, `subtotal`, `discount_total`, `shipping_total`, `tax_total`, `grand_total`.
- **Database-enforced immutability**:
  - `trg_order_items_immutable` (`forbid_order_item_snapshot_update()`) rejects any `UPDATE` touching snapshot columns; only `quantity_shipped`, `quantity_cancelled`, and `quantity_returned` may change.
  - `trg_order_items_no_delete` forbids deleting order lines.
  - `trg_orders_immutable` (`forbid_order_snapshot_update()`) freezes totals, customer details, and addresses after insertion.
  - `tax_rates` uses `EXCLUDE USING gist (tax_category_id WITH =, country_code WITH =, tstzrange(valid_from, valid_to, '[)') WITH &&)` (`V4__tax_and_promotions.sql`) so rate changes close old windows (`valid_to`) and insert new rows rather than mutating past rates.
- **VAT-inclusive arithmetic checks**:
  - Prices are stored in **piasters (`BIGINT`, 1 EGP = 100 pt)** and include 14% Egyptian VAT.
  - VAT is extracted per line: `tax_amount = round(line_total * tax_rate / (1 + tax_rate))`.
  - `grand_total = subtotal - discount_total + shipping_total`.
  - A `DEFERRABLE INITIALLY DEFERRED` constraint trigger (`verify_order_totals()`) verifies at `COMMIT` that every order has at least one item and that cached order totals match the sum of `order_items`.

### 3. Inventory & Concurrency (Preventing Overselling)

`inventory_levels` (`V6__inventory.sql`) models a single stock location with a generated `available` column and hard database invariants:

```sql
available INT GENERATED ALWAYS AS (on_hand - reserved) STORED,
CONSTRAINT ck_inventory_non_negative CHECK (on_hand >= 0 AND reserved >= 0),
CONSTRAINT ck_inventory_no_oversell  CHECK (reserved <= on_hand)
```

- **Two-phase reservation flow**:
  1. **Add to cart**: touches no stock.
  2. **Begin checkout**: locks rows deterministically (`ORDER BY variant_id`) with an atomic conditional update (`UPDATE inventory_levels SET reserved = reserved + :q WHERE variant_id = :v AND available >= :q`) and inserts `inventory_reservations` (`expires_at = now() + 15 min`).
  3. **Payment capture / COD confirm**: locks `inventory_levels` `FOR UPDATE ORDER BY variant_id`, decrements `on_hand` (and `reserved` if reserved), marks reservations `committed`, and appends to `inventory_movements`.
  4. **Expiry sweeper**: `SELECT ... FROM inventory_reservations WHERE status = 'active' AND expires_at < now() FOR UPDATE SKIP LOCKED LIMIT 500` prevents worker contention.
- **Audit ledger**: `inventory_movements` is an append-only (`forbid_mutation()` trigger) monthly-partitioned ledger of every stock delta (`initial_stock`, `sale`, `reservation`, `return_restock`, `cod_refused`, etc.).

### 4. Cart, Login-Required Checkout & Order State Machine

- **Guest carts & login merge (`V5__carts.sql`)**:
  - Guests browse using `carts.guest_token`.
  - **Login-required checkout** is enforced at three DB layers:
    1. `orders.user_id BIGINT NOT NULL REFERENCES users(id)`
    2. `carts` constraint `ck_carts_login_required CHECK (status <> 'converted' OR user_id IS NOT NULL)`
    3. Trigger `ensure_order_user_active` on `orders` rejecting users whose `status <> 'active'`.
  - On login, `merge_guest_cart(guest_cart_id, user_id)` locks both carts `FOR UPDATE`, re-owns the guest cart if the user has no active cart, or merges items via `INSERT ... ON CONFLICT (cart_id, variant_id) DO UPDATE SET quantity = LEAST(..., 99)` and marks the guest cart `merged`.
- **Order state machine (`V7__orders_fulfillment_returns.sql`)**:
  - Lifecycle `orders.status` is decoupled from `orders.payment_status`.
  - Allowed edges are stored in `order_status_transitions` and enforced by `enforce_order_status_transition()`. Every transition is logged to append-only `order_status_history`.
  - **COD**: transitions `pending_payment -> confirmed` while `payment_status = 'unpaid'`; if refused at the door, transitions `shipped -> returned_to_sender -> closed` and restocks inventory.
  - **Partial shipments & returns**: `shipments` / `shipment_items` and `returns` / `return_items` automatically increment `order_items.quantity_shipped` and `quantity_returned` via `bump_order_item_counters()`, bounded by `CHECK (quantity_shipped + quantity_cancelled <= quantity)` and `CHECK (quantity_returned <= quantity_shipped)`.

### 5. Payments & Three-Layer Idempotency

`V8__payments_and_integration.sql` separates `orders` (1) -> `payments` (N) -> `payment_transactions` (N):
- **Retries & split tenders**: a failed Paymob attempt remains on `payments` while a retry creates a new `payments` row; split tenders (e.g. `store_credit` + Paymob `card`) simply create two `payments` rows under the same `order_id`.
- **Partial refunds across split tenders**: `refunds` represents the order-level refund (optionally linked to a `return_id`), while `payment_transactions` (`type = 'refund', refund_id = ...`) allocates the refund across one or more `payments` rows. `ck_payments_amounts` guarantees `amount_refunded <= amount_captured <= amount_authorized <= amount_requested`.
- **Three-layer idempotency**:
  1. `idempotency_keys(scope, key)` for API request deduplication.
  2. `UNIQUE (idempotency_key)` on `orders` (`checkout_idempotency_key`), `payments`, and `payment_transactions`.
  3. `payment_webhook_events` `UNIQUE (provider, event_id)` for `INSERT ... ON CONFLICT DO NOTHING`.

---

## Phase 2: Architecture Trade-offs

### Normalization vs. Intentional Denormalization

| Area | Strategy | Rationale |
|---|---|---|
| Catalog, attributes, inventory, payments ledger | **3NF** | Source of truth; prevents update anomalies and orphan states |
| `order_items` snapshots, `orders` JSONB addresses | **Denormalized (immutable)** | Legal/accounting accuracy independent of future catalog or profile edits |
| `orders` cached totals, `payments` cached amounts | **Cached + `CHECK` / deferred trigger** | O(1) order list queries and O(1) refundable-balance checks under row lock |
| `inventory_levels.available` | **`GENERATED ALWAYS ... STORED`** | Indexable (`ix_inventory_levels_low_stock`), impossible to drift |
| `products.specs` | **`JSONB` + GIN** | Long-tail descriptive metadata without schema churn |
| `products.search_vector` | **Generated `tsvector` (`simple`) + GIN** | Supports mixed Arabic/English queries natively at 10k SKUs |
| Status columns | **`TEXT` + `CHECK`** | Trivial to add/remove states in migrations vs `CREATE TYPE ... ENUM` |

### Primary Key Strategy

- **Internal PK:** `BIGINT GENERATED ALWAYS AS IDENTITY` across all tables (8 bytes, sequential B-tree inserts, compact FKs/indexes, clean JPA `Long` mapping).
- **Public ID:** `public_id UUID NOT NULL DEFAULT uuidv7() UNIQUE` on externally exposed aggregates (`users`, `carts`, `orders`, `shipments`, `returns`, `payments`, `refunds`, `outbox_events`). Non-enumerable in URLs and time-ordered (avoiding UUIDv4 B-tree fragmentation).
- **Support ID:** `orders.order_number` (`GO-YYYY-000001`) backed by `order_number_seq`.

### Partitioning Strategy

- **Partitioned now (`V6`):** `inventory_movements` (`PARTITION BY RANGE (created_at)` monthly, PK `(id, created_at)`), maintained via `ensure_monthly_partitions()`. High write rate, append-only, no inbound FKs.
- **Not partitioned now:** `orders` (~600k/year) and `order_items` (~1.8M/year) stay single-table to keep `UNIQUE` constraints and FKs simple.
- **10× candidates:** `payment_webhook_events`, `order_status_history`, and `outbox_events` (drop old partitions instead of `DELETE` vacuum bloat); `orders` by `placed_at` only if exceeding 50M+ rows.

### Composite & Partial Indexes (High-Read Paths)

- **User order history (covering index-only scan):** `ix_orders_user_history ON orders (user_id, placed_at DESC) INCLUDE (public_id, order_number, status, payment_status, grand_total)`
- **Facet filtering:** `ix_vav_value_variant ON variant_attribute_values (attribute_value_id, variant_id)`
- **Category browsing:** `ix_product_categories_category (category_id, product_id)` + `ix_products_active_published (published_at DESC) WHERE status = 'active'`
- **Fulfilment queue:** `ix_orders_fulfilment_queue (placed_at) WHERE status IN ('confirmed', 'partially_shipped')`
- **Reservation expiry sweeper:** `ix_reservations_active_expiry (expires_at) WHERE status = 'active'`
- **Outbox polling:** `ix_outbox_unpublished (id) WHERE published_at IS NULL`
- **Every FK column** has an explicit index (PostgreSQL does not auto-index referencing columns).

---

## Phase 3: Entity-Relationship Summary & 10× Bottlenecks

```mermaid
erDiagram
    USERS ||--o{ USER_ADDRESSES : has
    USERS ||--o{ CARTS : owns
    USERS ||--o{ ORDERS : places
    CATEGORIES ||--o{ CATEGORIES : parent_of
    CATEGORIES ||--o{ PRODUCT_CATEGORIES : groups
    PRODUCTS ||--o{ PRODUCT_CATEGORIES : in
    TAX_CATEGORIES ||--o{ PRODUCTS : taxes
    TAX_CATEGORIES ||--o{ TAX_RATES : has
    PRODUCTS ||--o{ PRODUCT_ATTRIBUTES : varies_on
    ATTRIBUTES ||--o{ PRODUCT_ATTRIBUTES : used_by
    ATTRIBUTES ||--o{ ATTRIBUTE_VALUES : has
    PRODUCTS ||--|{ PRODUCT_VARIANTS : has
    PRODUCTS ||--o{ PRODUCT_MEDIA : shows
    PRODUCT_VARIANTS ||--o{ VARIANT_ATTRIBUTE_VALUES : defined_by
    ATTRIBUTE_VALUES ||--o{ VARIANT_ATTRIBUTE_VALUES : selected_in
    PRODUCT_VARIANTS ||--|| INVENTORY_LEVELS : stocked_as
    PRODUCT_VARIANTS ||--o{ INVENTORY_RESERVATIONS : reserved_by
    PRODUCT_VARIANTS ||--o{ INVENTORY_MOVEMENTS : moved_in
    CARTS ||--o{ CART_ITEMS : contains
    PRODUCT_VARIANTS ||--o{ CART_ITEMS : added_as
    CARTS ||--o{ INVENTORY_RESERVATIONS : holds
    ORDERS ||--|{ ORDER_ITEMS : contains
    PRODUCT_VARIANTS ||--o{ ORDER_ITEMS : snapshot_of
    ORDERS ||--o{ ORDER_DISCOUNTS : applies
    PROMOTIONS ||--o{ ORDER_DISCOUNTS : source_of
    PROMOTIONS ||--o{ PROMOTION_REDEMPTIONS : redeemed
    ORDERS ||--o{ ORDER_STATUS_HISTORY : logs
    ORDERS ||--o{ SHIPMENTS : fulfilled_by
    SHIPMENTS ||--|{ SHIPMENT_ITEMS : contains
    ORDER_ITEMS ||--o{ SHIPMENT_ITEMS : shipped_as
    ORDERS ||--o{ RETURNS : has
    RETURNS ||--|{ RETURN_ITEMS : contains
    ORDER_ITEMS ||--o{ RETURN_ITEMS : returned_as
    ORDERS ||--o{ PAYMENTS : paid_by
    PAYMENTS ||--o{ PAYMENT_TRANSACTIONS : ledger
    ORDERS ||--o{ REFUNDS : refunded_by
    RETURNS |o--o{ REFUNDS : triggers
    REFUNDS |o--o{ PAYMENT_TRANSACTIONS : allocated_as
```

### Top 3 Scaling Bottlenecks at 10× Traffic (500k orders/month)

1. **Hot-row lock contention on `inventory_levels` during flash sales / White Friday drops**
   - *Mitigation:* Keep lock hold times sub-millisecond (never perform PSP HTTP calls inside an inventory-locking transaction); maintain deterministic `ORDER BY variant_id` lock ordering; shard viral SKUs into $N$ stock buckets (`bucket_id` added to PK) selected randomly with fallback; gate extreme product drops behind Redis atomic counters with PostgreSQL as the async-reconciled system of record.
2. **Read saturation on catalog, facets, and full-text search**
   - *Mitigation:* Offload storefront catalog reads to PostgreSQL streaming read replicas; introduce a denormalized `product_listing` materialized view or feed OpenSearch/Meilisearch via `outbox_events`; place PgBouncer (transaction pooling mode) in front of PostgreSQL to absorb connection spikes.
3. **Table & index bloat in high-churn and append-only tables**
   - *Mitigation:* Extend monthly partitioning (`pg_partman` / `ensure_monthly_partitions()`) to `payment_webhook_events`, `order_status_history`, and `outbox_events` for zero-vacuum `DROP PARTITION` retention; purge `abandoned`/`merged` carts older than 30 days; tune `autovacuum_vacuum_scale_factor` lower on `inventory_levels`, `inventory_reservations`, and `carts` (already configured with `fillfactor = 85` for HOT updates).

---

## Migration & Verification Layout

| File | Purpose |
|---|---|
| `src/main/resources/db/migration/V1__extensions_and_helpers.sql` | Extensions (`citext`, `pg_trgm`, `btree_gist`), `eg_mobile` domain, helper triggers, partition helper, `order_number_seq` |
| `src/main/resources/db/migration/V2__identity.sql` | 27 Egyptian `governorates`, `users`, `user_addresses` |
| `src/main/resources/db/migration/V3__catalog.sql` | Categories, tax categories, products, attributes, variants, `option_signature` trigger, media |
| `src/main/resources/db/migration/V4__tax_and_promotions.sql` | Non-overlapping `tax_rates` (14% EG VAT seeded), `promotions` |
| `src/main/resources/db/migration/V5__carts.sql` | `carts`, `cart_items`, `merge_guest_cart()` |
| `src/main/resources/db/migration/V6__inventory.sql` | `inventory_levels`, `inventory_reservations`, partitioned `inventory_movements` |
| `src/main/resources/db/migration/V7__orders_fulfillment_returns.sql` | `orders`, `order_items`, immutability & state-machine triggers, `shipments`, `returns`, `promotion_redemptions` |
| `src/main/resources/db/migration/V8__payments_and_integration.sql` | `payments`, `refunds`, `payment_transactions`, `payment_webhook_events`, `idempotency_keys`, `outbox_events` |
| `db/scripts/01_seed.sql` | Sample Egyptian users, 3 products / 17 SKUs, stock, promo, carts |
| `db/scripts/02_checkout_concurrency_test.sql` | Card & COD checkouts + negative constraint assertions |
| `db/scripts/03_immutability_test.sql` | Catalog price/title/VAT mutation vs preserved order snapshots |
| `db/scripts/04_cart_merge_and_lifecycle_test.sql` | Cart merge, partial shipments, RMA return, split payment/refund, COD refusal |
| `db/scripts/05_race_session_a.sql` & `05_race_session_b.sql` | Two-session parallel oversell race on 1-unit SKU (`TSH-NVY-L`) |
| `db/scripts/run-db-tests.ps1` | End-to-end automated runner against PostgreSQL 19 |
