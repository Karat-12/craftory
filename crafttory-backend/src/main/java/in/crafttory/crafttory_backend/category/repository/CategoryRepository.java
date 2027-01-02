package in.crafttory.crafttory_backend.category.repository;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<CategoryEntity, UUID> {
    List<CategoryEntity> findByActiveTrueOrderByDisplayOrderAscNameAsc();
    List<CategoryEntity> findAllByOrderByDisplayOrderAscNameAsc();
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);
    java.util.Optional<CategoryEntity> findBySlugIgnoreCase(String slug);

    @Query(value = "select id from public.categories where id = :id for update", nativeQuery = true)
    List<UUID> lockForUpdate(@Param("id") UUID id);

    @Query(value = "select id from public.categories where id in (:ids) order by id for share",
            nativeQuery = true)
    List<UUID> lockForShareOrdered(@Param("ids") Collection<UUID> ids);
}
