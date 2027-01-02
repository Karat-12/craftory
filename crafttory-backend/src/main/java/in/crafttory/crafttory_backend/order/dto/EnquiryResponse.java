package in.crafttory.crafttory_backend.order.dto;

import java.util.List;
import java.util.UUID;

public record EnquiryResponse(String referenceCode, String status, String message,
        List<ItemView> items) {
    public record ItemView(String type, String name, int quantity, List<ComponentView> components) {}
    public record ComponentView(String type, UUID productId, String name, String description,
            int quantityPerPackage, String customizationDetails) {}
}
