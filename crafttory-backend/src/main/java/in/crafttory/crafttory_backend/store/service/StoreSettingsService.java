package in.crafttory.crafttory_backend.store.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.util.CatalogueRules;
import in.crafttory.crafttory_backend.store.dto.AdminStoreSettingsView;
import in.crafttory.crafttory_backend.store.dto.PublicStoreSettingsView;
import in.crafttory.crafttory_backend.store.dto.UpdateStoreSettingsRequest;
import in.crafttory.crafttory_backend.store.entity.StoreSettingsEntity;
import in.crafttory.crafttory_backend.store.repository.StoreSettingsRepository;
import in.crafttory.crafttory_backend.user.entity.UserEntity;
import in.crafttory.crafttory_backend.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StoreSettingsService {
    private static final short SINGLETON_KEY = 1;
    private final StoreSettingsRepository settings;
    private final UserRepository users;

    public StoreSettingsService(StoreSettingsRepository settings, UserRepository users) {
        this.settings = settings;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public PublicStoreSettingsView getPublic() {
        return settings.findBySingletonKey(SINGLETON_KEY).map(this::publicView)
                .orElseThrow(this::missingSettings);
    }

    @Transactional(readOnly = true)
    public AdminStoreSettingsView getAdmin() {
        return settings.findBySingletonKey(SINGLETON_KEY).map(this::adminView)
                .orElseThrow(this::missingSettings);
    }

    @Transactional
    public AdminStoreSettingsView update(UpdateStoreSettingsRequest request, String adminEmail) {
        UserEntity admin = users.findByEmailIgnoreCase(adminEmail)
                .filter(user -> user.isActive() && "ADMIN".equals(user.getRole()))
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "ADMIN_REQUIRED",
                        "Administrator access is required"));
        StoreSettingsEntity current = settings.findBySingletonKey(SINGLETON_KEY)
                .orElseThrow(this::missingSettings);
        current.update(request.displayName().trim(), request.contactEmail().trim(),
                cleanNullable(request.contactPhone()), CatalogueRules.validateWebUrl(request.instagramUrl()),
                CatalogueRules.validateWebUrl(request.facebookUrl()),
                CatalogueRules.validateWebUrl(request.websiteUrl()), admin.getId());
        return adminView(current);
    }

    private PublicStoreSettingsView publicView(StoreSettingsEntity value) {
        return new PublicStoreSettingsView(value.getDisplayName(), value.getContactEmail(),
                value.getContactPhone(), value.getInstagramUrl(), value.getFacebookUrl(),
                value.getWebsiteUrl());
    }

    private AdminStoreSettingsView adminView(StoreSettingsEntity value) {
        return new AdminStoreSettingsView(value.getId(), value.getDisplayName(), value.getContactEmail(),
                value.getContactPhone(), value.getInstagramUrl(), value.getFacebookUrl(),
                value.getWebsiteUrl(), value.getUpdatedBy(), value.getUpdatedAt());
    }

    private ApiException missingSettings() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "STORE_SETTINGS_UNAVAILABLE",
                "Store settings are not configured");
    }

    private String cleanNullable(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
