package in.crafttory.crafttory_backend.product.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "products")
public class ProductEntity {
    @Id
    private UUID id;
    @Column(name = "category_id", nullable = false)
    private UUID categoryId;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String slug;
    @Column(name = "short_description")
    private String shortDescription;
    private String description;
    @Column(name = "pricing_mode", nullable = false)
    private String pricingMode;
    private BigDecimal price;
    @Column(name = "currency_code", nullable = false)
    private String currencyCode;
    @Column(name = "image_url")
    private String imageUrl;
    @Column(name = "image_alt")
    private String imageAlt;
    private String sku;
    @Column(name = "fulfilment_type")
    private String fulfilmentType;
    @Column(name = "stock_quantity")
    private Integer stockQuantity;
    @Column(name = "lead_time_days")
    private Integer leadTimeDays;
    @Column(nullable = false)
    private boolean featured;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private JsonNode variants;
    @Column(name = "personalization_options", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode personalizationOptions;
    @Column(name = "image_public_id")
    private String imagePublicId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "image_metadata", columnDefinition = "jsonb", nullable = false)
    private JsonNode imageMetadata;
    @Column(nullable = false)
    private boolean available;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProductEntity() {}
    public ProductEntity(UUID id, UUID categoryId, String name, String slug, String shortDescription,
            String description, String pricingMode, BigDecimal price, String imageUrl, String imageAlt,
            boolean available, boolean active) {
        this.id = id;
        this.createdAt = Instant.now();
        update(categoryId, name, slug, shortDescription, description, pricingMode, price,
                imageUrl, imageAlt, available, active);
    }

    public void update(UUID categoryId, String name, String slug, String shortDescription,
            String description, String pricingMode, BigDecimal price, String imageUrl, String imageAlt,
            boolean available, boolean active) {
        this.categoryId = categoryId;
        this.name = name;
        this.slug = slug;
        this.shortDescription = shortDescription;
        this.description = description;
        this.pricingMode = pricingMode;
        this.price = price;
        this.currencyCode = "INR";
        this.imageUrl = imageUrl;
        this.imageAlt = imageAlt;
        this.available = available;
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getShortDescription() { return shortDescription; }
    public String getDescription() { return description; }
    public String getPricingMode() { return pricingMode; }
    public BigDecimal getPrice() { return price; }
    public String getCurrencyCode() { return currencyCode; }
    public String getImageUrl() { return imageUrl; }
    public String getImageAlt() { return imageAlt; }
    public boolean isAvailable() { return available; }
    public boolean isActive() { return active; }
    public String getSku() { return sku; }
    public String getFulfilmentType() { return fulfilmentType; }
    public Integer getStockQuantity() { return stockQuantity; }
    public Integer getLeadTimeDays() { return leadTimeDays; }
    public boolean isFeatured() { return featured; }
    public JsonNode getVariants() { return variants; }
    public JsonNode getPersonalizationOptions() { return personalizationOptions; }
    public String getImagePublicId() { return imagePublicId; }
    public JsonNode getImageMetadata() { return imageMetadata; }

    public void updateQuotationMetadata(String sku, String fulfilmentType, Integer stockQuantity,
            Integer leadTimeDays, boolean featured, JsonNode variants, JsonNode personalizationOptions,
            String imagePublicId, JsonNode imageMetadata) {
        this.sku = sku;
        this.fulfilmentType = fulfilmentType;
        this.stockQuantity = stockQuantity;
        this.leadTimeDays = leadTimeDays;
        this.featured = featured;
        this.variants = variants;
        this.personalizationOptions = personalizationOptions;
        this.imagePublicId = imagePublicId;
        this.imageMetadata = imageMetadata;
    }
}
