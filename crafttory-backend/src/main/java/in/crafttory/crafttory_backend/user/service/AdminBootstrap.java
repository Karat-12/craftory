package in.crafttory.crafttory_backend.user.service;

import in.crafttory.crafttory_backend.user.entity.UserEntity;
import in.crafttory.crafttory_backend.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String name;
    private final String email;
    private final String password;

    public AdminBootstrap(UserRepository users, PasswordEncoder passwordEncoder,
            @Value("${CRAFTTORY_ADMIN_NAME:}") String name,
            @Value("${CRAFTTORY_ADMIN_EMAIL:}") String email,
            @Value("${CRAFTTORY_ADMIN_PASSWORD:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean noBootstrap = name.isBlank() && email.isBlank() && password.isBlank();
        if (noBootstrap) return;
        if (name.isBlank() || email.isBlank() || password.isBlank())
            throw new IllegalStateException("Set all CRAFTTORY_ADMIN_NAME, CRAFTTORY_ADMIN_EMAIL and CRAFTTORY_ADMIN_PASSWORD values together");
        if (password.length() < 12)
            throw new IllegalStateException("CRAFTTORY_ADMIN_PASSWORD must be at least 12 characters");
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalStateException("CRAFTTORY_ADMIN_PASSWORD must be no more than 72 UTF-8 bytes for BCrypt");
        if (name.length() > 160 || email.length() > 320)
            throw new IllegalStateException("CRAFTTORY_ADMIN_NAME and CRAFTTORY_ADMIN_EMAIL exceed database limits");
        if (!users.existsByEmailIgnoreCase(email.trim()))
            users.save(new UserEntity(name.trim(), email.trim(), passwordEncoder.encode(password)));
    }
}
