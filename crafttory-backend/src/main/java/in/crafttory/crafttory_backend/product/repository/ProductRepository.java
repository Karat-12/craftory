package in.crafttory.crafttory_backend.product.repository;

import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {
    @Query("select p from ProductEntity p, CategoryEntity c where p.categoryId = c.id "
            + "and p.active = true and p.available = true and c.active = true "
            + "and (:categoryId is null or p.categoryId = :categoryId)")
    Page<ProductEntity> findPublic(@Param("categoryId") UUID categoryId, Pageable pageable);

    @Query("select p from ProductEntity p, CategoryEntity c where p.categoryId = c.id "
            + "and p.slug = :slug and p.active = true and p.available = true and c.active = true")
    Optional<ProductEntity> findPublicBySlug(@Param("slug") String slug);

    Page<ProductEntity> findAllByOrderByNameAscIdAsc(Pageable pageable);
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);
    Optional<ProductEntity> findBySlugIgnoreCase(String slug);

    @Query(value = "select id from public.products where id in (:ids) order by id for share",
            nativeQuery = true)
    List<UUID> lockForShareOrdered(@Param("ids") Collection<UUID> ids);

    @Query(value = "select id from public.products where id = :id for update",
            nativeQuery = true)
    List<UUID> lockForUpdate(@Param("id") UUID id);

    @Query(value = "select id from public.products where id in (:ids) order by id for update",
            nativeQuery = true)
    List<UUID> lockForUpdateOrdered(@Param("ids") Collection<UUID> ids);
}
