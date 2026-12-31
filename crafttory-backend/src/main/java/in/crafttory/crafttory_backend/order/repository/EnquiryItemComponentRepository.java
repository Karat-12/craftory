package in.crafttory.crafttory_backend.order.repository;

import in.crafttory.crafttory_backend.order.entity.EnquiryItemComponentEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnquiryItemComponentRepository extends JpaRepository<EnquiryItemComponentEntity, UUID> {
    List<EnquiryItemComponentEntity> findByEnquiryItemIdInOrderByEnquiryItemIdAscDisplayOrderSnapshotAscIdAsc(
            Collection<UUID> enquiryItemIds);
}
