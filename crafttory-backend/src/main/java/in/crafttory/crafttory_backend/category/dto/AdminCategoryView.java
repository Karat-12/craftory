package in.crafttory.crafttory_backend.category.dto;

import java.util.UUID;

public record AdminCategoryView(UUID id, String name, String slug, String description,
        boolean active, int displayOrder, boolean productEligible) {}
