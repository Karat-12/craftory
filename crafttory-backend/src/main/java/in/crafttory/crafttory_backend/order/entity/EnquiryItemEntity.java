package in.crafttory.crafttory_backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Immutable
@Table(name = "enquiry_items")
public class EnquiryItemEntity {
    @Id
    private UUID id;
    @Column(name = "enquiry_id", nullable = false)
    private UUID enquiryId;
    @Column(name = "item_type", nullable = false)
    private String itemType;
    @Column(name = "product_id")
    private UUID productId;
    @Column(name = "package_id")
    private UUID packageId;
    @Column(name = "item_name_snapshot", nullable = false)
    private String itemNameSnapshot;
    @Column(name = "description_snapshot")
    private String descriptionSnapshot;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "unit_price_snapshot")
    private BigDecimal unitPriceSnapshot;
    @Column(name = "currency_code", nullable = false)
    private String currencyCode;
    @Column(name = "customization_details")
    private String customizationDetails;
    @Column(name = "line_total_snapshot")
    private BigDecimal lineTotalSnapshot;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "variant_snapshot", columnDefinition = "jsonb", nullable = false)
    private JsonNode variantSnapshot;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "personalization_snapshot", columnDefinition = "jsonb", nullable = false)
    private JsonNode personalizationSnapshot;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EnquiryItemEntity() {}
    public EnquiryItemEntity(UUID id, UUID enquiryId, String itemType, UUID productId, UUID packageId,
            String name, String description, int quantity, BigDecimal unitPrice,
            String customizationDetails) {
        this(id, enquiryId, itemType, productId, packageId, name, description, quantity, unitPrice,
                customizationDetails, null, null);
    }

    public EnquiryItemEntity(UUID id, UUID enquiryId, String itemType, UUID productId, UUID packageId,
            String name, String description, int quantity, BigDecimal unitPrice, String customizationDetails,
            JsonNode variantSnapshot, JsonNode personalizationSnapshot) {
        this.id = id;
        this.enquiryId = enquiryId;
        this.itemType = itemType;
        this.productId = productId;
        this.packageId = packageId;
        this.itemNameSnapshot = name;
        this.descriptionSnapshot = description;
        this.quantity = quantity;
        this.unitPriceSnapshot = unitPrice;
        this.currencyCode = "INR";
        this.customizationDetails = customizationDetails;
        this.variantSnapshot = variantSnapshot == null
                ? tools.jackson.databind.node.JsonNodeFactory.instance.objectNode() : variantSnapshot;
        this.personalizationSnapshot = personalizationSnapshot == null
                ? tools.jackson.databind.node.JsonNodeFactory.instance.objectNode() : personalizationSnapshot;
        this.lineTotalSnapshot = unitPrice == null ? null : unitPrice.multiply(BigDecimal.valueOf(quantity));
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getEnquiryId() { return enquiryId; }
    public String getItemType() { return itemType; }
    public UUID getProductId() { return productId; }
    public UUID getPackageId() { return packageId; }
    public String getItemNameSnapshot() { return itemNameSnapshot; }
    public String getDescriptionSnapshot() { return descriptionSnapshot; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPriceSnapshot() { return unitPriceSnapshot; }
    public String getCustomizationDetails() { return customizationDetails; }
    public BigDecimal getLineTotalSnapshot() { return lineTotalSnapshot; }
    public JsonNode getVariantSnapshot() { return variantSnapshot; }
    public JsonNode getPersonalizationSnapshot() { return personalizationSnapshot; }
}
