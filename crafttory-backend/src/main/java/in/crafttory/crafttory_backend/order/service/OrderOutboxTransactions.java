package in.crafttory.crafttory_backend.order.service;

import in.crafttory.crafttory_backend.order.entity.OrderOutboxEntity;
import in.crafttory.crafttory_backend.order.repository.OrderOutboxRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
public class OrderOutboxTransactions {
    private static final int MAX_ATTEMPTS = 8;
    private final OrderOutboxRepository outbox;
    public OrderOutboxTransactions(OrderOutboxRepository outbox) { this.outbox = outbox; }

    @Transactional
    public OrderOutboxService.Claimed claim(UUID id) {
        OrderOutboxEntity row = outbox.findForUpdate(id).orElse(null);
        Instant now = Instant.now();
        boolean staleSending = row != null && "SENDING".equals(row.getStatus())
                && !row.getUpdatedAt().isAfter(now.minusSeconds(600));
        if (row == null || row.getNextAttemptAt().isAfter(now)
                || !(List.of("PENDING", "FAILED").contains(row.getStatus()) || staleSending)
                || row.getAttempts() >= MAX_ATTEMPTS) return null;
        row.claim();
        return new OrderOutboxService.Claimed(row.getEventType(), row.getIdempotencyKey(), row.getPayload());
    }

    @Transactional
    public void markSent(UUID id, String providerMessageId) {
        outbox.findForUpdate(id).ifPresent(row -> row.sent(providerMessageId));
    }

    @Transactional
    public void markFailed(UUID id, String reason) {
        outbox.findForUpdate(id).ifPresent(row -> {
            int attempts = row.getAttempts() + 1;
            long seconds = Math.min(21_600L, 30L * (1L << Math.min(attempts - 1, 10)));
            row.failed(attempts, Instant.now().plusSeconds(seconds), reason, attempts >= MAX_ATTEMPTS);
        });
    }
}
