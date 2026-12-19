package com.go.go_ecommerce.shared.seed;

import java.util.List;

/**
 * Deterministic Egyptian storefront vocabularies and catalog vertical definitions for dev seeding.
 */
final class DevSeedCatalogTemplates {

    private DevSeedCatalogTemplates() {}

    record CategorySpec(String slug, String parentSlug, String name, String nameAr, int position, boolean active) {}

    record AttributeSpec(String code, String name, String nameAr, int position, List<ValueSpec> values) {}

    record ValueSpec(String code, String label, String labelAr, int position) {}

    record VerticalBlueprint(
            String key,
            List<String> leafCategorySlugs,
            List<String> adjectives,
            List<String> nouns,
            List<String> arabicNouns,
            String brandPrefix,
            long minPricePt,
            long maxPricePt,
            int baseWeightGrams,
            boolean exemptTax,
            String firstAxis,
            String secondAxis) {}

    record LocationSpec(String governorateCode, String city, String district, String street, String landmark, String postalCode) {}

    static final List<String> FIRST_NAMES = List.of(
            "Nadia", "Omar", "Youssef", "Mariam", "Salma", "Karim", "Hana", "Tarek", "Laila", "Mostafa",
            "Farida", "Ziad", "Nour", "Seif", "Dina", "Khaled", "Amina", "Sherif", "Rana", "Ahmed");

    static final List<String> LAST_NAMES = List.of(
            "Hassan", "Tarek", "Kamal", "Mansour", "Adel", "El-Sayed", "Ibrahim", "Nabil", "Fathy", "Gamal",
            "Farouk", "Soliman", "Hegazy", "Roushdy", "Samir", "Ezzat", "Shaker", "Wahba", "Zaki", "Mourad");

    static final List<LocationSpec> EGYPTIAN_LOCATIONS = List.of(
            new LocationSpec("cairo", "Nasr City", "8th District", "Abbas El Akkad St", "Near Wonder Mall", "11765"),
            new LocationSpec("cairo", "New Cairo", "Fifth Settlement", "90th South St", "Point 90 Mall", "11835"),
            new LocationSpec("cairo", "Maadi", "Degla", "Road 233", "Degla Square", "11742"),
            new LocationSpec("cairo", "Heliopolis", "Korba", "Baghdad St", "Baron Palace", "11757"),
            new LocationSpec("giza", "6th of October", "El Motamayez", "Mehwar Markazi", "Mall of Arabia", "12573"),
            new LocationSpec("giza", "Sheikh Zayed", "District 4", "Al Bustan St", "Arkan Plaza", "12588"),
            new LocationSpec("giza", "Dokki", "Dokki", "Tahrir St", "Shooting Club", "12611"),
            new LocationSpec("alexandria", "Smouha", "Fawzy Moaz", "Fawzy Moaz St", "Green Plaza", "21648"),
            new LocationSpec("alexandria", "Stanley", "Corniche", "El Geish Rd", "Stanley Bridge", "21523"),
            new LocationSpec("dakahlia", "Mansoura", "Talkha", "Gomhoria St", "Mansoura University", "35511"),
            new LocationSpec("sharqia", "Zagazig", "Qawmia", "Saad Zaghloul St", "Orabi Square", "44511"),
            new LocationSpec("qalyubia", "Banha", "El Vilal", "El Corniche St", "Benha Stadium", "13511"),
            new LocationSpec("gharbia", "Tanta", "El Bahr", "El Bahr St", "Sayed Badawi Mosque", "31511"),
            new LocationSpec("port_said", "Port Said", "El Sharq", "23rd July St", "Suez Canal Authority", "42511"),
            new LocationSpec("ismailia", "Ismailia", "El Sheikh Zayed", "Shabin El Kom St", "Timsah Lake", "41511"),
            new LocationSpec("red_sea", "Hurghada", "El Kawther", "Sheraton Rd", "Hurghada Marina", "84511"),
            new LocationSpec("luxor", "Luxor", "East Bank", "Karnak Temple Rd", "Winter Palace", "85951"),
            new LocationSpec("aswan", "Aswan", "Corniche", "Abtal El Tahrir St", "Nile Museum", "81511"));

    static final List<CategorySpec> CATEGORIES = List.of(
            // Level 1 roots (5)
            new CategorySpec("electronics", null, "Electronics", "إلكترونيات", 1, true),
            new CategorySpec("apparel", null, "Apparel", "ملابس", 2, true),
            new CategorySpec("home-and-office", null, "Home & Office", "المنزل والمكتب", 3, true),
            new CategorySpec("beauty-and-care", null, "Beauty & Care", "الجمال والعناية", 4, true),
            new CategorySpec("sports-and-outdoors", null, "Sports & Outdoors", "الرياضة والرحلات", 5, true),
            // Hidden subtree to exercise storefront visibility rules
            new CategorySpec("seasonal-archive", null, "Seasonal Archive", "أرشيف موسمي", 99, false),
            new CategorySpec("archived-flash-deals", "seasonal-archive", "Archived Flash Deals", "عروض منتهية", 1, true),

            // Level 2 subcategories
            new CategorySpec("smartphones-tablets", "electronics", "Phones & Tablets", "هواتف وتابلت", 1, true),
            new CategorySpec("computers-audio", "electronics", "Computers & Audio", "كمبيوتر وصوتيات", 2, true),
            new CategorySpec("mens-wear", "apparel", "Men's Wear", "ملابس رجالي", 1, true),
            new CategorySpec("womens-wear", "apparel", "Women's Wear", "ملابس حريمي", 2, true),
            new CategorySpec("kitchen-dining", "home-and-office", "Kitchen & Dining", "المطبخ والسفرة", 1, true),
            new CategorySpec("workspace-decor", "home-and-office", "Workspace & Decor", "مكاتب وديكور", 2, true),
            new CategorySpec("skincare-grooming", "beauty-and-care", "Skincare & Grooming", "العناية بالبشرة", 1, true),
            new CategorySpec("fragrances", "beauty-and-care", "Fragrances", "عطور", 2, true),
            new CategorySpec("fitness-gear", "sports-and-outdoors", "Fitness Gear", "أدوات اللياقة", 1, true),
            new CategorySpec("camping-travel", "sports-and-outdoors", "Camping & Travel", "تخييم وسفر", 2, true),

            // Level 3 leaf categories
            new CategorySpec("smartphones", "smartphones-tablets", "Smartphones", "هواتف ذكية", 1, true),
            new CategorySpec("tablets", "smartphones-tablets", "Tablets", "أجهزة لوحية", 2, true),
            new CategorySpec("laptops", "computers-audio", "Laptops", "لابتوب", 1, true),
            new CategorySpec("headphones", "computers-audio", "Headphones", "سماعات", 2, true),
            new CategorySpec("tshirts", "mens-wear", "T-Shirts", "تيشيرتات", 1, true),
            new CategorySpec("hoodies", "mens-wear", "Hoodies", "هوديز", 2, true),
            new CategorySpec("linen-shirts", "womens-wear", "Linen Shirts", "قمصان كتان", 1, true),
            new CategorySpec("mugs-drinkware", "kitchen-dining", "Mugs & Drinkware", "أكواب ومجات", 1, true),
            new CategorySpec("desk-lamps", "workspace-decor", "Desk Lamps", "مصابيح مكتب", 1, true));

    static final List<AttributeSpec> ATTRIBUTES = List.of(
            new AttributeSpec("color", "Color", "اللون", 1, List.of(
                    new ValueSpec("black", "Black", "أسود", 1),
                    new ValueSpec("white", "White", "أبيض", 2),
                    new ValueSpec("navy", "Navy", "كحلي", 3),
                    new ValueSpec("olive", "Olive", "زيتي", 4),
                    new ValueSpec("sand", "Sand", "رملي", 5),
                    new ValueSpec("crimson", "Crimson", "أحمر داكن", 6),
                    new ValueSpec("silver", "Silver", "فضي", 7),
                    new ValueSpec("graphite", "Graphite", "جرافيتي", 8))),
            new AttributeSpec("size", "Size", "المقاس", 2, List.of(
                    new ValueSpec("xs", "XS", "XS", 1),
                    new ValueSpec("s", "S", "S", 2),
                    new ValueSpec("m", "M", "M", 3),
                    new ValueSpec("l", "L", "L", 4),
                    new ValueSpec("xl", "XL", "XL", 5),
                    new ValueSpec("xxl", "XXL", "XXL", 6))),
            new AttributeSpec("storage", "Storage", "السعة التخزينية", 3, List.of(
                    new ValueSpec("64gb", "64 GB", "64 جيجا", 1),
                    new ValueSpec("128gb", "128 GB", "128 جيجا", 2),
                    new ValueSpec("256gb", "256 GB", "256 جيجا", 3),
                    new ValueSpec("512gb", "512 GB", "512 جيجا", 4),
                    new ValueSpec("1tb", "1 TB", "1 تيرا", 5))),
            new AttributeSpec("ram", "RAM", "الذاكرة العشوائية", 4, List.of(
                    new ValueSpec("8gb", "8 GB", "8 جيجا", 1),
                    new ValueSpec("16gb", "16 GB", "16 جيجا", 2),
                    new ValueSpec("32gb", "32 GB", "32 جيجا", 3))),
            new AttributeSpec("material", "Material", "الخامة", 5, List.of(
                    new ValueSpec("cotton", "Egyptian Cotton", "قطن مصري", 1),
                    new ValueSpec("linen", "Linen", "كتان", 2),
                    new ValueSpec("ceramic", "Ceramic", "سيراميك", 3),
                    new ValueSpec("aluminum", "Aluminum", "ألومنيوم", 4),
                    new ValueSpec("steel", "Stainless Steel", "ستانلس ستيل", 5))),
            new AttributeSpec("volume", "Volume", "الحجم", 6, List.of(
                    new ValueSpec("50ml", "50 ml", "50 مل", 1),
                    new ValueSpec("100ml", "100 ml", "100 مل", 2),
                    new ValueSpec("250ml", "250 ml", "250 مل", 3),
                    new ValueSpec("500ml", "500 ml", "500 مل", 4))));

    static final List<VerticalBlueprint> VERTICALS = List.of(
            new VerticalBlueprint(
                    "electronics",
                    List.of("smartphones", "tablets", "laptops", "headphones"),
                    List.of("Pro", "Ultra", "Air", "Studio", "Prime", "Max", "Core", "Edge"),
                    List.of("Smartphone", "Ultrabook", "Tablet", "Headphones", "Earbuds", "Monitor", "Speaker", "Laptop"),
                    List.of("هاتف ذكي", "لابتوب", "تابلت", "سماعة رأس", "سماعة أذن", "شاشة", "مكبر صوت", "كمبيوتر محمول"),
                    "NileTech",
                    180_000L,
                    4_500_000L,
                    650,
                    false,
                    "color",
                    "storage"),
            new VerticalBlueprint(
                    "apparel",
                    List.of("tshirts", "hoodies", "linen-shirts"),
                    List.of("Combed", "Heavyweight", "Relaxed", "Tailored", "Organic", "Classic", "Slim", "Essential"),
                    List.of("T-Shirt", "Zip Hoodie", "Linen Shirt", "Crewneck", "Polo", "Overshirt", "Pullover", "Cardigan"),
                    List.of("تيشيرت", "هودي", "قميص كتان", "سويت شيرت", "بولو", "جاكيت خفيف", "بلوفر", "كارديجان"),
                    "GizaWear",
                    35_000L,
                    220_000L,
                    320,
                    false,
                    "color",
                    "size"),
            new VerticalBlueprint(
                    "home",
                    List.of("mugs-drinkware", "desk-lamps", "workspace-decor"),
                    List.of("Matte", "Nordic", "Minimal", "Artisan", "Thermal", "Handcrafted", "Modern", "Brushed"),
                    List.of("Mug", "Desk Lamp", "Tumbler", "Carafe", "Organizer", "Stand", "Kettle", "Tray"),
                    List.of("مج", "مصباح مكتب", "كوب حراري", "إبريق", "منظم مكتب", "حامل", "غلاية", "صينية"),
                    "CairoHome",
                    18_000L,
                    380_000L,
                    500,
                    false,
                    "color",
                    "material"),
            new VerticalBlueprint(
                    "beauty",
                    List.of("skincare-grooming", "fragrances"),
                    List.of("Botanical", "Hydrating", "Velvet", "Pure", "Intense", "Gentle", "Radiant", "Amber"),
                    List.of("Serum", "Moisturizer", "Cleanser", "Eau de Parfum", "Body Mist", "Toner", "Sunscreen", "Elixir"),
                    List.of("سيروم", "مرطب", "غسول", "عطر", "معطر جسم", "تونر", "واقي شمس", "إكسير"),
                    "OasisCare",
                    25_000L,
                    290_000L,
                    220,
                    true,
                    "volume",
                    null),
            new VerticalBlueprint(
                    "sports",
                    List.of("fitness-gear", "camping-travel"),
                    List.of("Endurance", "Carbon", "Trail", "Flex", "Aero", "Summit", "Grip", "Alpine"),
                    List.of("Training Mat", "Dumbbell Set", "Backpack", "Flask", "Resistance Band", "Duffel", "Lantern", "Gloves"),
                    List.of("بساط تمرين", "طقم دمبل", "حقيبة ظهر", "زمزمية", "حبل مقاومة", "حقيبة رياضية", "فانوس", "قفازات"),
                    "DeltaSport",
                    22_000L,
                    420_000L,
                    900,
                    false,
                    "color",
                    "material"));
}
