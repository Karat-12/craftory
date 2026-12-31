package in.crafttory.crafttory_backend.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "store_settings")
public class StoreSettingsEntity {
    @Id
    private UUID id;
    @Column(name = "singleton_key", nullable = false, unique = true)
    private short singletonKey;
    @Column(name = "display_name", nullable = false)
    private String displayName;
    @Column(name = "contact_email", nullable = false)
    private String contactEmail;
    @Column(name = "contact_phone")
    private String contactPhone;
    @Column(name = "instagram_url")
    private String instagramUrl;
    @Column(name = "facebook_url")
    private String facebookUrl;
    @Column(name = "website_url")
    private String websiteUrl;
    @Column(name = "updated_by")
    private UUID updatedBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StoreSettingsEntity() {}

    public void update(String displayName, String contactEmail, String contactPhone,
            String instagramUrl, String facebookUrl, String websiteUrl, UUID updatedBy) {
        this.displayName = displayName;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
        this.instagramUrl = instagramUrl;
        this.facebookUrl = facebookUrl;
        this.websiteUrl = websiteUrl;
        this.updatedBy = updatedBy;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getContactEmail() { return contactEmail; }
    public String getContactPhone() { return contactPhone; }
    public String getInstagramUrl() { return instagramUrl; }
    public String getFacebookUrl() { return facebookUrl; }
    public String getWebsiteUrl() { return websiteUrl; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
