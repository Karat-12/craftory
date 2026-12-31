package in.crafttory.crafttory_backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "enquiry_item_components")
public class EnquiryItemComponentEntity {
    @Id
    private UUID id;
    @Column(name = "enquiry_item_id", nullable = false)
    private UUID enquiryItemId;
    @Column(name = "parent_item_type", nullable = false)
    private String parentItemType;
    @Column(name = "package_id", nullable = false)
    private UUID packageId;
    @Column(name = "component_type", nullable = false)
    private String componentType;
    @Column(name = "product_id")
    private UUID productId;
    @Column(name = "source_package_item_id", nullable = false)
    private UUID sourcePackageItemId;
    @Column(name = "component_name_snapshot", nullable = false)
    private String componentNameSnapshot;
    @Column(name = "component_description_snapshot")
    private String componentDescriptionSnapshot;
    @Column(name = "component_quantity_snapshot", nullable = false)
    private int componentQuantitySnapshot;
    @Column(name = "customization_details_snapshot")
    private String customizationDetailsSnapshot;
    @Column(name = "display_order_snapshot", nullable = false)
    private int displayOrderSnapshot;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EnquiryItemComponentEntity() {}
    public EnquiryItemComponentEntity(UUID id, UUID enquiryItemId, UUID packageId,
            String componentType, UUID productId, UUID sourcePackageItemId, String name,
            String description, int quantity, String customization, int displayOrder) {
        this.id = id;
        this.enquiryItemId = enquiryItemId;
        this.parentItemType = "PACKAGE";
        this.packageId = packageId;
        this.componentType = componentType;
        this.productId = productId;
        this.sourcePackageItemId = sourcePackageItemId;
        this.componentNameSnapshot = name;
        this.componentDescriptionSnapshot = description;
        this.componentQuantitySnapshot = quantity;
        this.customizationDetailsSnapshot = customization;
        this.displayOrderSnapshot = displayOrder;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getEnquiryItemId() { return enquiryItemId; }
    public UUID getPackageId() { return packageId; }
    public String getComponentType() { return componentType; }
    public UUID getProductId() { return productId; }
    public String getComponentNameSnapshot() { return componentNameSnapshot; }
    public String getComponentDescriptionSnapshot() { return componentDescriptionSnapshot; }
    public int getComponentQuantitySnapshot() { return componentQuantitySnapshot; }
    public String getCustomizationDetailsSnapshot() { return customizationDetailsSnapshot; }
    public int getDisplayOrderSnapshot() { return displayOrderSnapshot; }
}
