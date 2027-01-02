package in.crafttory.crafttory_backend.giftpackage.dto;

import java.util.List;
import java.util.UUID;

public record PackageView(UUID id, String name, String slug,
        String shortDescription, String description, String imageUrl, String imageAlt, boolean available,
        boolean featured, List<ComponentView> components, String tier, String featuredImageUrl) {
    public record ComponentView(String type, UUID productId, String name, String description,
            int quantityPerPackage, String customizationDetails, int displayOrder, boolean optional) {}
}
