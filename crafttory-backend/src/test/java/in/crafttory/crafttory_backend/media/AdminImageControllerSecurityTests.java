package in.crafttory.crafttory_backend.media;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.crafttory.crafttory_backend.common.exception.ApiExceptionHandler;
import in.crafttory.crafttory_backend.media.controller.AdminImageController;
import in.crafttory.crafttory_backend.media.dto.ImageUploadView;
import in.crafttory.crafttory_backend.media.service.CloudinaryImageUploadService;
import in.crafttory.crafttory_backend.media.service.ImageResource;
import in.crafttory.crafttory_backend.security.JwtService;
import in.crafttory.crafttory_backend.security.SecurityConfiguration;
import in.crafttory.crafttory_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminImageController.class)
@Import({SecurityConfiguration.class, ApiExceptionHandler.class})
class AdminImageControllerSecurityTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CloudinaryImageUploadService service;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository users;

    @Test
    void rejectsUnauthenticatedUploadRequests() throws Exception {
        mockMvc.perform(multipart("/api/v1/admin/images/products")
                        .file(new MockMultipartFile("file", "image.jpg", "image/jpeg",
                                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff})))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAuthenticatedNonAdminUploadRequests() throws Exception {
        mockMvc.perform(multipart("/api/v1/admin/images/products")
                        .file(new MockMultipartFile("file", "image.jpg", "image/jpeg",
                                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff}))
                        .with(user("customer").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void acceptsUploadRouteForAdminAndUsesTheFixedResourceFolder() throws Exception {
        when(service.upload(any(), eq(ImageResource.PRODUCTS))).thenReturn(new ImageUploadView(
                "https://res.cloudinary.com/test/image/upload/example.jpg",
                "crafttory/products/example", "jpg", 3, 10, 8));

        mockMvc.perform(multipart("/api/v1/admin/images/products")
                        .file(new MockMultipartFile("file", "image.jpg", "image/jpeg",
                                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff}))
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.secureUrl").value(
                        "https://res.cloudinary.com/test/image/upload/example.jpg"))
                .andExpect(jsonPath("$.publicId").value("crafttory/products/example"));
        verify(service).upload(any(), eq(ImageResource.PRODUCTS));
    }

    @Test
    void routesPackageImagesToTheirSeparateStorageFolder() throws Exception {
        when(service.upload(any(), eq(ImageResource.PACKAGES))).thenReturn(new ImageUploadView(
                "https://res.cloudinary.com/test/image/upload/example.webp",
                "crafttory/packages/example", "webp", 12, 12, 16));

        mockMvc.perform(multipart("/api/v1/admin/images/packages")
                        .file(new MockMultipartFile("file", "image.webp", "image/webp",
                                new byte[] {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}))
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").value("crafttory/packages/example"));
        verify(service).upload(any(), eq(ImageResource.PACKAGES));
    }
}
