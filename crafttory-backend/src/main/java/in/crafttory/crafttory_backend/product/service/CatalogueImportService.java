package in.crafttory.crafttory_backend.product.service;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.common.util.CatalogueRules;
import in.crafttory.crafttory_backend.product.dto.CatalogueImportRequest;
import in.crafttory.crafttory_backend.product.dto.CatalogueImportSummary;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.JsonNodeFactory;

@Service
public class CatalogueImportService {
    private static final List<CatalogueImportRequest.Row> INITIAL_CATALOGUE = List.of(
            row("Chocolates & Sweets", "Assorted Chocolate Box"),
            row("Chocolates & Sweets", "Chocolate Truffle Box"),
            row("Chocolates & Sweets", "Ferrero Rocher Box"),
            row("Chocolates & Sweets", "Handmade Chocolate Box"),
            row("Chocolates & Sweets", "Chocolate Bars"),
            row("Chocolates & Sweets", "Chocolate-Covered Strawberries"),
            row("Chocolates & Sweets", "Chocolate Bouquet"),
            row("Chocolates & Sweets", "Chocolate Gift Jar"),
            row("Soft Toys", "Classic Teddy Bear"),
            row("Soft Toys", "Mini Teddy Bear"),
            row("Soft Toys", "Heart Teddy Bear"),
            row("Soft Toys", "Bunny Plush Toy"),
            row("Soft Toys", "Elephant Plush Toy"),
            row("Soft Toys", "Panda Plush Toy"),
            row("Soft Toys", "Bear with Heart"),
            row("Soft Toys", "Giant Teddy Bear"),
            row("Flowers", "Classic Rose Bouquet"),
            row("Flowers", "Red Rose Bouquet"),
            row("Flowers", "Pink Rose Bouquet"),
            row("Flowers", "Mixed Flower Bouquet"),
            row("Flowers", "Baby's Breath Bouquet"),
            row("Flowers", "Sunflower Bouquet"),
            row("Flowers", "Tulip Bouquet"),
            row("Flowers", "Preserved Rose Arrangement"),
            row("Personalised Gifts & Keepsakes", "Personalised Photo Frame"),
            row("Personalised Gifts & Keepsakes", "Custom Name Plaque"),
            row("Personalised Gifts & Keepsakes", "Personalised Keychain"),
            row("Personalised Gifts & Keepsakes", "Personalised Mug"),
            row("Personalised Gifts & Keepsakes", "Memory Jar"),
            row("Personalised Gifts & Keepsakes", "Scrapbook"),
            row("Personalised Gifts & Keepsakes", "Personalised Photo Album"),
            row("Personalised Gifts & Keepsakes", "Couple Illustration Frame"),
            row("Personalised Gifts & Keepsakes", "Personalised Jewellery Box"),
            row("Personalised Gifts & Keepsakes", "Memory Box"),
            row("Cards & Stationery", "Birthday Greeting Card"),
            row("Cards & Stationery", "Anniversary Greeting Card"),
            row("Cards & Stationery", "Thank You Card"),
            row("Cards & Stationery", "Love & Romantic Card"),
            row("Cards & Stationery", "Friendship Card"),
            row("Cards & Stationery", "Handmade Greeting Card"),
            row("Cards & Stationery", "Personalised Message Card"),
            row("Cards & Stationery", "Mini Message Cards"),
            row("Cards & Stationery", "Photo Greeting Card"),
            row("Cards & Stationery", "Gift Tag & Note Set"),
            row("Gift Accessories", "Satin Ribbon Set"),
            row("Gift Accessories", "Personalised Gift Tags"),
            row("Gift Accessories", "Decorative Gift Fillers"),
            row("Gift Accessories", "Premium Gift Box"),
            row("Gift Accessories", "Luxury Gift Bag"),
            row("Gift Accessories", "Premium Wrapping Paper"),
            row("Gift Accessories", "Gift Hamper Basket"),
            row("Scented Candles", "Vanilla Scented Candle"),
            row("Scented Candles", "Rose Scented Candle"),
            row("Scented Candles", "Lavender Scented Candle"),
            row("Scented Candles", "Jasmine Scented Candle"),
            row("Scented Candles", "Sandalwood Scented Candle"),
            row("Scented Candles", "Coffee Scented Candle"),
            row("Scented Candles", "Floral Scented Candle"),
            row("Scented Candles", "Minimalist Jar Candle"),
            row("Mugs", "Personalised Name Mug"),
            row("Mugs", "Photo Printed Mug"),
            row("Mugs", "Couple Mug Set"),
            row("Mugs", "Best Friend Mug"),
            row("Mugs", "Birthday Mug"),
            row("Mugs", "Love Quote Mug"),
            row("Mugs", "Minimalist Ceramic Mug"),
            row("Mugs", "Heart Handle Mug"),
            row("Jewellery & Accessories", "Pendant Necklace"),
            row("Jewellery & Accessories", "Heart Pendant Necklace"),
            row("Jewellery & Accessories", "Initial Necklace"),
            row("Jewellery & Accessories", "Charm Bracelet"),
            row("Jewellery & Accessories", "Minimalist Bracelet"),
            row("Jewellery & Accessories", "Stud Earrings"),
            row("Jewellery & Accessories", "Hoop Earrings"),
            row("Jewellery & Accessories", "Jewellery Gift Set"),
            row("Mini Surprise Gifts", "Mini Surprise Box"),
            row("Mini Surprise Gifts", "Mini Chocolate Box"),
            row("Mini Surprise Gifts", "Mini Memory Jar"),
            row("Mini Surprise Gifts", "Mini Love Notes Box"),
            row("Mini Surprise Gifts", "Mini Birthday Box"),
            row("Mini Surprise Gifts", "Mini Self-Care Box"),
            row("Mini Surprise Gifts", "Mini Friendship Box"),
            row("Mini Surprise Gifts", "Mini Celebration Box"));

    private final CategoryRepository categories;
    private final ProductRepository products;

    public CatalogueImportService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @Transactional
    public CatalogueImportSummary importInitialCatalogue() {
        return importRows(new CatalogueImportRequest(INITIAL_CATALOGUE));
    }

    @Transactional
    public CatalogueImportSummary importRows(CatalogueImportRequest request) {
        Map<String, String> categoryNamesBySlug = new LinkedHashMap<>();
        Map<String, List<String>> productNamesByCategory = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        Set<String> productSlugs = new HashSet<>();

        for (int i = 0; i < request.rows().size(); i++) {
            CatalogueImportRequest.Row row = request.rows().get(i);
            String categorySlug = CatalogueRules.normalizeSlug(row.categoryName(), 180);
            String productSlug = CatalogueRules.normalizeSlug(row.productName(), 220);
            categoryNamesBySlug.putIfAbsent(categorySlug, row.categoryName().trim());
            if (productNamesByCategory.computeIfAbsent(categorySlug, ignored -> new ArrayList<>())
                    .contains(row.productName().trim()))
                errors.add("Duplicate productName at row " + (i + 1));
            productNamesByCategory.get(categorySlug).add(row.productName().trim());
            if (!productSlugs.add(productSlug)) errors.add("Product names must have unique stable slugs (row " + (i + 1) + ")");
        }
        if (categoryNamesBySlug.size() != 10)
            errors.add("Import must contain exactly 10 distinct category names");
        if (request.rows().size() != 83)
            errors.add("Import must contain exactly 83 product rows");
        if (!errors.isEmpty())
            return new CatalogueImportSummary(0, 0, 0, 0, List.copyOf(errors));

        Map<String, CategoryEntity> existingCategories = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : categoryNamesBySlug.entrySet()) {
            CategoryEntity existing = categories.findBySlugIgnoreCase(entry.getKey()).orElse(null);
            if (existing != null) {
                existingCategories.put(entry.getKey(), existing);
                if (!existing.getName().equals(entry.getValue()) || !existing.isActive())
                    errors.add("Existing category " + entry.getValue()
                            + " does not match the import name or is inactive");
            }
        }
        for (CatalogueImportRequest.Row row : request.rows()) {
            String productSlug = CatalogueRules.normalizeSlug(row.productName(), 220);
            ProductEntity existing = products.findBySlugIgnoreCase(productSlug).orElse(null);
            if (existing != null) {
                CategoryEntity expectedCategory = existingCategories.get(
                        CatalogueRules.normalizeSlug(row.categoryName(), 180));
                if (expectedCategory == null || !existing.getName().equals(row.productName().trim())
                        || !existing.getCategoryId().equals(expectedCategory.getId()))
                    errors.add("Existing product " + row.productName()
                            + " conflicts with its requested name or category");
            }
        }
        if (!errors.isEmpty())
            return new CatalogueImportSummary(0, 0, 0, 0, List.copyOf(errors));

        int createdCategories = 0;
        int skippedCategories = 0;
        Map<String, CategoryEntity> categoryBySlug = new LinkedHashMap<>();
        int displayOrder = 0;
        for (Map.Entry<String, String> entry : categoryNamesBySlug.entrySet()) {
            CategoryEntity category = existingCategories.get(entry.getKey());
            if (category == null) {
                category = categories.save(new CategoryEntity(UUID.randomUUID(), entry.getValue(),
                        entry.getKey(), null, true, displayOrder));
                createdCategories++;
            } else {
                skippedCategories++;
            }
            categoryBySlug.put(entry.getKey(), category);
            displayOrder++;
        }

        int createdProducts = 0;
        int skippedProducts = 0;
        for (CatalogueImportRequest.Row row : request.rows()) {
            String slug = CatalogueRules.normalizeSlug(row.productName(), 220);
            if (products.findBySlugIgnoreCase(slug).isPresent()) {
                skippedProducts++;
                continue;
            }
            CategoryEntity category = categoryBySlug.get(CatalogueRules.normalizeSlug(row.categoryName(), 180));
            ProductEntity product = new ProductEntity(UUID.randomUUID(), category.getId(),
                    row.productName().trim(), slug, null, null, "QUOTE_ONLY", null,
                    null, null, false, true);
            product.updateQuotationMetadata(null, null, null, null, false,
                    JsonNodeFactory.instance.arrayNode(), JsonNodeFactory.instance.arrayNode(),
                    null, JsonNodeFactory.instance.objectNode());
            products.save(product);
            createdProducts++;
        }
        return new CatalogueImportSummary(createdCategories, skippedCategories,
                createdProducts, skippedProducts, List.of());
    }

    private static CatalogueImportRequest.Row row(String category, String product) {
        return new CatalogueImportRequest.Row(category, product);
    }
}
