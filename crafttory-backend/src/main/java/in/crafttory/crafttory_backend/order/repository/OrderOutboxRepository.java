package in.crafttory.crafttory_backend.order.repository;

import in.crafttory.crafttory_backend.order.entity.OrderOutboxEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface OrderOutboxRepository extends JpaRepository<OrderOutboxEntity, UUID> {
    @Query(value = """
            select id from public.order_outbox
            where ((status in ('PENDING','FAILED') and next_attempt_at <= :now)
                or (status = 'SENDING' and updated_at <= :staleBefore))
              and attempts < 8
            order by created_at, id limit :batch
            """, nativeQuery = true)
    List<UUID> findReadyIds(@Param("now") Instant now, @Param("staleBefore") Instant staleBefore,
            @Param("batch") int batch);

    @Query(value = "select count(*) from public.order_outbox where status = 'SENT' and updated_at >= :since",
            nativeQuery = true)
    long countSentSince(@Param("since") Instant since);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderOutboxEntity o where o.id = :id")
    java.util.Optional<OrderOutboxEntity> findForUpdate(@Param("id") UUID id);

    List<OrderOutboxEntity> findByStatusOrderByCreatedAtAsc(String status);
}
