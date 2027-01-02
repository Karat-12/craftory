package in.crafttory.crafttory_backend.order.repository;

import in.crafttory.crafttory_backend.order.entity.QuoteRevisionEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface QuoteRevisionRepository extends JpaRepository<QuoteRevisionEntity, UUID> {
    List<QuoteRevisionEntity> findByEnquiryIdOrderByRevisionNumberDesc(UUID enquiryId);
    Optional<QuoteRevisionEntity> findTopByEnquiryIdOrderByRevisionNumberDesc(UUID enquiryId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from QuoteRevisionEntity q where q.id = :id and q.enquiryId = :enquiryId")
    Optional<QuoteRevisionEntity> findForUpdate(@Param("id") UUID id, @Param("enquiryId") UUID enquiryId);
}
