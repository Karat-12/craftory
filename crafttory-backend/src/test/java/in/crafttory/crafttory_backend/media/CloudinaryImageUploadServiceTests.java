package in.crafttory.crafttory_backend.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.media.config.CloudinaryCredentials;
import in.crafttory.crafttory_backend.media.dto.ImageUploadView;
import in.crafttory.crafttory_backend.media.service.CloudinaryImageUploadService;
import in.crafttory.crafttory_backend.media.service.ImageResource;
import java.io.IOException;
import java.util.Map;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class CloudinaryImageUploadServiceTests {
    private Cloudinary cloudinary;
    private Uploader uploader;
    private CloudinaryImageUploadService service;

    @BeforeEach
    void setUp() {
        cloudinary = mock(Cloudinary.class);
        uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        service = new CloudinaryImageUploadService(cloudinary,
                new CloudinaryCredentials("cloud-name", "api-key", "api-secret"));
    }

    @Test
    void uploadsVerifiedJpegIntoProductFolderAndReturnsSecureMetadata() throws Exception {
        byte[] content = {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 1, 2};
        MultipartFile file = new MockMultipartFile("file", "untrusted-name.jpg",
                "image/jpeg", content);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "secure_url", "https://res.cloudinary.com/test/image/upload/example.jpg",
                "public_id", "crafttory/products/generated-id",
                "format", "jpg",
                "bytes", 5,
                "width", 640,
                "height", 480));

        ImageUploadView uploaded = service.upload(file, ImageResource.PRODUCTS);

        assertThat(uploaded.secureUrl()).startsWith("https://");
        assertThat(uploaded.publicId()).isEqualTo("crafttory/products/generated-id");
        assertThat(uploaded.format()).isEqualTo("jpg");
        assertThat(uploaded.bytes()).isEqualTo(5);
        assertThat(uploaded.width()).isEqualTo(640);
        assertThat(uploaded.height()).isEqualTo(480);
        ArgumentCaptor<Map> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(eq(content), options.capture());
        assertThat(options.getValue())
                .containsEntry("folder", "crafttory/products")
                .containsEntry("resource_type", "image")
                .containsEntry("overwrite", false);
        assertThat(options.getValue().get("public_id")).isNotEqualTo("untrusted-name.jpg");
    }

    @Test
    void customerPersonalizationUploadsUseTheirOwnCloudinaryFolder() throws Exception {
        byte[] content = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};
        MultipartFile file = new MockMultipartFile("file", "customer-image.jpg", "image/jpeg", content);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "secure_url", "https://res.cloudinary.com/test/image/upload/example.jpg",
                "public_id", "crafttory/personalizations/generated",
                "format", "jpg"));

        assertThat(service.upload(file, ImageResource.PERSONALIZATION).secureUrl())
                .isEqualTo("https://res.cloudinary.com/test/image/upload/example.jpg");
        ArgumentCaptor<Map> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(eq(content), options.capture());
        assertThat(options.getValue()).containsEntry("folder", "crafttory/personalizations");
    }

    @Test
    void acceptsPngAndWebpSignaturesRegardlessOfUntrustedClientMimeType() throws Exception {
        MultipartFile png = new MockMultipartFile("file", "misnamed.bin", "application/octet-stream",
                new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
        MultipartFile webp = new MockMultipartFile("file", "anything.png", "image/png",
                new byte[] {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'});
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "secure_url", "https://res.cloudinary.com/test/image/upload/example",
                "public_id", "generated",
                "format", "png",
                "bytes", 8));

        assertThat(service.upload(png, ImageResource.PACKAGES).format()).isEqualTo("png");
        assertThat(service.upload(webp, ImageResource.PACKAGES).secureUrl()).startsWith("https://");
    }

    @Test
    void rejectsUnsupportedContentAndOversizedFilesBeforeCallingCloudinary() {
        MultipartFile unsupported = new MockMultipartFile("file", "payload.png",
                "image/png", new byte[] {'M', 'Z', 1, 2});
        MultipartFile oversized = new MockMultipartFile("file", "large.png",
                "image/png", new byte[(int) CloudinaryImageUploadService.MAX_IMAGE_BYTES + 1]);

        assertThatThrownBy(() -> service.upload(unsupported, ImageResource.PRODUCTS))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThatThrownBy(() -> service.upload(oversized, ImageResource.PRODUCTS))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus())
                .isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @Test
    void rejectsEmptyFileAndReportsMissingCloudinaryConfiguration() {
        MultipartFile empty = new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);
        assertThatThrownBy(() -> service.upload(empty, ImageResource.PRODUCTS))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Choose an image");

        CloudinaryImageUploadService unconfigured =
                new CloudinaryImageUploadService(cloudinary, new CloudinaryCredentials("", "", ""));
        MultipartFile validJpeg = new MockMultipartFile("file", "image.jpg", "image/jpeg",
                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff});
        assertThatThrownBy(() -> unconfigured.upload(validJpeg, ImageResource.PRODUCTS))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void mapsCloudinaryTransportFailuresToSafeApiErrors() throws Exception {
        MultipartFile validJpeg = new MockMultipartFile("file", "image.jpg", "image/jpeg",
                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff});
        when(uploader.upload(any(byte[].class), anyMap()))
                .thenThrow(new IOException("private upstream detail"));

        assertThatThrownBy(() -> service.upload(validJpeg, ImageResource.PACKAGES))
                .isInstanceOf(ApiException.class)
                .hasMessage("The image could not be uploaded. Please try again");
    }

    @Test
    void mapsCloudinaryApiRejectionsToSafeApiErrors() throws Exception {
        MultipartFile validJpeg = new MockMultipartFile("file", "image.jpg", "image/jpeg",
                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff});
        when(uploader.upload(any(byte[].class), anyMap()))
                .thenThrow(new IllegalArgumentException("private upstream detail"));

        assertThatThrownBy(() -> service.upload(validJpeg, ImageResource.PACKAGES))
                .isInstanceOf(ApiException.class)
                .hasMessage("The image could not be uploaded. Please try again");
    }
}
