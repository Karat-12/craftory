package in.crafttory.crafttory_backend.media.config;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CloudinaryConfiguration {
    @Bean
    CloudinaryCredentials cloudinaryCredentials() {
        return new CloudinaryCredentials(environmentValue("CLOUDINARY_CLOUD_NAME"),
                environmentValue("CLOUDINARY_API_KEY"), environmentValue("CLOUDINARY_API_SECRET"));
    }

    @Bean
    Cloudinary cloudinary(CloudinaryCredentials credentials) {
        return new Cloudinary(ObjectUtils.asMap(
                "cloud_name", credentials.cloudName(),
                "api_key", credentials.apiKey(),
                "api_secret", credentials.apiSecret(),
                "secure", true));
    }

    private String environmentValue(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value;
    }
}
