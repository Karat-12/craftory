package in.crafttory.crafttory_backend.store.repository;

import in.crafttory.crafttory_backend.store.entity.StoreSettingsEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreSettingsRepository extends JpaRepository<StoreSettingsEntity, UUID> {
    Optional<StoreSettingsEntity> findBySingletonKey(short singletonKey);
}
