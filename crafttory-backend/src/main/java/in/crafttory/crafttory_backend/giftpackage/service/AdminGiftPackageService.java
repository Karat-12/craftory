package in.crafttory.crafttory_backend.giftpackage.service;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.common.util.CatalogueRules;
import in.crafttory.crafttory_backend.giftpackage.dto.AdminPackageView;
import in.crafttory.crafttory_backend.giftpackage.dto.PackageRequest;
import in.crafttory.crafttory_backend.giftpackage.entity.GiftPackageEntity;
import in.crafttory.crafttory_backend.giftpackage.entity.PackageItemEntity;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.PackageItemRepository;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.math.BigDecimal;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminGiftPackageService {
    private final GiftPackageRepository packages;
    private final PackageItemRepository packageItems;
    private final ProductRepository products;
    private final CategoryRepository categories;

    public AdminGiftPackageService(GiftPackageRepository packages, PackageItemRepository packageItems,
            ProductRepository products, CategoryRepository categories) {
        this.packages = packages;
        this.packageItems = packageItems;
        this.products = products;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminPackageView> list(int page, int size) {
        validatePage(page, size);
        Page<GiftPackageEntity> result = packages.findAll(PageRequest.of(page, size,
                Sort.by(Sort.Direction.ASC, "name").and(Sort.by("id"))));
        List<GiftPackageEntity> rows = result.getContent();
        Map<UUID, List<PackageItemEntity>> components = componentsByPackage(rows.stream()
                .map(GiftPackageEntity::getId).toList());
        Map<UUID, ProductEntity> productsById = loadProducts(components.values().stream()
                .flatMap(Collection::stream).filter(item -> "PRODUCT".equals(item.getComponentType()))
                .map(PackageItemEntity::getProductId).distinct().toList());
        Map<UUID, CategoryEntity> categoriesById = loadCategories(rows.stream()
                .map(GiftPackageEntity::getCategoryId)
                .collect(Collectors.toCollection(ArrayList::new)), productsById.values());
        List<AdminPackageView> content = rows.stream().map(giftPackage -> view(giftPackage,
                components.getOrDefault(giftPackage.getId(), List.of()), productsById, categoriesById)).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AdminPackageView get(UUID id) {
        GiftPackageEntity giftPackage = packages.findById(id).orElseThrow(this::notFound);
        List<PackageItemEntity> componentRows =
                packageItems.findByPackageIdAndActiveTrueOrderByDisplayOrderAscIdAsc(id);
        Map<UUID, ProductEntity> productsById = loadProducts(componentRows.stream()
                .filter(item -> "PRODUCT".equals(item.getComponentType()))
                .map(PackageItemEntity::getProductId).distinct().toList());
        Map<UUID, CategoryEntity> categoriesById =
                loadCategories(giftPackage.getCategoryId() == null ? List.of()
                        : List.of(giftPackage.getCategoryId()), productsById.values());
        return view(giftPackage, componentRows, productsById, categoriesById);
    }

    @Transactional
    public AdminPackageView create(PackageRequest request) {
        CategoryEntity category = findOptionalCategory(request.categoryId());
        String slug = CatalogueRules.normalizeSlug(request.slug(), 220);
        ensureSlugAvailable(slug, null);
        List<ResolvedComponent> resolved = resolveComponents(request.components());
        ensureAvailablePackageHasComponents(request.available(), resolved);
        Pricing pricing = pricing(request, null);
        String tier = resolveTier(request.tier(), category, null);
        List<ProductEntity> componentProducts = lockAndLoadProducts(resolved);
        lockAndLoadCategories(category == null ? null : category.getId(), componentProducts);

        GiftPackageEntity giftPackage = new GiftPackageEntity(UUID.randomUUID(),
                category == null ? null : category.getId(),
                clean(request.name()), slug, cleanNullable(request.shortDescription()),
                cleanNullable(request.description()),
                pricing.mode(), pricing.price(),
                CatalogueRules.validateImageUrl(request.imageUrl()), cleanNullable(request.imageAlt()),
                request.available(), request.active(), request.featured());
        giftPackage.updatePackageMetadata(tier, cleanNullable(request.imagePublicId()),
                request.imageMetadata(), CatalogueRules.validateImageUrl(request.featuredImageUrl()));
        packages.saveAndFlush(giftPackage);
        List<PackageItemEntity> savedComponents = persistComponents(giftPackage.getId(), resolved);
        Map<UUID, ProductEntity> byId = componentProducts.stream()
                .collect(Collectors.toMap(ProductEntity::getId, Function.identity()));
        Map<UUID, CategoryEntity> categoryMap = categories.findAllById(
                collectCategoryIds(category == null ? List.of() : List.of(category.getId()), componentProducts)).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, Function.identity()));
        return view(giftPackage, savedComponents, byId, categoryMap);
    }

    @Transactional
    public AdminPackageView update(UUID id, PackageRequest request) {
        if (packages.lockForUpdate(id).isEmpty()) throw notFound();
        packageItems.lockByPackageForUpdateOrdered(id);
        GiftPackageEntity giftPackage = packages.findById(id).orElseThrow(this::notFound);
        CategoryEntity category = findOptionalCategory(request.categoryId());
        UUID retainedCategoryId = category == null ? giftPackage.getCategoryId() : category.getId();
        String slug = CatalogueRules.normalizeSlug(request.slug(), 220);
        ensureSlugAvailable(slug, id);
        List<ResolvedComponent> resolved = resolveComponents(request.components());
        ensureAvailablePackageHasComponents(request.available(), resolved);
        Pricing pricing = pricing(request, giftPackage);
        String tier = resolveTier(request.tier(), category, giftPackage.getTier());
        List<ProductEntity> componentProducts = lockAndLoadProducts(resolved);
        lockAndLoadCategories(retainedCategoryId, componentProducts);

        giftPackage.update(retainedCategoryId, clean(request.name()), slug,
                cleanNullable(request.shortDescription()), cleanNullable(request.description()),
                pricing.mode(), pricing.price(),
                CatalogueRules.validateImageUrl(request.imageUrl()), cleanNullable(request.imageAlt()),
                request.available(), request.active(), request.featured());
        giftPackage.updatePackageMetadata(tier, cleanNullable(request.imagePublicId()),
                request.imageMetadata(), CatalogueRules.validateImageUrl(request.featuredImageUrl()));
        packageItems.findByPackageIdAndActiveTrueOrderByDisplayOrderAscIdAsc(id)
                .forEach(PackageItemEntity::deactivate);
        List<PackageItemEntity> savedComponents = persistComponents(id, resolved);
        Map<UUID, ProductEntity> byId = componentProducts.stream()
                .collect(Collectors.toMap(ProductEntity::getId, Function.identity()));
        Map<UUID, CategoryEntity> categoryMap = categories.findAllById(
                collectCategoryIds(retainedCategoryId == null ? List.of() : List.of(retainedCategoryId), componentProducts)).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, Function.identity()));
        return view(giftPackage, savedComponents, byId, categoryMap);
    }

    private List<ResolvedComponent> resolveComponents(List<PackageRequest.ComponentRequest> requested) {
        List<ResolvedComponent> resolved = new ArrayList<>();
        for (PackageRequest.ComponentRequest component : requested) {
            String type = component.type().trim().toUpperCase(java.util.Locale.ROOT);
            String name = cleanNullable(component.name());
            if ("PRODUCT".equals(type)) {
                if (component.productId() == null || name != null)
                    throw CatalogueRules.invalid("Product components require a productId and no custom name");
                resolved.add(new ResolvedComponent(type, component.productId(), null,
                        cleanNullable(component.description()), cleanNullable(component.customizationDetails()),
                        component.quantity(), component.displayOrder(), component.optional()));
            } else if ("CUSTOM".equals(type)) {
                if (component.productId() != null || name == null)
                    throw CatalogueRules.invalid("Custom components require a name and no productId");
                resolved.add(new ResolvedComponent(type, null, name,
                        cleanNullable(component.description()), cleanNullable(component.customizationDetails()),
                        component.quantity(), component.displayOrder(), component.optional()));
            } else {
                throw CatalogueRules.invalid("Package component type must be PRODUCT or CUSTOM");
            }
        }
        return resolved;
    }

    private void ensureAvailablePackageHasComponents(boolean available, List<ResolvedComponent> components) {
        if (available && components.isEmpty())
            throw CatalogueRules.invalid("Add package contents before marking the package available");
    }

    private Pricing pricing(PackageRequest request, GiftPackageEntity existing) {
        if (request.pricingMode() == null) {
            if (request.price() != null)
                throw CatalogueRules.invalid("A price requires an explicit pricingMode");
            return existing == null
                    ? new Pricing("QUOTE_ONLY", null)
                    : new Pricing(existing.getPricingMode(), existing.getPrice());
        }
        return new Pricing(CatalogueRules.validatePricing(request.pricingMode(), request.price()),
                request.price());
    }

    private String resolveTier(String requestedTier, CategoryEntity category, String existingTier) {
        String tier = requestedTier == null || requestedTier.isBlank()
                ? existingTier : requestedTier.trim().toUpperCase(java.util.Locale.ROOT);
        if ((tier == null || tier.isBlank()) && category != null) {
            String categorySlug = category.getSlug();
            if (categorySlug != null) {
                tier = switch (categorySlug.toLowerCase(java.util.Locale.ROOT)) {
                    case "basic" -> "BASIC";
                    case "curated" -> "CURATED";
                    case "premium" -> "PREMIUM";
                    default -> null;
                };
            }
        }
        if (!List.of("BASIC", "CURATED", "PREMIUM").contains(tier))
            throw CatalogueRules.invalid("Package tier must be BASIC, CURATED or PREMIUM");
        return tier;
    }

    private List<ProductEntity> lockAndLoadProducts(List<ResolvedComponent> components) {
        List<UUID> ids = components.stream().filter(c -> "PRODUCT".equals(c.type))
                .map(ResolvedComponent::productId).distinct().sorted().toList();
        if (ids.isEmpty()) return List.of();
        if (products.lockForUpdateOrdered(ids).size() != ids.size())
            throw new ApiException(HttpStatus.BAD_REQUEST, "PRODUCT_NOT_FOUND",
                    "One or more package products do not exist");
        List<ProductEntity> loaded = products.findAllById(ids);
        if (loaded.size() != ids.size())
            throw new ApiException(HttpStatus.BAD_REQUEST, "PRODUCT_NOT_FOUND",
                    "One or more package products do not exist");
        return loaded;
    }

    private void lockAndLoadCategories(UUID packageCategoryId, List<ProductEntity> componentProducts) {
        List<UUID> ids = collectCategoryIds(packageCategoryId == null ? List.of() : List.of(packageCategoryId),
                componentProducts);
        if (!ids.isEmpty() && categories.lockForShareOrdered(ids).size() != ids.size())
            throw categoryNotFound();
    }

    private List<UUID> collectCategoryIds(Collection<UUID> baseIds, Collection<ProductEntity> componentProducts) {
        return java.util.stream.Stream.concat(baseIds.stream(),
                componentProducts.stream().map(ProductEntity::getCategoryId)).filter(java.util.Objects::nonNull)
                .distinct().sorted().toList();
    }

    private Map<UUID, CategoryEntity> loadCategories(Collection<UUID> packageCategoryIds,
            Collection<ProductEntity> componentProducts) {
        return categories.findAllById(collectCategoryIds(packageCategoryIds, componentProducts)).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, Function.identity()));
    }

    private Map<UUID, ProductEntity> loadProducts(Collection<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        return products.findAllById(ids).stream().collect(Collectors.toMap(ProductEntity::getId, Function.identity()));
    }

    private Map<UUID, List<PackageItemEntity>> componentsByPackage(Collection<UUID> packageIds) {
        if (packageIds.isEmpty()) return Map.of();
        return packageItems.findByPackageIdInAndActiveTrueOrderByIdAsc(packageIds).stream()
                .collect(Collectors.groupingBy(PackageItemEntity::getPackageId));
    }

    private List<PackageItemEntity> persistComponents(UUID packageId, List<ResolvedComponent> components) {
        List<PackageItemEntity> rows = components.stream().map(component -> {
            PackageItemEntity row = new PackageItemEntity(UUID.randomUUID(), packageId, component.type,
                    component.productId, component.name, component.description, component.customizationDetails,
                    component.quantity, component.displayOrder);
            row.setOptional(component.optional);
            return row;
        }).toList();
        return packageItems.saveAll(rows);
    }

    private AdminPackageView view(GiftPackageEntity giftPackage, List<PackageItemEntity> components,
            Map<UUID, ProductEntity> productsById, Map<UUID, CategoryEntity> categoriesById) {
        CategoryEntity category = categoriesById.get(giftPackage.getCategoryId());
        List<AdminPackageView.ComponentView> componentViews = components.stream()
                .sorted(Comparator.comparingInt(PackageItemEntity::getDisplayOrder)
                        .thenComparing(PackageItemEntity::getId))
                .map(component -> {
                    ProductEntity product = "PRODUCT".equals(component.getComponentType())
                            ? productsById.get(component.getProductId()) : null;
                    return new AdminPackageView.ComponentView(component.getId(), component.getComponentType(),
                            component.getProductId(), product == null ? component.getCustomName() : product.getName(),
                            component.getDescription(), component.getCustomizationDetails(),
                            component.getQuantity(), component.getDisplayOrder(), component.isOptional());
                }).toList();
        boolean eligible = giftPackage.isActive() && giftPackage.isAvailable() && !components.isEmpty()
                && components.stream().filter(item -> "PRODUCT".equals(item.getComponentType()))
                        .allMatch(item -> {
                            ProductEntity product = productsById.get(item.getProductId());
                            CategoryEntity productCategory = product == null ? null
                                    : categoriesById.get(product.getCategoryId());
                            return product != null && product.isActive() && product.isAvailable()
                                    && (product.getVariants() == null || !product.getVariants().isArray()
                                            || product.getVariants().isEmpty())
                                    && product.getFulfilmentType() != null
                                    && (!"READY_STOCK".equals(product.getFulfilmentType())
                                            || product.getStockQuantity() != null
                                                    && product.getStockQuantity() > 0)
                                    && productCategory != null && productCategory.isActive();
                        });
        return new AdminPackageView(giftPackage.getId(), giftPackage.getCategoryId(),
                category == null ? null : category.getName(), giftPackage.getName(), giftPackage.getSlug(),
                giftPackage.getShortDescription(), giftPackage.getDescription(), giftPackage.getPricingMode(),
                giftPackage.getPrice(), giftPackage.getCurrencyCode(), giftPackage.getImageUrl(),
                giftPackage.getImageAlt(), giftPackage.isAvailable(), giftPackage.isActive(),
                giftPackage.isFeatured(), eligible, componentViews, giftPackage.getTier(),
                giftPackage.getImagePublicId(), giftPackage.getImageMetadata(), giftPackage.getFeaturedImageUrl());
    }

    private void ensureSlugAvailable(String slug, UUID currentId) {
        boolean exists = currentId == null ? packages.existsBySlugIgnoreCase(slug)
                : packages.existsBySlugIgnoreCaseAndIdNot(slug, currentId);
        if (exists) throw new ApiException(HttpStatus.CONFLICT, "PACKAGE_SLUG_EXISTS",
                "A package with this slug already exists");
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100)
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION",
                    "Page must be non-negative and size between 1 and 100");
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "PACKAGE_NOT_FOUND", "The requested package was not found");
    }

    private ApiException categoryNotFound() {
        return new ApiException(HttpStatus.BAD_REQUEST, "CATEGORY_NOT_FOUND",
                "Choose an existing category for the package and its products");
    }

    private String clean(String value) { return value.trim(); }
    private String cleanNullable(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private CategoryEntity findOptionalCategory(UUID id) {
        return id == null ? null : categories.findById(id).orElseThrow(this::categoryNotFound);
    }

    private record ResolvedComponent(String type, UUID productId, String name, String description,
            String customizationDetails, int quantity, int displayOrder, boolean optional) {}
    private record Pricing(String mode, BigDecimal price) {}
}
