package in.crafttory.crafttory_backend.category.dto;

import java.util.UUID;

public record CategoryView(UUID id, String name, String slug, String description, int displayOrder) {}
