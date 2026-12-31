package in.crafttory.crafttory_backend.product.service;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.common.util.CatalogueRules;
import in.crafttory.crafttory_backend.product.dto.AdminProductView;
import in.crafttory.crafttory_backend.product.dto.ProductRequest;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;

    public AdminProductService(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminProductView> list(int page, int size) {
        validatePage(page, size);
        Page<ProductEntity> result = products.findAllByOrderByNameAscIdAsc(PageRequest.of(page, size));
        Map<UUID, String> categoryNames = categories.findAllById(result.getContent().stream()
                .map(ProductEntity::getCategoryId).distinct().toList()).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, CategoryEntity::getName));
        return new PageResponse<>(result.getContent().stream()
                .map(product -> view(product, categoryNames.get(product.getCategoryId()))).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AdminProductView get(UUID id) {
        ProductEntity product = products.findById(id).orElseThrow(this::notFound);
        String categoryName = categories.findById(product.getCategoryId())
                .map(CategoryEntity::getName).orElse(null);
        return view(product, categoryName);
    }

    @Transactional
    public AdminProductView create(ProductRequest request) {
        CategoryEntity category = categories.findById(request.categoryId()).orElseThrow(this::categoryNotFound);
        String slug = CatalogueRules.normalizeSlug(request.slug(), 220);
        ensureSlugAvailable(slug, null);
        ProductEntity product = new ProductEntity(UUID.randomUUID(), category.getId(),
                clean(request.name()), slug, cleanNullable(request.shortDescription()),
                cleanNullable(request.description()),
                CatalogueRules.validatePricing(request.pricingMode(), request.price()), request.price(),
                CatalogueRules.validateImageUrl(request.imageUrl()), cleanNullable(request.imageAlt()),
                request.available(), request.active());
        return view(products.save(product), category.getName());
    }

    @Transactional
    public AdminProductView update(UUID id, ProductRequest request) {
        if (products.lockForUpdate(id).isEmpty()) throw notFound();
        ProductEntity product = products.findById(id).orElseThrow(this::notFound);
        CategoryEntity category = categories.findById(request.categoryId()).orElseThrow(this::categoryNotFound);
        String slug = CatalogueRules.normalizeSlug(request.slug(), 220);
        ensureSlugAvailable(slug, id);
        product.update(category.getId(), clean(request.name()), slug,
                cleanNullable(request.shortDescription()), cleanNullable(request.description()),
                CatalogueRules.validatePricing(request.pricingMode(), request.price()), request.price(),
                CatalogueRules.validateImageUrl(request.imageUrl()), cleanNullable(request.imageAlt()),
                request.available(), request.active());
        return view(product, category.getName());
    }

    private void ensureSlugAvailable(String slug, UUID currentId) {
        boolean exists = currentId == null ? products.existsBySlugIgnoreCase(slug)
                : products.existsBySlugIgnoreCaseAndIdNot(slug, currentId);
        if (exists) throw new ApiException(HttpStatus.CONFLICT, "PRODUCT_SLUG_EXISTS",
                "A product with this slug already exists");
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100)
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION",
                    "Page must be non-negative and size between 1 and 100");
    }

    private AdminProductView view(ProductEntity product, String categoryName) {
        return new AdminProductView(product.getId(), product.getCategoryId(), categoryName,
                product.getName(), product.getSlug(), product.getShortDescription(),
                product.getDescription(), product.getPricingMode(), product.getPrice(),
                product.getCurrencyCode(), product.getImageUrl(), product.getImageAlt(),
                product.isAvailable(), product.isActive());
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "The requested product was not found");
    }

    private ApiException categoryNotFound() {
        return new ApiException(HttpStatus.BAD_REQUEST, "CATEGORY_NOT_FOUND",
                "Choose an existing category for the product");
    }

    private String clean(String value) { return value.trim(); }
    private String cleanNullable(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
