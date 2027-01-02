package in.crafttory.crafttory_backend.order.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderOutboxWorker {
    private final OrderOutboxService outbox;
    public OrderOutboxWorker(OrderOutboxService outbox) { this.outbox = outbox; }

    @Scheduled(fixedDelayString = "${crafttory.outbox.poll-ms:5000}")
    public void dispatch() { outbox.dispatchBatch(10); }
}
