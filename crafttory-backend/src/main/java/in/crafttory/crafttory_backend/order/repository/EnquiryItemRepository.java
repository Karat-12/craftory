package in.crafttory.crafttory_backend.order.repository;

import in.crafttory.crafttory_backend.order.entity.EnquiryItemEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnquiryItemRepository extends JpaRepository<EnquiryItemEntity, UUID> {
    List<EnquiryItemEntity> findByEnquiryIdOrderByCreatedAtAscIdAsc(UUID enquiryId);
}
