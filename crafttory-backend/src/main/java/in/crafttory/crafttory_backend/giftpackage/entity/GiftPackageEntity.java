package in.crafttory.crafttory_backend.giftpackage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "gift_packages")
public class GiftPackageEntity {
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
    @Column(nullable = false)
    private boolean available;
    @Column(nullable = false)
    private boolean active;
    @Column(nullable = false)
    private boolean featured;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GiftPackageEntity() {}
    public GiftPackageEntity(UUID id, UUID categoryId, String name, String slug, String shortDescription,
            String description, String pricingMode, BigDecimal price, String imageUrl, String imageAlt,
            boolean available, boolean active, boolean featured) {
        this.id = id;
        this.createdAt = Instant.now();
        update(categoryId, name, slug, shortDescription, description, pricingMode, price,
                imageUrl, imageAlt, available, active, featured);
    }

    public void update(UUID categoryId, String name, String slug, String shortDescription,
            String description, String pricingMode, BigDecimal price, String imageUrl, String imageAlt,
            boolean available, boolean active, boolean featured) {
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
        this.featured = featured;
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
    public boolean isActive() { return active; }
    public boolean isAvailable() { return available; }
    public boolean isFeatured() { return featured; }
}
