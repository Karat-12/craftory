package in.crafttory.crafttory_backend.giftpackage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "package_items")
public class PackageItemEntity {
    @Id
    private UUID id;
    @Column(name = "package_id", nullable = false)
    private UUID packageId;
    @Column(name = "component_type", nullable = false)
    private String componentType;
    @Column(name = "product_id")
    private UUID productId;
    @Column(name = "custom_name")
    private String customName;
    private String description;
    @Column(name = "customization_details")
    private String customizationDetails;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "display_order", nullable = false)
    private int displayOrder;
    @Column(nullable = false)
    private boolean active;
    @Column(nullable = false)
    private boolean optional;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PackageItemEntity() {}
    public PackageItemEntity(UUID id, UUID packageId, String componentType, UUID productId,
            String customName, String description, String customizationDetails, int quantity,
            int displayOrder) {
        this.id = id;
        this.packageId = packageId;
        this.componentType = componentType;
        this.productId = productId;
        this.customName = customName;
        this.description = description;
        this.customizationDetails = customizationDetails;
        this.quantity = quantity;
        this.displayOrder = displayOrder;
        this.active = true;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void deactivate() {
        this.active = false;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPackageId() { return packageId; }
    public String getComponentType() { return componentType; }
    public UUID getProductId() { return productId; }
    public String getCustomName() { return customName; }
    public String getDescription() { return description; }
    public String getCustomizationDetails() { return customizationDetails; }
    public int getQuantity() { return quantity; }
    public int getDisplayOrder() { return displayOrder; }
    public boolean isActive() { return active; }
    public boolean isOptional() { return optional; }
    public void setOptional(boolean optional) { this.optional = optional; }
}
