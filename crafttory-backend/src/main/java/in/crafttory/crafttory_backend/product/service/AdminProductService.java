package in.crafttory.crafttory_backend.product.service;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.common.util.CatalogueRules;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.product.dto.AdminProductView;
import in.crafttory.crafttory_backend.product.dto.ProductRequest;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.math.BigDecimal;
import java.util.function.Function;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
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
    private final GiftPackageRepository packages;

    public AdminProductService(ProductRepository products, CategoryRepository categories,
            GiftPackageRepository packages) {
        this.products = products;
        this.categories = categories;
        this.packages = packages;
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
        ensureProductCategory(category);
        String slug = CatalogueRules.normalizeSlug(request.slug(), 220);
        ensureSlugAvailable(slug, null);
        validateMetadata(request);
        Pricing pricing = pricing(request, null);
        boolean available = validateAvailability(request);
        ProductEntity product = new ProductEntity(UUID.randomUUID(), category.getId(),
                clean(request.name()), slug, cleanNullable(request.shortDescription()),
                cleanNullable(request.description()),
                pricing.mode(), pricing.price(),
                CatalogueRules.validateImageUrl(request.imageUrl()), cleanNullable(request.imageAlt()),
                available, request.active());
        product.updateQuotationMetadata(cleanNullable(request.sku()), normalizeFulfilment(request.fulfilmentType()),
                request.stockQuantity(), request.leadTimeDays(), request.featured(),
                metadata(request.variants(), true), metadata(request.personalizationFields(), true),
                cleanNullable(request.imagePublicId()), metadata(request.imageMetadata(), false));
        return view(products.save(product), category.getName());
    }

    @Transactional
    public AdminProductView update(UUID id, ProductRequest request) {
        if (products.lockForUpdate(id).isEmpty()) throw notFound();
        ProductEntity product = products.findById(id).orElseThrow(this::notFound);
        CategoryEntity category = categories.findById(request.categoryId()).orElseThrow(this::categoryNotFound);
        ensureProductCategory(category);
        String slug = CatalogueRules.normalizeSlug(request.slug(), 220);
        ensureSlugAvailable(slug, id);
        validateMetadata(request);
        Pricing pricing = pricing(request, product);
        boolean available = validateAvailability(request);
        product.update(category.getId(), clean(request.name()), slug,
                cleanNullable(request.shortDescription()), cleanNullable(request.description()),
                pricing.mode(), pricing.price(),
                CatalogueRules.validateImageUrl(request.imageUrl()), cleanNullable(request.imageAlt()),
                available, request.active());
        product.updateQuotationMetadata(cleanNullable(request.sku()), normalizeFulfilment(request.fulfilmentType()),
                request.stockQuantity(), request.leadTimeDays(), request.featured(),
                metadata(request.variants(), true), metadata(request.personalizationFields(), true),
                cleanNullable(request.imagePublicId()), metadata(request.imageMetadata(), false));
        return view(product, category.getName());
    }

    private void ensureSlugAvailable(String slug, UUID currentId) {
        boolean exists = currentId == null ? products.existsBySlugIgnoreCase(slug)
                : products.existsBySlugIgnoreCaseAndIdNot(slug, currentId);
        if (exists) throw new ApiException(HttpStatus.CONFLICT, "PRODUCT_SLUG_EXISTS",
                "A product with this slug already exists");
    }

    private void ensureProductCategory(CategoryEntity category) {
        if (packages.existsByCategoryId(category.getId()))
            throw CatalogueRules.invalid("Package-tier categories cannot be assigned to products");
    }

    private Pricing pricing(ProductRequest request, ProductEntity existing) {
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

    private boolean validateAvailability(ProductRequest request) {
        if (!request.available()) return false;
        JsonNode variants = request.variants();
        if (variants != null && variants.isArray() && !variants.isEmpty()) {
            for (JsonNode variant : variants) {
                if (variant.path("active").asBoolean() && variant.path("available").asBoolean()) {
                    String fulfilment = variant.path("fulfilmentType").isNull()
                            ? request.fulfilmentType() : variant.path("fulfilmentType").asText();
                    Integer stock = variant.path("stockQuantity").isNumber()
                            ? variant.path("stockQuantity").intValue() : request.stockQuantity();
                    if (usableFulfilment(fulfilment, stock)) return true;
                }
            }
            throw CatalogueRules.invalid("At least one active variant must have usable fulfilment before making a product available");
        }
        if (usableFulfilment(request.fulfilmentType(), request.stockQuantity())) return true;
        throw CatalogueRules.invalid("Configure usable fulfilment and availability before making a product available");
    }

    private boolean usableFulfilment(String fulfilment, Integer stock) {
        if (fulfilment == null || fulfilment.isBlank()) return false;
        if (!"READY_STOCK".equalsIgnoreCase(fulfilment)) return true;
        return stock != null && stock > 0;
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
                product.isAvailable(), product.isActive(), product.getSku(), product.getFulfilmentType(),
                product.getStockQuantity(), product.getLeadTimeDays(), product.isFeatured(),
                product.getVariants(), product.getPersonalizationOptions(), product.getImagePublicId(),
                product.getImageMetadata());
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

    private void validateMetadata(ProductRequest request) {
        validateArray(request.variants(), "variants", 100);
        validateArray(request.personalizationFields(), "personalizationFields", 100);
        JsonNode variants = request.variants();
        if (variants != null) {
            Set<String> variantIds = new HashSet<>();
            for (JsonNode variant : variants) {
                if (!variant.isObject() || !nonBlank(variant.get("id")) || !nonBlank(variant.get("name"))
                        || !variant.has("sku") || !variant.has("fulfilmentType")
                        || !variant.has("stockQuantity") || !variant.has("leadTimeDays")
                        || !isBoolean(variant.get("available")) || !isBoolean(variant.get("active"))
                        || !nullableText(variant.get("sku")) || !nullableText(variant.get("fulfilmentType"))
                        || !nullableNonNegativeInteger(variant.get("stockQuantity"))
                        || !nullableNonNegativeInteger(variant.get("leadTimeDays")))
                    throw CatalogueRules.invalid("Each variant must include id, name, sku, fulfilmentType, available, stockQuantity, leadTimeDays and active");
                if (!variantIds.add(variant.get("id").asText()))
                    throw CatalogueRules.invalid("Variant IDs must be unique within a product");
                for (String variantField : variant.propertyNames()) {
                    if (!java.util.Set.of("id", "name", "sku", "fulfilmentType", "available",
                            "stockQuantity", "leadTimeDays", "active").contains(variantField))
                        throw CatalogueRules.invalid("Variants contain unsupported fields");
                }
                if (variant.hasNonNull("fulfilmentType") && !ListSupport.FULFILMENT.contains(
                        variant.get("fulfilmentType").asText().toUpperCase(java.util.Locale.ROOT)))
                    throw CatalogueRules.invalid("Variant fulfilmentType is invalid");
            }
        }
        JsonNode fields = request.personalizationFields();
        if (fields != null) {
            Set<String> fieldKeys = new HashSet<>();
            for (JsonNode field : fields) {
                if (!field.isObject() || !nonBlank(field.get("key")) || !nonBlank(field.get("label"))
                        || !nonBlank(field.get("type")) || !isBoolean(field.get("required"))
                        || !field.path("options").isArray())
                    throw CatalogueRules.invalid("Each personalization field requires key, label, type and required");
                if (!fieldKeys.add(field.get("key").asText()))
                    throw CatalogueRules.invalid("Personalization field keys must be unique within a product");
                String type = field.path("type").asText().toUpperCase(java.util.Locale.ROOT);
                if (!java.util.Set.of("TEXT", "TEXTAREA", "SELECT", "IMAGE", "IMAGE_UPLOAD",
                        "MESSAGE", "PHOTO", "COLOR", "OTHER").contains(type))
                    throw CatalogueRules.invalid("Personalization type is not supported");
                for (String fieldName : field.propertyNames()) {
                    if (!java.util.Set.of("key", "label", "type", "required", "options", "placeholder",
                            "helpText", "imageUrl", "imagePublicId", "imageAlt", "maxLength").contains(fieldName))
                        throw CatalogueRules.invalid("Personalization fields contain unsupported data");
                }
                for (JsonNode option : field.path("options")) {
                    if (!option.isTextual() || option.asText().length() > 200)
                        throw CatalogueRules.invalid("Personalization options must be short text values");
                }
            }
        }
    }

    private void validateArray(JsonNode value, String name, int maximum) {
        if (value != null && (!value.isArray() || value.size() > maximum))
            throw CatalogueRules.invalid(name + " must be an array with at most " + maximum + " entries");
    }

    private boolean nonBlank(JsonNode node) { return node != null && node.isTextual() && !node.asText().isBlank(); }
    private boolean isBoolean(JsonNode node) { return node != null && node.isBoolean(); }
    private boolean nullableText(JsonNode node) { return node == null || node.isNull() || node.isTextual(); }
    private boolean nullableNonNegativeInteger(JsonNode node) {
        return node == null || node.isNull() || node.isIntegralNumber() && node.intValue() >= 0;
    }
    private String normalizeFulfilment(String value) {
        return value == null ? null : value.toUpperCase(java.util.Locale.ROOT);
    }
    private JsonNode metadata(JsonNode value, boolean array) {
        if (value != null) return value;
        return array ? JsonNodeFactory.instance.arrayNode() : JsonNodeFactory.instance.objectNode();
    }
    private static final class ListSupport {
        private static final java.util.Set<String> FULFILMENT =
                java.util.Set.of("READY_STOCK", "MADE_TO_ORDER", "SUPPLIER_BASED");
    }
    private record Pricing(String mode, BigDecimal price) {}
}
