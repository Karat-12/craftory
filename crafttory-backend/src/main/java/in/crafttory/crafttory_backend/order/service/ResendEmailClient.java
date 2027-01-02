package in.crafttory.crafttory_backend.order.service;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@Component
public class ResendEmailClient {
    private final RestClient restClient;
    private final String apiKey;
    private final String from;
    private final String to;

    public ResendEmailClient(@Value("${crafttory.resend.api-key:}") String apiKey,
            @Value("${crafttory.resend.from:}") String from,
            @Value("${crafttory.resend.to:}") String to) {
        this.restClient = RestClient.builder().baseUrl("https://api.resend.com").build();
        this.apiKey = apiKey;
        this.from = from;
        this.to = to;
    }

    public String send(String eventType, String idempotencyKey, JsonNode payload) {
        String recipient = "QUOTE_SENT".equals(eventType) ? payload.path("customerEmail").asText() : to;
        if (apiKey.isBlank() || from.isBlank() || recipient.isBlank())
            throw new IllegalStateException("Resend notification settings are not configured");
        String reference = payload.path("referenceCode").asText("New request");
        String text = "QUOTE_SENT".equals(eventType) ? formatQuote(payload) : format(payload);
        JsonNode response = restClient.post().uri("/emails")
                .header("Authorization", "Bearer " + apiKey)
                .header("Idempotency-Key", idempotencyKey)
                .body(Map.of("from", from, "to", List.of(recipient),
                        "subject", "QUOTE_SENT".equals(eventType)
                                ? "Crafttory quotation " + reference : "Crafttory enquiry " + reference,
                        "text", text))
                .retrieve().body(JsonNode.class);
        if (response == null || !response.path("id").isTextual())
            throw new IllegalStateException("Email provider did not return a message id");
        return response.path("id").asText();
    }

    private String format(JsonNode payload) {
        StringBuilder text = new StringBuilder("New Crafttory enquiry\n\n");
        text.append("Reference: ").append(payload.path("referenceCode").asText()).append('\n');
        text.append("Customer: ").append(payload.path("customerName").asText()).append('\n');
        text.append("Phone: ").append(payload.path("customerPhone").asText()).append('\n');
        text.append("Email: ").append(payload.path("customerEmail").asText()).append('\n');
        text.append("Occasion: ").append(payload.path("occasion").asText()).append('\n');
        text.append("Recipient: ").append(payload.path("recipientName").asText());
        if (!payload.path("recipientPhone").asText().isBlank())
            text.append(" · ").append(payload.path("recipientPhone").asText());
        text.append('\n').append("Requested delivery date: ")
                .append(payload.path("requestedDeliveryDate").asText()).append('\n');
        text.append("Customer budget: ").append(payload.path("budget").asText()).append('\n');
        if (payload.path("addressProvidedLater").asBoolean()) {
            text.append("Delivery address: Customer will provide it later\n");
        } else {
            JsonNode address = payload.path("deliveryAddress");
            text.append("Delivery address: ").append(address.path("line1").asText());
            if (!address.path("line2").asText().isBlank())
                text.append(", ").append(address.path("line2").asText());
            text.append(", ").append(address.path("city").asText())
                    .append(", ").append(address.path("state").asText())
                    .append(' ').append(address.path("postalCode").asText())
                    .append(", ").append(address.path("countryCode").asText()).append('\n');
        }
        text.append("\nItems:\n");
        for (JsonNode item : payload.path("items")) {
            text.append("- ").append(item.path("type").asText()).append(": ")
                    .append(item.path("name").asText()).append(" × ")
                    .append(item.path("quantity").asInt()).append('\n');
            if (!item.path("description").asText().isBlank())
                text.append("  Description: ").append(item.path("description").asText()).append('\n');
            if (!item.path("customizationDetails").asText().isBlank())
                text.append("  Personalization: ").append(item.path("customizationDetails").asText()).append('\n');
            if (item.hasNonNull("variant"))
                text.append("  Selected variant: ").append(item.path("variant").toString()).append('\n');
            if (item.hasNonNull("personalization"))
                text.append("  Personalization fields: ").append(item.path("personalization").toString()).append('\n');
            for (JsonNode component : item.path("components")) {
                text.append("  Component: ").append(component.path("name").asText())
                        .append(" × ").append(component.path("quantity").asInt());
                if (!component.path("customizationDetails").asText().isBlank())
                    text.append(" · ").append(component.path("customizationDetails").asText());
                text.append('\n');
            }
        }
        if (!payload.path("message").asText().isBlank())
            text.append("\nCustomer message:\n").append(payload.path("message").asText()).append('\n');
        return text.toString();
    }

    private String formatQuote(JsonNode payload) {
        return "Quotation for Crafttory enquiry " + payload.path("referenceCode").asText() + "\n"
                + "Quoted amount: ₹" + payload.path("quoteAmount").asText() + "\n\n"
                + payload.path("customerFacingNotes").asText("") + "\n\n"
                + "Please reply to this email or contact the Crafttory team to confirm or decline.";
    }
}
