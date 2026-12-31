package in.crafttory.crafttory_backend.media.dto;

public record ImageUploadView(String secureUrl, String publicId, String format,
        long bytes, Integer width, Integer height) {}
