package in.crafttory.crafttory_backend.giftpackage.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.giftpackage.dto.PackageView;
import in.crafttory.crafttory_backend.giftpackage.entity.GiftPackageEntity;
import in.crafttory.crafttory_backend.giftpackage.entity.PackageItemEntity;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.PackageItemRepository;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Service
public class GiftPackageService {
    private final GiftPackageRepository packages;
    private final PackageItemRepository packageItems;
    private final ProductRepository products;
    private final CategoryRepository categories;

    public GiftPackageService(GiftPackageRepository packages, PackageItemRepository packageItems,
            ProductRepository products, CategoryRepository categories) {
        this.packages = packages;
        this.packageItems = packageItems;
        this.products = products;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public PageResponse<PackageView> list(int page, int size, boolean featuredOnly) {
        Page<GiftPackageEntity> result = packages.findPublic(featuredOnly, PageRequest.of(page, size));
        List<UUID> packageIds = result.getContent().stream().map(GiftPackageEntity::getId).toList();
        List<PackageItemEntity> componentRows = packageIds.isEmpty() ? List.of()
                : packageItems.findByPackageIdInAndActiveTrueOrderByPackageIdAscDisplayOrderAscIdAsc(packageIds);
        List<UUID> productIds = componentRows.stream().filter(c -> "PRODUCT".equals(c.getComponentType()))
                .map(PackageItemEntity::getProductId).distinct().sorted().toList();
        Map<UUID, ProductEntity> productsById = productIds.isEmpty() ? Map.of()
                : products.findAllById(productIds).stream()
                        .collect(Collectors.toMap(ProductEntity::getId, Function.identity()));
        Map<UUID, List<PackageItemEntity>> componentsByPackage = componentRows.stream()
                .collect(Collectors.groupingBy(PackageItemEntity::getPackageId));
        return new PageResponse<>(result.getContent().stream().map(p -> view(p,
                        componentsByPackage.getOrDefault(p.getId(), List.of()).stream()
                                .map(c -> componentView(c, productsById)).toList()))
                        .toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PackageView detail(String slug) {
        List<UUID> packageIds = packages.lockPublicPackageBySlug(slug);
        if (packageIds.isEmpty()) throw unavailable();
        UUID packageId = packageIds.getFirst();
        packageItems.lockActiveForShareOrdered(List.of(packageId));
        List<PackageItemEntity> components =
                packageItems.findByPackageIdAndActiveTrueOrderByDisplayOrderAscIdAsc(packageId);
        List<UUID> productIds = components.stream().filter(c -> "PRODUCT".equals(c.getComponentType()))
                .map(PackageItemEntity::getProductId).distinct().sorted(Comparator.naturalOrder()).toList();
        Map<UUID, ProductEntity> byId = lockAndLoadProducts(productIds);
        List<UUID> categoryIds = byId.values().stream().map(ProductEntity::getCategoryId)
                .filter(java.util.Objects::nonNull).distinct().sorted().toList();
        if (!categoryIds.isEmpty()
                && categories.lockForShareOrdered(categoryIds).size() != categoryIds.size()) throw unavailable();
        Map<UUID, CategoryEntity> categoryById = categories.findAllById(categoryIds).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, Function.identity()));
        if (categoryIds.stream().anyMatch(id -> categoryById.get(id) == null
                || !categoryById.get(id).isActive())) throw unavailable();
        if (components.stream().anyMatch(c -> "PRODUCT".equals(c.getComponentType())
                && !eligible(byId.get(c.getProductId())))) throw unavailable();
        GiftPackageEntity giftPackage = packages.findPublicBySlug(slug).orElseThrow(this::unavailable);
        return view(giftPackage, components.stream().map(c -> componentView(c, byId)).toList());
    }

    private Map<UUID, ProductEntity> lockAndLoadProducts(Collection<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        products.lockForShareOrdered(ids);
        return products.findAllById(ids).stream().collect(Collectors.toMap(ProductEntity::getId, Function.identity()));
    }

    private boolean eligible(ProductEntity product) {
        return product != null && product.isActive() && product.isAvailable()
                && (product.getVariants() == null || !product.getVariants().isArray()
                        || product.getVariants().isEmpty())
                && product.getFulfilmentType() != null
                && (!"READY_STOCK".equals(product.getFulfilmentType())
                        || product.getStockQuantity() != null && product.getStockQuantity() > 0);
    }

    private PackageView.ComponentView componentView(PackageItemEntity component, Map<UUID, ProductEntity> byId) {
        ProductEntity product = "PRODUCT".equals(component.getComponentType())
                ? byId.get(component.getProductId()) : null;
        return new PackageView.ComponentView(component.getComponentType(), component.getProductId(),
                product == null ? component.getCustomName() : product.getName(),
                component.getDescription(), component.getQuantity(), component.getCustomizationDetails(),
                component.getDisplayOrder(), component.isOptional());
    }

    private PackageView view(GiftPackageEntity p, List<PackageView.ComponentView> components) {
        return new PackageView(p.getId(), p.getName(), p.getSlug(),
                p.getShortDescription(), p.getDescription(), p.getImageUrl(), p.getImageAlt(),
                p.isAvailable() && !components.isEmpty(),
                p.isFeatured(), components, p.getTier(), p.getFeaturedImageUrl());
    }

    private ApiException unavailable() {
        return new ApiException(HttpStatus.NOT_FOUND, "PACKAGE_NOT_FOUND",
                "The requested package is not available");
    }
}
