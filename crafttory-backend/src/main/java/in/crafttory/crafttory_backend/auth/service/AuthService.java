package in.crafttory.crafttory_backend.auth.service;

import in.crafttory.crafttory_backend.auth.dto.LoginRequest;
import in.crafttory.crafttory_backend.auth.dto.LoginResponse;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.security.JwtService;
import in.crafttory.crafttory_backend.user.entity.UserEntity;
import in.crafttory.crafttory_backend.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        if (!jwtService.isConfigured())
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AUTH_NOT_CONFIGURED",
                    "Administrator authentication is not configured");
        if (request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS", "Email or password is incorrect");
        UserEntity admin = users.findByEmailIgnoreCase(request.email().trim())
                .filter(UserEntity::isActive)
                .filter(user -> passwordEncoder.matches(request.password(), user.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                        "INVALID_CREDENTIALS", "Email or password is incorrect"));
        JwtService.IssuedToken token = jwtService.issue(admin.getEmail());
        return new LoginResponse(token.value(), "Bearer", token.expiresAt(),
                new LoginResponse.AdminView(admin.getId(), admin.getName(), admin.getEmail(), admin.getRole()));
    }

    @Transactional(readOnly = true)
    public LoginResponse.AdminView currentAdmin(String email) {
        UserEntity admin = users.findByEmailIgnoreCase(email).filter(UserEntity::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                        "ADMIN_INACTIVE", "Administrator account is unavailable"));
        return new LoginResponse.AdminView(admin.getId(), admin.getName(), admin.getEmail(), admin.getRole());
    }
}
