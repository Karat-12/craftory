package in.crafttory.crafttory_backend.giftpackage.repository;

import in.crafttory.crafttory_backend.giftpackage.entity.PackageItemEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PackageItemRepository extends JpaRepository<PackageItemEntity, UUID> {
    List<PackageItemEntity> findByPackageIdAndActiveTrueOrderByDisplayOrderAscIdAsc(UUID packageId);
    List<PackageItemEntity> findByPackageIdInAndActiveTrueOrderByIdAsc(Collection<UUID> packageIds);
    List<PackageItemEntity> findByPackageIdInAndActiveTrueOrderByPackageIdAscDisplayOrderAscIdAsc(
            Collection<UUID> packageIds);

    @Query(value = "select id from public.package_items where package_id in (:packageIds) and active = true order by id for share",
            nativeQuery = true)
    List<UUID> lockActiveForShareOrdered(@Param("packageIds") Collection<UUID> packageIds);

    @Query(value = "select id from public.package_items where package_id = :packageId order by id for update",
            nativeQuery = true)
    List<UUID> lockByPackageForUpdateOrdered(@Param("packageId") UUID packageId);
}
