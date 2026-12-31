package in.crafttory.crafttory_backend.common.util;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Locale;
import org.springframework.http.HttpStatus;

public final class CatalogueRules {
    private static final BigDecimal MAX_PRICE = new BigDecimal("9999999999.99");

    private CatalogueRules() {}

    public static String normalizeSlug(String value, int maxLength) {
        String slug = value == null ? "" : value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        if (slug.isBlank() || slug.length() > maxLength) {
            throw invalid("A valid slug is required");
        }
        return slug;
    }

    public static String validatePricing(String mode, BigDecimal price) {
        String normalized = mode == null ? "" : mode.trim().toUpperCase(Locale.ROOT);
        if ("FIXED".equals(normalized)) {
            if (price == null || price.signum() < 0 || price.scale() > 2
                    || price.compareTo(MAX_PRICE) > 0) {
                throw invalid("Fixed pricing requires a non-negative INR amount with at most two decimal places");
            }
            return normalized;
        }
        if ("QUOTE_ONLY".equals(normalized)) {
            if (price != null) throw invalid("Quote-only pricing cannot include a price");
            return normalized;
        }
        throw invalid("Pricing mode must be FIXED or QUOTE_ONLY");
    }

    public static String validateImageUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String candidate = value.trim();
        if (candidate.length() > 2048 || candidate.contains("\\") || candidate.contains("..")) {
            throw invalid("Image URL must be a safe HTTP(S) URL or root-relative path");
        }
        try {
            URI uri = URI.create(candidate);
            boolean external = uri.isAbsolute() && ("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme())) && uri.getHost() != null;
            boolean relative = !uri.isAbsolute() && candidate.startsWith("/")
                    && !candidate.startsWith("//");
            if (!external && !relative) throw invalid("Image URL must be a safe HTTP(S) URL or root-relative path");
        } catch (IllegalArgumentException exception) {
            throw invalid("Image URL must be a safe HTTP(S) URL or root-relative path");
        }
        return candidate;
    }

    public static String validateWebUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String candidate = value.trim();
        if (candidate.length() > 2048) throw invalid("Social and website links must be valid HTTP(S) URLs");
        try {
            URI uri = URI.create(candidate);
            if (!uri.isAbsolute() || uri.getHost() == null
                    || !("http".equalsIgnoreCase(uri.getScheme())
                            || "https".equalsIgnoreCase(uri.getScheme()))
                    || uri.getUserInfo() != null) {
                throw invalid("Social and website links must be valid HTTP(S) URLs");
            }
        } catch (IllegalArgumentException exception) {
            throw invalid("Social and website links must be valid HTTP(S) URLs");
        }
        return candidate;
    }

    public static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CATALOGUE_DATA", message);
    }
}
