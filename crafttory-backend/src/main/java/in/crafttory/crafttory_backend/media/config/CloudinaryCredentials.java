package in.crafttory.crafttory_backend.media.config;

public record CloudinaryCredentials(String cloudName, String apiKey, String apiSecret) {
    public boolean isConfigured() {
        return hasText(cloudName) && hasText(apiKey) && hasText(apiSecret);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
