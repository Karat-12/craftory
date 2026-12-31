package in.crafttory.crafttory_backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class JwtServiceTests {
    private static final String SECRET = "a-random-secret-with-at-least-32-bytes-long";

    @Test
    void issuesSignedAdminTokenAndRejectsTampering() {
        JwtService service = new JwtService(new ObjectMapper(), SECRET);
        String token = service.issue("admin@example.invalid").value();

        assertThat(service.validateAndGetSubject(token)).isEqualTo("admin@example.invalid");
        assertThat(service.validateAndGetSubject(token + "x")).isNull();
    }

    @Test
    void requiresAnEnvironmentProvidedStrongSigningSecret() {
        JwtService service = new JwtService(new ObjectMapper(), "too-short");

        assertThatThrownBy(() -> service.issue("admin@example.invalid"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(service.validateAndGetSubject("not.a.jwt")).isNull();
    }
}
