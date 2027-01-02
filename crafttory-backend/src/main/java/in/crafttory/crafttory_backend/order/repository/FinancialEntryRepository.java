package in.crafttory.crafttory_backend.order.repository;

import in.crafttory.crafttory_backend.order.entity.FinancialEntryEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinancialEntryRepository extends JpaRepository<FinancialEntryEntity, UUID> {
    List<FinancialEntryEntity> findByRecordedOnBetweenOrderByRecordedOnAscCreatedAtAsc(
            LocalDate from, LocalDate to);
    List<FinancialEntryEntity> findByEnquiryIdOrderByRecordedOnAscCreatedAtAsc(UUID enquiryId);
    List<FinancialEntryEntity> findByEnquiryIdAndRecordedOnBetweenOrderByRecordedOnAscCreatedAtAsc(
            UUID enquiryId, LocalDate from, LocalDate to);
}
