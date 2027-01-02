package in.crafttory.crafttory_backend.common.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class PublicRateLimitService {
    private final JdbcTemplate jdbc;

    public PublicRateLimitService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void check(String scope, String clientAddress, int maximum, Duration window) {
        Instant now = Instant.now();
        Instant startsAfter = now.minus(window);
        String key = scope + ":" + hash(clientAddress == null ? "unknown" : clientAddress);
        jdbc.update("""
                INSERT INTO public.enquiry_request_limits AS limits(limit_key, window_started_at, request_count)
                VALUES (?, ?, 1)
                ON CONFLICT (limit_key) DO UPDATE SET
                    request_count = CASE
                        WHEN limits.window_started_at <= ? THEN 1
                        ELSE limits.request_count + 1
                    END,
                    window_started_at = CASE
                        WHEN limits.window_started_at <= ? THEN ?
                        ELSE limits.window_started_at
                    END
                """, key, Timestamp.from(now), Timestamp.from(startsAfter),
                Timestamp.from(startsAfter), Timestamp.from(now));
        Integer count = jdbc.queryForObject(
                "SELECT request_count FROM public.enquiry_request_limits WHERE limit_key = ?",
                Integer.class, key);
        if (count != null && count > maximum)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Too many requests. Please try again later");
    }

    @Scheduled(fixedDelayString = "${crafttory.rate-limit.cleanup-ms:3600000}")
    public void cleanupExpiredKeys() {
        jdbc.update("DELETE FROM public.enquiry_request_limits WHERE window_started_at < ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(1))));
    }

    private String hash(String address) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(address.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
