package in.crafttory.crafttory_backend.order.repository;

import in.crafttory.crafttory_backend.order.entity.EnquiryEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface EnquiryRepository extends JpaRepository<EnquiryEntity, UUID> {
    java.util.Optional<EnquiryEntity> findByIdempotencyKey(String idempotencyKey);
    Page<EnquiryEntity> findAllByStatus(String status, Pageable pageable);
    long countByStatus(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from EnquiryEntity e where e.id = :id")
    java.util.Optional<EnquiryEntity> findForUpdate(@Param("id") UUID id);
}
