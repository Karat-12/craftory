package in.crafttory.crafttory_backend.giftpackage.controller;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.giftpackage.dto.PackageView;
import in.crafttory.crafttory_backend.giftpackage.service.GiftPackageService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/packages")
public class GiftPackageController {
    private final GiftPackageService service;
    public GiftPackageController(GiftPackageService service) { this.service = service; }

    @GetMapping
    public PageResponse<PackageView> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "false") boolean featured) {
        if (page < 0 || size < 1 || size > 100)
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Page must be non-negative and size between 1 and 100");
        return service.list(page, size, featured);
    }

    @GetMapping("/{slug}")
    public PackageView detail(@PathVariable String slug) { return service.detail(slug); }
}
