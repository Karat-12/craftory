package in.crafttory.crafttory_backend.media.controller;

import in.crafttory.crafttory_backend.common.service.PublicRateLimitService;
import in.crafttory.crafttory_backend.media.dto.ImageUploadView;
import in.crafttory.crafttory_backend.media.service.CloudinaryImageUploadService;
import in.crafttory.crafttory_backend.media.service.ImageResource;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/customer/personalization-images")
public class CustomerImageController {
    private final CloudinaryImageUploadService uploads;
    private final PublicRateLimitService rateLimits;

    public CustomerImageController(CloudinaryImageUploadService uploads, PublicRateLimitService rateLimits) {
        this.uploads = uploads;
        this.rateLimits = rateLimits;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ImageUploadView upload(@RequestPart("file") MultipartFile file, HttpServletRequest request) {
        rateLimits.check("personalization-image", request.getRemoteAddr(), 5, Duration.ofHours(1));
        return uploads.upload(file, ImageResource.PERSONALIZATION);
    }
}
