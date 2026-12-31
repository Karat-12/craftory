package in.crafttory.crafttory_backend.auth.controller;

import in.crafttory.crafttory_backend.auth.dto.LoginRequest;
import in.crafttory.crafttory_backend.auth.dto.LoginResponse;
import in.crafttory.crafttory_backend.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/auth")
public class AdminAuthController {
    private final AuthService service;
    public AdminAuthController(AuthService service) { this.service = service; }
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) { return service.login(request); }
    @GetMapping("/me")
    public LoginResponse.AdminView me(@AuthenticationPrincipal String email) {
        return service.currentAdmin(email);
    }
}
