package in.crafttory.crafttory_backend.order.controller;

import in.crafttory.crafttory_backend.order.dto.NotificationOutboxView;
import in.crafttory.crafttory_backend.order.service.OrderOutboxService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/notifications")
public class AdminNotificationController {
    private final OrderOutboxService outbox;
    public AdminNotificationController(OrderOutboxService outbox) { this.outbox = outbox; }

    @GetMapping("/failed")
    public List<NotificationOutboxView> failed() { return outbox.listFailed(); }

    @PostMapping("/{id}/retry")
    public NotificationOutboxView retry(@PathVariable UUID id) { return outbox.retry(id); }
}
