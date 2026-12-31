package in.crafttory.crafttory_backend.giftpackage.controller;

import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.giftpackage.dto.AdminPackageView;
import in.crafttory.crafttory_backend.giftpackage.dto.PackageRequest;
import in.crafttory.crafttory_backend.giftpackage.service.AdminGiftPackageService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/packages")
public class AdminGiftPackageController {
    private final AdminGiftPackageService service;

    public AdminGiftPackageController(AdminGiftPackageService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<AdminPackageView> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(page, size);
    }

    @GetMapping("/{id}")
    public AdminPackageView get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminPackageView create(@Valid @RequestBody PackageRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public AdminPackageView update(@PathVariable UUID id, @Valid @RequestBody PackageRequest request) {
        return service.update(id, request);
    }
}
