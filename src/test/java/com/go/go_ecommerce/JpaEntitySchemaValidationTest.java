package com.go.go_ecommerce;

import static org.assertj.core.api.Assertions.assertThat;

import com.go.go_ecommerce.cart.entity.Cart;
import com.go.go_ecommerce.catalog.entity.Attribute;
import com.go.go_ecommerce.catalog.entity.AttributeValue;
import com.go.go_ecommerce.catalog.entity.Category;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductMedia;
import com.go.go_ecommerce.catalog.entity.ProductStatus;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.fulfillment.entity.Return;
import com.go.go_ecommerce.fulfillment.entity.ReturnItemReason;
import com.go.go_ecommerce.fulfillment.entity.Shipment;
import com.go.go_ecommerce.fulfillment.entity.ShipmentStatus;
import com.go.go_ecommerce.fulfillment.entity.ShippingCarrier;
import com.go.go_ecommerce.identity.entity.Governorate;
import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.identity.entity.UserAddress;
import com.go.go_ecommerce.identity.entity.UserStatus;
import com.go.go_ecommerce.integration.entity.IdempotencyKey;
import com.go.go_ecommerce.integration.entity.OutboxEvent;
import com.go.go_ecommerce.inventory.entity.InventoryLevel;
import com.go.go_ecommerce.inventory.entity.InventoryReservation;
import com.go.go_ecommerce.order.entity.Order;
import com.go.go_ecommerce.order.entity.OrderAddressSnapshot;
import com.go.go_ecommerce.order.entity.OrderItem;
import com.go.go_ecommerce.order.entity.OrderPaymentStatus;
import com.go.go_ecommerce.order.entity.OrderStatus;
import com.go.go_ecommerce.order.entity.OrderStatusHistory;
import com.go.go_ecommerce.order.entity.OrderStatusTransition;
import com.go.go_ecommerce.order.entity.PaymentMethodSummary;
import com.go.go_ecommerce.payment.entity.Payment;
import com.go.go_ecommerce.payment.entity.PaymentMethod;
import com.go.go_ecommerce.payment.entity.PaymentProvider;
import com.go.go_ecommerce.payment.entity.PaymentStatus;
import com.go.go_ecommerce.payment.entity.PaymentTransaction;
import com.go.go_ecommerce.payment.entity.PaymentTransactionStatus;
import com.go.go_ecommerce.payment.entity.PaymentTransactionType;
import com.go.go_ecommerce.payment.entity.PaymentWebhookEvent;
import com.go.go_ecommerce.payment.entity.Refund;
import com.go.go_ecommerce.payment.entity.RefundStatus;
import com.go.go_ecommerce.payment.entity.WebhookProvider;
import com.go.go_ecommerce.pricing.entity.Promotion;
import com.go.go_ecommerce.pricing.entity.PromotionRedemption;
import com.go.go_ecommerce.pricing.entity.PromotionType;
import com.go.go_ecommerce.pricing.entity.TaxCategory;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class JpaEntitySchemaValidationTest {

    @Autowired
    private EntityManager em;

    @Test
    void validatesAll36EntitiesAgainstFlywaySchema() {
        assertThat(em.getEntityManagerFactory().getMetamodel().getEntities()).hasSize(36);

        List<OrderStatusTransition> transitions =
                em.createQuery("SELECT t FROM OrderStatusTransition t", OrderStatusTransition.class)
                        .getResultList();
        assertThat(transitions).isNotEmpty();
    }

    @Test
    void persistsFullDomainLifecycleAndSynchronizesDatabaseGeneratedValues() {
        // 1. Identity (CITEXT, eg_mobile, uuidv7() public_id, seeded Governorate)
        Governorate cairo = em.find(Governorate.class, "cairo");
        assertThat(cairo).isNotNull();

        User user = User.builder()
                .email("jpa.blueprint.test@example.eg")
                .phone("+201099887766")
                .passwordHash("$2a$12$testHashValueForPersistenceCheck")
                .firstName("Mariam")
                .lastName("Adel")
                .status(UserStatus.ACTIVE)
                .build();
        em.persist(user);
        em.flush();

        assertThat(user.getId()).isNotNull();
        assertThat(user.getPublicId()).isNotNull();
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isNotNull();

        UserAddress address = UserAddress.builder()
                .user(user)
                .label("Home")
                .recipientName("Mariam Adel")
                .phone("+201099887766")
                .governorate(cairo)
                .city("New Cairo")
                .district("Fifth Settlement")
                .street("90th Street")
                .building("12B")
                .floor("2")
                .apartment("204")
                .postalCode("11835")
                .defaultAddress(true)
                .build();
        em.persist(address);

        // 2. Catalog + TaxCategory + Trigger-maintained option_signature + Shared-PK InventoryLevel
        TaxCategory standardVat = em.createQuery(
                        "SELECT tc FROM TaxCategory tc WHERE tc.code = 'standard'", TaxCategory.class)
                .getSingleResult();

        Category category = Category.builder()
                .slug("jpa-test-apparel")
                .name("Test Apparel")
                .position(1)
                .active(true)
                .build();
        em.persist(category);

        Product product = Product.builder()
                .slug("jpa-test-linen-shirt")
                .title("Egyptian Linen Shirt")
                .taxCategory(standardVat)
                .status(ProductStatus.ACTIVE)
                .specs(Map.of("fabric", "100% Linen", "gsm", 180))
                .publishedAt(Instant.now())
                .build();
        em.persist(product);

        ProductCategory productCategory = new ProductCategory(product, category, 1);
        em.persist(productCategory);

        Attribute colorAttr = new Attribute("jpa_color", "Color", null, 1);
        em.persist(colorAttr);
        AttributeValue oliveVal = new AttributeValue(colorAttr, "olive", "Olive", null, 1);
        em.persist(oliveVal);
        ProductAttribute prodColorAxis = new ProductAttribute(product, colorAttr, 1);
        em.persist(prodColorAxis);

        ProductVariant variant = ProductVariant.builder()
                .product(product)
                .sku("JPA-LIN-OLV")
                .title("Olive")
                .priceAmount(57000L) // 570.00 EGP in piasters (VAT-inclusive 14%: net=50000, vat=7000)
                .compareAtAmount(65000L)
                .active(true)
                .build();
        em.persist(variant);

        VariantAttributeValue vav = new VariantAttributeValue(variant, oliveVal);
        em.persist(vav);

        ProductMedia media = new ProductMedia(product, variant, "https://cdn.example.eg/linen-olv.jpg", "Olive shirt", 0);
        em.persist(media);

        InventoryLevel inventoryLevel = new InventoryLevel(variant, 25);
        em.persist(inventoryLevel);
        em.flush();
        em.refresh(variant);

        assertThat(variant.getOptionSignature()).isEqualTo("jpa_color=olive");
        assertThat(inventoryLevel.getAvailable()).isEqualTo(25);
        assertThat(inventoryLevel.getVersion()).isZero();

        // 3. Cart + Reservation + Promotion
        Cart cart = Cart.forUser(user, "EGP");
        cart.addOrSetItem(variant, 2);
        em.persist(cart);

        InventoryReservation reservation =
                new InventoryReservation(variant, cart, 2, Instant.now().plus(15, ChronoUnit.MINUTES));
        em.persist(reservation);

        Promotion promo = Promotion.builder()
                .code("JPATEST10")
                .type(PromotionType.PERCENTAGE)
                .value(1000L) // 10.00%
                .minSubtotalAmount(10000L)
                .startsAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .perUserLimit(1)
                .active(true)
                .build();
        em.persist(promo);
        em.flush();

        // 4. Order + OrderItem + OrderDiscount + Deferred verify_order_totals() trigger
        // 2 * 57000 = 114000 subtotal; 10% discount = 11400; lineTotal = 102600; 14% extracted VAT = 12600
        em.createNativeQuery("SELECT set_config('app.actor', 'user:' || :uid, true), set_config('app.status_reason', 'checkout', true)")
                .setParameter("uid", user.getId().toString())
                .getSingleResult();

        Order order = Order.builder()
                .user(user)
                .cart(cart)
                .status(OrderStatus.CONFIRMED)
                .paymentStatus(OrderPaymentStatus.PAID)
                .paymentMethodSummary(PaymentMethodSummary.CARD)
                .subtotal(114000L)
                .discountTotal(11400L)
                .shippingTotal(5000L)
                .taxTotal(12600L)
                .grandTotal(107600L)
                .customerEmail(user.getEmail())
                .customerPhone(user.getPhone())
                .shippingAddress(OrderAddressSnapshot.from(address))
                .checkoutIdempotencyKey("jpa-chk-idemp-0001")
                .confirmedAt(Instant.now())
                .build();

        OrderItem orderItem = order.addItem(OrderItem.builder()
                .variant(variant)
                .sku(variant.getSku())
                .productTitle(product.getTitle())
                .variantTitle(variant.getTitle())
                .attributesSnapshot(Map.of("jpa_color", "Olive"))
                .unitListPrice(65000L)
                .unitPrice(57000L)
                .quantity(2)
                .discountTotal(11400L)
                .taxCategoryCode("standard")
                .taxRate(new BigDecimal("0.140000"))
                .taxAmount(12600L)
                .lineTotal(102600L)
                .build());

        order.addDiscount(promo, promo.getCode(), "10% Test Promo", 11400L);
        em.persist(order);
        em.flush();

        // Force DEFERRABLE INITIALLY DEFERRED verify_order_totals() trigger inside test transaction
        em.createNativeQuery("SET CONSTRAINTS ALL IMMEDIATE").executeUpdate();

        assertThat(order.getOrderNumber()).startsWith("GO-");
        assertThat(order.getPublicId()).isNotNull();
        assertThat(order.getPlacedAt()).isNotNull();

        PromotionRedemption persistedRedemption = new PromotionRedemption(promo, order.getId(), user.getId());
        em.persist(persistedRedemption);

        List<OrderStatusHistory> history = em.createQuery(
                        "SELECT h FROM OrderStatusHistory h WHERE h.order = :ord", OrderStatusHistory.class)
                .setParameter("ord", order)
                .getResultList();
        assertThat(history).hasSize(1);
        assertThat(history.getFirst().getToStatus()).isEqualTo(OrderStatus.CONFIRMED);

        // 5. Fulfillment (Shipment + Return) -> verifies bump_order_item_counters() trigger
        Shipment shipment = Shipment.builder()
                .order(order)
                .status(ShipmentStatus.DELIVERED)
                .carrier(ShippingCarrier.BOSTA)
                .trackingNumber("BST-JPA-9999")
                .shippedAt(Instant.now())
                .deliveredAt(Instant.now())
                .build();
        shipment.addItem(orderItem, 2);
        em.persist(shipment);

        Return rma = new Return(order, "Returned 1 shirt");
        rma.addItem(orderItem, 1, ReturnItemReason.WRONG_SIZE, true);
        em.persist(rma);
        em.flush();
        em.refresh(orderItem);

        assertThat(orderItem.getQuantityShipped()).isEqualTo(2);
        assertThat(orderItem.getQuantityReturned()).isEqualTo(1);

        // 6. Payments, Refunds, Transactions, Webhooks, Idempotency, Outbox (Jackson 3 JsonNode)
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.CARD)
                .provider(PaymentProvider.PAYMOB)
                .providerPaymentId("pm_jpa_001")
                .status(PaymentStatus.CAPTURED)
                .amountRequested(107600L)
                .amountAuthorized(107600L)
                .amountCaptured(107600L)
                .idempotencyKey("jpa-pay-idemp-0001")
                .metadata(Map.of("intention_id", "pi_test_123"))
                .build();
        em.persist(payment);

        Refund refund = Refund.builder()
                .order(order)
                .returnRequest(rma)
                .status(RefundStatus.SUCCEEDED)
                .amount(51300L)
                .reason("Refund 1 returned unit")
                .idempotencyKey("jpa-ref-idemp-0001")
                .build();
        em.persist(refund);

        ObjectNode rawResp = JsonNodeFactory.instance.objectNode();
        rawResp.put("acq", "CIB");
        PaymentTransaction tx = PaymentTransaction.builder()
                .payment(payment)
                .refund(refund)
                .type(PaymentTransactionType.REFUND)
                .status(PaymentTransactionStatus.SUCCEEDED)
                .amount(51300L)
                .provider(PaymentProvider.PAYMOB)
                .providerTransactionId("pm_tx_jpa_001")
                .idempotencyKey("jpa-tx-idemp-0001")
                .rawResponse(rawResp)
                .build();
        em.persist(tx);

        PaymentWebhookEvent webhook = new PaymentWebhookEvent(
                WebhookProvider.PAYMOB, "evt_jpa_001", "TRANSACTION", rawResp);
        em.persist(webhook);

        IdempotencyKey idempKey = IdempotencyKey.builder()
                .scope("POST:/api/v1/checkout")
                .key("jpa-api-key-0001")
                .userId(user.getId())
                .requestHash("sha256:test")
                .lockedUntil(Instant.now().plus(1, ChronoUnit.MINUTES))
                .expiresAt(Instant.now().plus(24, ChronoUnit.HOURS))
                .build();
        em.persist(idempKey);

        OutboxEvent outbox = new OutboxEvent("order", order.getId(), "OrderPlaced", rawResp);
        em.persist(outbox);
        em.flush();

        assertThat(payment.getPublicId()).isNotNull();
        assertThat(refund.getPublicId()).isNotNull();
        assertThat(outbox.getPublicId()).isNotNull();
        assertThat(webhook.getReceivedAt()).isNotNull();
    }
}
