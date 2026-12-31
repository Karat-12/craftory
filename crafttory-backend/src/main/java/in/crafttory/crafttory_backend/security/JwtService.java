package in.crafttory.crafttory_backend.security;

import tools.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private static final long TOKEN_LIFETIME_SECONDS = 3600;
    private static final String HEADER = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private final ObjectMapper objectMapper;
    private final String secret;

    public JwtService(ObjectMapper objectMapper,
            @Value("${CRAFTTORY_JWT_SECRET:}") String secret) {
        this.objectMapper = objectMapper;
        this.secret = secret;
    }

    public IssuedToken issue(String email) {
        Instant expires = Instant.now().plusSeconds(TOKEN_LIFETIME_SECONDS);
        try {
            String payload = encode(objectMapper.writeValueAsBytes(Map.of(
                    "sub", email, "role", "ADMIN", "iat", Instant.now().getEpochSecond(),
                    "exp", expires.getEpochSecond())));
            String unsigned = HEADER + "." + payload;
            return new IssuedToken(unsigned + "." + sign(unsigned), expires);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not issue administrator token", exception);
        }
    }

    public boolean isConfigured() {
        return secret.getBytes(StandardCharsets.UTF_8).length >= 32;
    }

    public String validateAndGetSubject(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3 || !HEADER.equals(parts[0]) || !MessageDigest.isEqual(
                    parts[2].getBytes(StandardCharsets.US_ASCII),
                    sign(parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII))) return null;
            Map<?, ?> claims = objectMapper.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            Object expiry = claims.get("exp");
            Object subject = claims.get("sub");
            if (!(expiry instanceof Number number) || number.longValue() <= Instant.now().getEpochSecond()
                    || !(subject instanceof String email) || !"ADMIN".equals(claims.get("role"))) return null;
            return email;
        } catch (Exception exception) {
            return null;
        }
    }

    private String sign(String input) throws Exception {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalStateException("CRAFTTORY_JWT_SECRET must contain at least 32 bytes");
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return encode(mac.doFinal(input.getBytes(StandardCharsets.US_ASCII)));
    }

    private String encode(byte[] bytes) { return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }

    public record IssuedToken(String value, Instant expiresAt) {}
}
