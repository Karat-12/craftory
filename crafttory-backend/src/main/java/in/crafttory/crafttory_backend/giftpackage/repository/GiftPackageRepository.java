package in.crafttory.crafttory_backend.giftpackage.repository;

import in.crafttory.crafttory_backend.giftpackage.entity.GiftPackageEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GiftPackageRepository extends JpaRepository<GiftPackageEntity, UUID> {
    @org.springframework.data.jpa.repository.Query(
            "select distinct gp.categoryId from GiftPackageEntity gp where gp.categoryId is not null")
    List<UUID> findLegacyTierCategoryIds();

    boolean existsByCategoryId(UUID categoryId);

    @Query(value = """
            select gp.* from public.gift_packages gp
            where gp.active = true
              and gp.available = true
              and (:featuredOnly = false or gp.featured = true)
              and exists (select 1 from public.package_items content
                    where content.package_id = gp.id and content.active = true)
              and not exists (
                select 1 from public.package_items pi
                left join public.products p on p.id = pi.product_id
                left join public.categories pc on pc.id = p.category_id
                where pi.package_id = gp.id and pi.active = true
                  and pi.component_type = 'PRODUCT'
                  and (p.id is null or p.active = false or p.available = false or pc.active = false
                       or jsonb_array_length(p.variants) > 0)
              )
            order by gp.featured desc, gp.created_at desc, gp.id
            """, countQuery = """
            select count(*) from public.gift_packages gp
            where gp.active = true
              and gp.available = true
              and (:featuredOnly = false or gp.featured = true)
              and exists (select 1 from public.package_items content
                    where content.package_id = gp.id and content.active = true)
              and not exists (
                select 1 from public.package_items pi
                left join public.products p on p.id = pi.product_id
                left join public.categories pc on pc.id = p.category_id
                where pi.package_id = gp.id and pi.active = true
                  and pi.component_type = 'PRODUCT'
                  and (p.id is null or p.active = false or p.available = false or pc.active = false
                       or jsonb_array_length(p.variants) > 0)
              )
            """, nativeQuery = true)
    Page<GiftPackageEntity> findPublic(@Param("featuredOnly") boolean featuredOnly, Pageable pageable);

    @Query(value = """
            select gp.* from public.gift_packages gp
            where gp.slug = :slug and gp.active = true and gp.available = true
              and exists (select 1 from public.package_items content
                    where content.package_id = gp.id and content.active = true)
              and not exists (
                select 1 from public.package_items pi
                left join public.products p on p.id = pi.product_id
                left join public.categories pc on pc.id = p.category_id
                where pi.package_id = gp.id and pi.active = true
                  and pi.component_type = 'PRODUCT'
                  and (p.id is null or p.active = false or p.available = false or pc.active = false
                       or jsonb_array_length(p.variants) > 0)
              )
            """, nativeQuery = true)
    Optional<GiftPackageEntity> findPublicBySlug(@Param("slug") String slug);

    @Query(value = "select gp.id from public.gift_packages gp "
            + "where gp.slug = :slug and gp.active = true and gp.available = true for share of gp",
            nativeQuery = true)
    List<UUID> lockPublicPackageBySlug(@Param("slug") String slug);

    @Query(value = "select id from public.gift_packages where id in (:ids) order by id for share",
            nativeQuery = true)
    List<UUID> lockForShareOrdered(@Param("ids") Collection<UUID> ids);

    @Query(value = "select id from public.gift_packages where id = :id for update",
            nativeQuery = true)
    List<UUID> lockForUpdate(@Param("id") UUID id);

    boolean existsBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, UUID id);
}
