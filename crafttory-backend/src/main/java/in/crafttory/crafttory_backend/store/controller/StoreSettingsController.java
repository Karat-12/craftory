package in.crafttory.crafttory_backend.store.controller;

import in.crafttory.crafttory_backend.store.dto.AdminStoreSettingsView;
import in.crafttory.crafttory_backend.store.dto.PublicStoreSettingsView;
import in.crafttory.crafttory_backend.store.dto.UpdateStoreSettingsRequest;
import in.crafttory.crafttory_backend.store.service.StoreSettingsService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StoreSettingsController {
    private final StoreSettingsService service;

    public StoreSettingsController(StoreSettingsService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/store-settings")
    public PublicStoreSettingsView getPublic() { return service.getPublic(); }

    @GetMapping("/api/v1/admin/store-settings")
    public AdminStoreSettingsView getAdmin() { return service.getAdmin(); }

    @PutMapping("/api/v1/admin/store-settings")
    public AdminStoreSettingsView update(@Valid @RequestBody UpdateStoreSettingsRequest request,
            @AuthenticationPrincipal String adminEmail) {
        return service.update(request, adminEmail);
    }
}
