package in.crafttory.crafttory_backend.media.config;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class CloudinaryConfiguration {
    @Bean
    CloudinaryCredentials cloudinaryCredentials(Environment environment) {
        return new CloudinaryCredentials(
                environment.getProperty("CLOUDINARY_CLOUD_NAME", ""),
                environment.getProperty("CLOUDINARY_API_KEY", ""),
                environment.getProperty("CLOUDINARY_API_SECRET", ""));
    }

    @Bean
    Cloudinary cloudinary(CloudinaryCredentials credentials) {
        return new Cloudinary(ObjectUtils.asMap(
                "cloud_name", credentials.cloudName(),
                "api_key", credentials.apiKey(),
                "api_secret", credentials.apiSecret(),
                "secure", true));
    }
}
