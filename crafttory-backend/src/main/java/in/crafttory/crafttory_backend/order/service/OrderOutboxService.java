package in.crafttory.crafttory_backend.order.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.order.dto.NotificationOutboxView;
import in.crafttory.crafttory_backend.order.entity.OrderOutboxEntity;
import in.crafttory.crafttory_backend.order.repository.OrderOutboxRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
public class OrderOutboxService {
    private static final int MAX_ATTEMPTS = 8;
    private final OrderOutboxRepository outbox;
    private final ResendEmailClient emailClient;
    private final OrderOutboxTransactions transactions;
    private final int dailyLimit;

    public OrderOutboxService(OrderOutboxRepository outbox, ResendEmailClient emailClient,
            OrderOutboxTransactions transactions,
            @Value("${crafttory.resend.daily-limit:100}") int dailyLimit) {
        this.outbox = outbox;
        this.emailClient = emailClient;
        this.transactions = transactions;
        this.dailyLimit = dailyLimit;
    }

    public int dispatchBatch(int batchSize) {
        if (dailyLimit <= 0) return 0;
        Instant now = Instant.now();
        Instant dayStart = now.truncatedTo(ChronoUnit.DAYS);
        long sentToday = outbox.countSentSince(dayStart);
        if (sentToday >= dailyLimit) return 0;
        List<UUID> ids = outbox.findReadyIds(now, now.minusSeconds(600), batchSize);
        for (UUID id : ids) {
            if (sentToday >= dailyLimit) break;
            Claimed claimed = transactions.claim(id);
            if (claimed == null) continue;
            try {
                String providerMessageId = emailClient.send(
                        claimed.eventType, claimed.idempotencyKey, claimed.payload);
                transactions.markSent(id, providerMessageId);
                sentToday++;
            } catch (RuntimeException exception) {
                transactions.markFailed(id, safeReason(exception));
            }
        }
        return ids.size();
    }

    @Transactional(readOnly = true)
    public List<NotificationOutboxView> listFailed() {
        return outbox.findByStatusOrderByCreatedAtAsc("FAILED").stream().map(this::view).toList();
    }

    @Transactional
    public NotificationOutboxView retry(UUID id) {
        OrderOutboxEntity row = outbox.findForUpdate(id).orElseThrow(this::notFound);
        if (!"FAILED".equals(row.getStatus()))
            throw new ApiException(HttpStatus.CONFLICT, "NOTIFICATION_NOT_FAILED",
                    "Only failed notifications can be retried");
        row.retry();
        return view(row);
    }

    private String safeReason(RuntimeException exception) {
        String reason = exception.getMessage();
        if (reason == null || reason.isBlank()) reason = exception.getClass().getSimpleName();
        return reason.length() > 900 ? reason.substring(0, 900) : reason;
    }
    private NotificationOutboxView view(OrderOutboxEntity e) {
        return new NotificationOutboxView(e.getId(), e.getEnquiryId(), e.getEventType(),
                e.getStatus(), e.getAttempts(), e.getProviderMessageId(), e.getFailureReason(),
                e.getNextAttemptAt(), e.getCreatedAt());
    }
    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "The notification was not found");
    }
    public record Claimed(String eventType, String idempotencyKey, JsonNode payload) {}
}
