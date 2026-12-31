package in.crafttory.crafttory_backend.media.controller;

import in.crafttory.crafttory_backend.media.dto.ImageUploadView;
import in.crafttory.crafttory_backend.media.service.CloudinaryImageUploadService;
import in.crafttory.crafttory_backend.media.service.ImageResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/images")
public class AdminImageController {
    private final CloudinaryImageUploadService service;

    public AdminImageController(CloudinaryImageUploadService service) {
        this.service = service;
    }

    @PostMapping(path = "/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ImageUploadView uploadProductImage(@RequestPart("file") MultipartFile file) {
        return service.upload(file, ImageResource.PRODUCTS);
    }

    @PostMapping(path = "/packages", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ImageUploadView uploadPackageImage(@RequestPart("file") MultipartFile file) {
        return service.upload(file, ImageResource.PACKAGES);
    }
}
