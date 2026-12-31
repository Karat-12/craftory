package in.crafttory.crafttory_backend.media.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.media.config.CloudinaryCredentials;
import in.crafttory.crafttory_backend.media.dto.ImageUploadView;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CloudinaryImageUploadService {
    public static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private final Cloudinary cloudinary;
    private final CloudinaryCredentials credentials;

    public CloudinaryImageUploadService(Cloudinary cloudinary, CloudinaryCredentials credentials) {
        this.cloudinary = cloudinary;
        this.credentials = credentials;
    }

    public ImageUploadView upload(MultipartFile file, ImageResource resource) {
        if (file == null || file.isEmpty()) {
            throw invalidImage("Choose an image to upload");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "IMAGE_TOO_LARGE",
                    "Images must be 10 MB or smaller");
        }
        byte[] content;
        String format;
        try {
            content = file.getBytes();
            format = detectFormat(content);
        } catch (IOException exception) {
            throw invalidImage("The uploaded image could not be read");
        }
        if (format == null) {
            throw invalidImage("Use a valid JPG, PNG or WebP image");
        }
        requireCloudinaryConfiguration();

        Map<?, ?> result;
        try {
            String publicId = UUID.randomUUID().toString();
            result = cloudinary.uploader().upload(content, ObjectUtils.asMap(
                    "resource_type", "image",
                    "folder", resource.getFolder(),
                    "public_id", publicId,
                    "overwrite", false,
                    "format", format));
        } catch (IOException | RuntimeException exception) {
            throw uploadFailed();
        }
        String secureUrl = stringValue(result, "secure_url");
        if (secureUrl == null || !secureUrl.startsWith("https://")) {
            throw uploadFailed();
        }
        return new ImageUploadView(secureUrl, stringValue(result, "public_id"),
                stringValue(result, "format"), numberValue(result, "bytes", content.length),
                nullableNumberValue(result, "width"), nullableNumberValue(result, "height"));
    }

    private void requireCloudinaryConfiguration() {
        if (!credentials.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "IMAGE_UPLOAD_NOT_CONFIGURED",
                    "Image uploads are not configured on this service");
        }
    }

    private String detectFormat(byte[] content) {
        if (content.length >= 3 && (content[0] & 0xff) == 0xff
                && (content[1] & 0xff) == 0xd8 && (content[2] & 0xff) == 0xff) {
            return "jpg";
        }
        if (content.length >= 8 && (content[0] & 0xff) == 0x89
                && content[1] == 'P' && content[2] == 'N' && content[3] == 'G'
                && (content[4] & 0xff) == 0x0d && (content[5] & 0xff) == 0x0a
                && (content[6] & 0xff) == 0x1a && (content[7] & 0xff) == 0x0a) {
            return "png";
        }
        if (content.length >= 12 && content[0] == 'R' && content[1] == 'I'
                && content[2] == 'F' && content[3] == 'F'
                && content[8] == 'W' && content[9] == 'E'
                && content[10] == 'B' && content[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private String stringValue(Map<?, ?> values, String key) {
        Object value = values.get(key);
        return value instanceof String text ? text : null;
    }

    private long numberValue(Map<?, ?> values, String key, long fallback) {
        Integer value = nullableNumberValue(values, key);
        return value == null ? fallback : value;
    }

    private Integer nullableNumberValue(Map<?, ?> values, String key) {
        Object value = values.get(key);
        return value instanceof Number number ? number.intValue() : null;
    }

    private ApiException invalidImage(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", message);
    }

    private ApiException uploadFailed() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "IMAGE_UPLOAD_FAILED",
                "The image could not be uploaded. Please try again");
    }
}
