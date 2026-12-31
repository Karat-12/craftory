package in.crafttory.crafttory_backend.category.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "categories")
public class CategoryEntity {
    @Id
    private UUID id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String slug;
    private String description;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "display_order", nullable = false)
    private int displayOrder;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CategoryEntity() {}
    public CategoryEntity(UUID id, String name, String slug, String description, boolean active,
            int displayOrder) {
        this.id = id;
        this.createdAt = Instant.now();
        update(name, slug, description, active, displayOrder);
    }

    public void update(String name, String slug, String description, boolean active, int displayOrder) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.active = active;
        this.displayOrder = displayOrder;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public int getDisplayOrder() { return displayOrder; }
    public boolean isActive() { return active; }
}
