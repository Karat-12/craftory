package in.crafttory.crafttory_backend.media.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class CloudinaryConfigurationTests {
    @Test
    void readsCredentialsFromSpringEnvironmentProperties() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("CLOUDINARY_CLOUD_NAME", "test-cloud")
                .withProperty("CLOUDINARY_API_KEY", "test-key")
                .withProperty("CLOUDINARY_API_SECRET", "test-secret");

        CloudinaryCredentials credentials =
                new CloudinaryConfiguration().cloudinaryCredentials(environment);

        assertThat(credentials).isEqualTo(
                new CloudinaryCredentials("test-cloud", "test-key", "test-secret"));
    }
}
