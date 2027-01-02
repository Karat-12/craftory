package in.crafttory.crafttory_backend.common.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.user.entity.UserEntity;
import in.crafttory.crafttory_backend.user.repository.UserRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AdminIdentityService {
    private final UserRepository users;

    public AdminIdentityService(UserRepository users) {
        this.users = users;
    }

    public UUID currentAdminId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ADMIN_REQUIRED",
                    "An authenticated administrator is required");
        }
        return users.findByEmailIgnoreCase(authentication.getName())
                .filter(UserEntity::isActive)
                .filter(user -> "ADMIN".equals(user.getRole()))
                .map(UserEntity::getId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "ADMIN_REQUIRED",
                        "An authenticated administrator is required"));
    }
}
