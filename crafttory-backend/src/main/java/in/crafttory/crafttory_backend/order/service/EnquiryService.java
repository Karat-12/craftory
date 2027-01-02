package in.crafttory.crafttory_backend.order.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.giftpackage.entity.GiftPackageEntity;
import in.crafttory.crafttory_backend.giftpackage.entity.PackageItemEntity;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.PackageItemRepository;
import in.crafttory.crafttory_backend.order.dto.AdminEnquiryView;
import in.crafttory.crafttory_backend.order.dto.EnquiryRequest;
import in.crafttory.crafttory_backend.order.dto.EnquiryResponse;
import in.crafttory.crafttory_backend.order.entity.EnquiryEntity;
import in.crafttory.crafttory_backend.order.entity.EnquiryItemComponentEntity;
import in.crafttory.crafttory_backend.order.entity.EnquiryItemEntity;
import in.crafttory.crafttory_backend.order.entity.OrderOutboxEntity;
import in.crafttory.crafttory_backend.order.repository.EnquiryItemComponentRepository;
import in.crafttory.crafttory_backend.order.repository.EnquiryItemRepository;
import in.crafttory.crafttory_backend.order.repository.EnquiryRepository;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Service
public class EnquiryService {
    private static final BigDecimal MAX_DATABASE_AMOUNT = new BigDecimal("9999999999.99");
    private static final String ACKNOWLEDGEMENT = "Your enquiry has been received. Our team will follow up.";
    private final EnquiryRepository enquiries;
    private final EnquiryItemRepository items;
    private final EnquiryItemComponentRepository components;
    private final GiftPackageRepository packages;
    private final PackageItemRepository packageItems;
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final EntityManager entityManager;

    public EnquiryService(EnquiryRepository enquiries, EnquiryItemRepository items,
            EnquiryItemComponentRepository components, GiftPackageRepository packages,
            PackageItemRepository packageItems, ProductRepository products, CategoryRepository categories,
            EntityManager entityManager) {
        this.enquiries = enquiries;
        this.items = items;
        this.components = components;
        this.packages = packages;
        this.packageItems = packageItems;
        this.products = products;
        this.categories = categories;
        this.entityManager = entityManager;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnquiryResponse submit(EnquiryRequest request) {
        return submit(request, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnquiryResponse submit(EnquiryRequest request, String idempotencyKey) {
        validateRequest(request);
        String normalizedIdempotencyKey = trimToNull(idempotencyKey);
        if (normalizedIdempotencyKey != null) {
            if (normalizedIdempotencyKey.length() > 128)
                throw badRequest("Idempotency-Key must be 128 characters or fewer");
            EnquiryEntity existing = enquiries.findByIdempotencyKey(normalizedIdempotencyKey).orElse(null);
            if (existing != null) return existingPublicResponse(existing);
        }
        List<EnquiryRequest.Item> requested = request.items();
        List<UUID> packageIds = requested.stream().filter(i -> "PACKAGE".equals(i.type()))
                .map(EnquiryRequest.Item::packageId).distinct().sorted().toList();
        List<UUID> productIds = requested.stream().filter(i -> "PRODUCT".equals(i.type()))
                .map(EnquiryRequest.Item::productId).distinct().collect(Collectors.toCollection(ArrayList::new));

        if (!packageIds.isEmpty()) {
            List<UUID> locked = packages.lockForShareOrdered(packageIds);
            if (locked.size() != packageIds.size()) throw catalogueUnavailable();
            packageItems.lockActiveForShareOrdered(packageIds);
        }
        List<PackageItemEntity> packageComponents = packageIds.isEmpty() ? List.of()
                : packageItems.findByPackageIdInAndActiveTrueOrderByIdAsc(packageIds);
        packageComponents.stream().filter(c -> "PRODUCT".equals(c.getComponentType()))
                .map(PackageItemEntity::getProductId).forEach(productIds::add);
        List<UUID> distinctProducts = productIds.stream().distinct().sorted().toList();
        if (!distinctProducts.isEmpty()) {
            List<UUID> locked = products.lockForShareOrdered(distinctProducts);
            if (locked.size() != distinctProducts.size()) throw catalogueUnavailable();
        }

        Map<UUID, ProductEntity> productsById = products.findAllById(distinctProducts).stream()
                .collect(Collectors.toMap(ProductEntity::getId, Function.identity()));
        Map<UUID, GiftPackageEntity> packagesById = packages.findAllById(packageIds).stream()
                .collect(Collectors.toMap(GiftPackageEntity::getId, Function.identity()));
        List<UUID> categoryIds = productsById.values().stream().map(ProductEntity::getCategoryId)
                .filter(java.util.Objects::nonNull).distinct().sorted().toList();
        if (!categoryIds.isEmpty() && categories.lockForShareOrdered(categoryIds).size() != categoryIds.size())
            throw catalogueUnavailable();
        Map<UUID, CategoryEntity> categoriesById = categories.findAllById(categoryIds).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, Function.identity()));
        Map<UUID, List<PackageItemEntity>> componentsByPackage = packageComponents.stream()
                .collect(Collectors.groupingBy(PackageItemEntity::getPackageId));

        for (UUID id : distinctProducts) {
            ProductEntity product = productsById.get(id);
            CategoryEntity category = product == null ? null : categoriesById.get(product.getCategoryId());
            if (!eligible(product) || category == null || !category.isActive()) throw catalogueUnavailable();
        }
        for (UUID id : packageIds) {
            GiftPackageEntity giftPackage = packagesById.get(id);
            if (giftPackage == null || !giftPackage.isActive() || !giftPackage.isAvailable()
                    || componentsByPackage.getOrDefault(id, List.of()).isEmpty())
                throw catalogueUnavailable();
            List<PackageItemEntity> content = componentsByPackage.getOrDefault(id, List.of());
            if (content.stream().filter(c -> "PRODUCT".equals(c.getComponentType()))
                    .map(PackageItemEntity::getProductId).map(productsById::get)
                    .anyMatch(p -> !eligiblePackageComponent(p)))
                throw catalogueUnavailable();
        }

        EnquiryRequest.Delivery delivery = request.delivery();
        EnquiryRequest.Address address = delivery.address();
        BigDecimal budget = request.budget() == null ? null : request.budget().amount();
        List<ResolvedItem> resolved = new ArrayList<>();
        BigDecimal knownSubtotal = BigDecimal.ZERO;
        boolean hasPricedLines = false;
        boolean requiresQuote = false;
        for (EnquiryRequest.Item selection : requested) {
            ResolvedItem line = resolve(selection, productsById, packagesById,
                    componentsByPackage.getOrDefault(selection.packageId(), List.of()));
            resolved.add(line);
            if (line.price == null) {
                requiresQuote = true;
            } else {
                hasPricedLines = true;
                knownSubtotal = checkedAmount(knownSubtotal.add(line.price.multiply(BigDecimal.valueOf(line.quantity))));
            }
        }
        BigDecimal totalEstimate = requiresQuote ? null : knownSubtotal;
        UUID enquiryId = UUID.randomUUID();
        EnquiryEntity persistedEnquiry = new EnquiryEntity(enquiryId, request.customer().name().trim(),
                request.customer().phone().trim(), trimToNull(request.customer().email()), trimToNull(request.occasion()),
                request.recipient() == null ? null : trimToNull(request.recipient().name()),
                request.recipient() == null ? null : trimToNull(request.recipient().phone()),
                address == null ? null : trimToNull(address.line1()), address == null ? null : trimToNull(address.line2()),
                address == null ? null : trimToNull(address.city()), address == null ? null : trimToNull(address.state()),
                address == null ? null : trimToNull(address.postalCode()), address == null ? null : trimToNull(address.countryCode()),
                delivery.addressProvidedLater(), delivery.requestedDate(), budget, trimToNull(request.message()),
                hasPricedLines ? knownSubtotal : null, totalEstimate, requiresQuote);
        persistedEnquiry.setIdempotencyKey(normalizedIdempotencyKey);
        entityManager.persist(persistedEnquiry);
        entityManager.flush();
        entityManager.refresh(persistedEnquiry);

        List<EnquiryItemEntity> savedItems = new ArrayList<>();
        Map<UUID, List<EnquiryItemComponentEntity>> savedComponents = new HashMap<>();
        for (ResolvedItem line : resolved) {
            EnquiryItemEntity item = new EnquiryItemEntity(UUID.randomUUID(), persistedEnquiry.getId(),
                    line.type, line.productId, line.packageId, line.name, line.description,
                    line.quantity, line.price, line.customization, line.variantSnapshot,
                    line.personalizationSnapshot);
            entityManager.persist(item);
            savedItems.add(item);
            if ("PACKAGE".equals(line.type)) {
                List<EnquiryItemComponentEntity> packageSnapshots = line.components.stream().map(c ->
                        new EnquiryItemComponentEntity(UUID.randomUUID(), item.getId(), line.packageId,
                                c.getComponentType(), c.getProductId(), c.getId(), componentName(c, productsById),
                                c.getDescription(), c.getQuantity(), c.getCustomizationDetails(), c.getDisplayOrder()))
                        .toList();
                packageSnapshots.forEach(entityManager::persist);
                savedComponents.put(item.getId(), packageSnapshots);
            }
        }
        entityManager.persist(new OrderOutboxEntity(UUID.randomUUID(), persistedEnquiry.getId(),
                "ENQUIRY_CREATED", "enquiry:" + persistedEnquiry.getId() + ":created",
                notificationPayload(persistedEnquiry, resolved, productsById)));
        entityManager.flush();
        return publicResponse(persistedEnquiry, savedItems, savedComponents);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminEnquiryView.ListItem> list(String status, int page, int size) {
        if (page < 0 || size < 1 || size > 100)
            throw badRequest("Page must be non-negative and size between 1 and 100");
        PageRequest request = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")
                .and(Sort.by(Sort.Direction.ASC, "id")));
        Page<EnquiryEntity> result;
        if (status == null || status.isBlank()) result = enquiries.findAll(request);
        else result = enquiries.findAllByStatus(parseStatus(status).name(), request);
        return new PageResponse<>(result.getContent().stream().map(this::listView).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AdminEnquiryView getAdmin(UUID id) {
        EnquiryEntity enquiry = enquiries.findById(id).orElseThrow(this::notFound);
        List<EnquiryItemEntity> itemRows = items.findByEnquiryIdOrderByCreatedAtAscIdAsc(id);
        Map<UUID, List<EnquiryItemComponentEntity>> componentRows = components
                .findByEnquiryItemIdInOrderByEnquiryItemIdAscDisplayOrderSnapshotAscIdAsc(
                        itemRows.stream().map(EnquiryItemEntity::getId).toList())
                .stream().collect(Collectors.groupingBy(EnquiryItemComponentEntity::getEnquiryItemId));
        return adminView(enquiry, itemRows, componentRows);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminEnquiryView updateStatus(UUID id, String status) {
        EnquiryStatus next = parseStatus(status);
        EnquiryEntity enquiry = enquiries.findForUpdate(id).orElseThrow(this::notFound);
        EnquiryStatus current = EnquiryStatus.valueOf(enquiry.getStatus());
        if (current != next && !allowedTransition(current, next))
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                    "The enquiry cannot transition from " + current + " to " + next);
        enquiry.updateStatus(next.name());
        return getAdmin(id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminEnquiryView updateAdminNotes(UUID id, String notes) {
        EnquiryEntity enquiry = enquiries.findForUpdate(id).orElseThrow(this::notFound);
        enquiry.updateAdminNotes(trimToNull(notes));
        return getAdmin(id);
    }

    private ResolvedItem resolve(EnquiryRequest.Item item, Map<UUID, ProductEntity> productsById,
            Map<UUID, GiftPackageEntity> packagesById, List<PackageItemEntity> packageContent) {
        return switch (item.type()) {
            case "PRODUCT" -> {
                ProductEntity product = productsById.get(item.productId());
                JsonNode variant = resolveVariant(product, item.variantId());
                JsonNode personalization = resolvePersonalization(product, item.personalization());
                yield new ResolvedItem("PRODUCT", product.getId(), null, product.getName(),
                        product.getDescription(), null, item.quantity(),
                        trimToNull(item.customizationDetails()), List.of(), variant, personalization);
            }
            case "PACKAGE" -> {
                GiftPackageEntity giftPackage = packagesById.get(item.packageId());
                List<PackageItemEntity> activeContent = packageContent.stream().sorted(
                        Comparator.comparingInt(PackageItemEntity::getDisplayOrder).thenComparing(PackageItemEntity::getId))
                        .toList();
                yield new ResolvedItem("PACKAGE", null, giftPackage.getId(), giftPackage.getName(),
                        giftPackage.getDescription(), null, item.quantity(),
                        trimToNull(item.customizationDetails()), activeContent,
                        JsonNodeFactory.instance.objectNode(), JsonNodeFactory.instance.objectNode());
            }
            default -> new ResolvedItem("CUSTOM", null, null, item.name().trim(),
                    trimToNull(item.description()), null, item.quantity(),
                    trimToNull(item.customizationDetails()), List.of(),
                    JsonNodeFactory.instance.objectNode(), JsonNodeFactory.instance.objectNode());
        };
    }

    private EnquiryResponse publicResponse(EnquiryEntity enquiry, List<EnquiryItemEntity> itemRows,
            Map<UUID, List<EnquiryItemComponentEntity>> componentRows) {
        List<EnquiryResponse.ItemView> itemViews = itemRows.stream().map(i ->
                new EnquiryResponse.ItemView(i.getItemType(), i.getItemNameSnapshot(), i.getQuantity(),
                        componentRows.getOrDefault(i.getId(), List.of()).stream()
                                .map(c -> new EnquiryResponse.ComponentView(c.getComponentType(), c.getProductId(),
                                        c.getComponentNameSnapshot(), c.getComponentDescriptionSnapshot(),
                                        c.getComponentQuantitySnapshot(), c.getCustomizationDetailsSnapshot())).toList()))
                .toList();
        return new EnquiryResponse(enquiry.getReferenceCode(), enquiry.getStatus(), ACKNOWLEDGEMENT, itemViews);
    }

    private EnquiryResponse existingPublicResponse(EnquiryEntity enquiry) {
        List<EnquiryItemEntity> itemRows = items.findByEnquiryIdOrderByCreatedAtAscIdAsc(enquiry.getId());
        Map<UUID, List<EnquiryItemComponentEntity>> componentRows = components
                .findByEnquiryItemIdInOrderByEnquiryItemIdAscDisplayOrderSnapshotAscIdAsc(
                        itemRows.stream().map(EnquiryItemEntity::getId).toList())
                .stream().collect(Collectors.groupingBy(EnquiryItemComponentEntity::getEnquiryItemId));
        return publicResponse(enquiry, itemRows, componentRows);
    }

    private AdminEnquiryView adminView(EnquiryEntity e, List<EnquiryItemEntity> itemRows,
            Map<UUID, List<EnquiryItemComponentEntity>> componentRows) {
        List<AdminEnquiryView.ItemView> itemViews = itemRows.stream().map(i ->
                new AdminEnquiryView.ItemView(i.getId(), i.getItemType(), i.getProductId(), i.getPackageId(),
                        i.getItemNameSnapshot(), i.getDescriptionSnapshot(), i.getQuantity(),
                        i.getUnitPriceSnapshot(), i.getLineTotalSnapshot(), i.getCustomizationDetails(),
                        i.getVariantSnapshot(), i.getPersonalizationSnapshot(),
                        componentRows.getOrDefault(i.getId(), List.of()).stream()
                                .map(c -> new AdminEnquiryView.ComponentView(c.getComponentType(), c.getProductId(),
                                        c.getComponentNameSnapshot(), c.getComponentDescriptionSnapshot(),
                                        c.getComponentQuantitySnapshot(), c.getCustomizationDetailsSnapshot(),
                                        c.getDisplayOrderSnapshot())).toList()))
                .toList();
        return new AdminEnquiryView(e.getId(), e.getReferenceCode(), e.getCustomerName(),
                e.getCustomerPhone(), e.getCustomerEmail(), e.getOccasion(), e.getRecipientName(),
                e.getRecipientPhone(), new AdminEnquiryView.DeliveryView(e.isDeliveryAddressLater(),
                        e.getDeliveryAddressLine1(), e.getDeliveryAddressLine2(), e.getDeliveryCity(),
                        e.getDeliveryState(), e.getDeliveryPostalCode(), e.getDeliveryCountryCode()),
                e.getRequestedDeliveryDate(), e.getBudget(), e.getMessage(), e.getStatus(),
                e.getAdminNotes(), "INR", e.getKnownSubtotal(), e.getEstimatedTotal(),
                e.isPricingRequiresQuote(), e.getCreatedAt(), e.getUpdatedAt(), itemViews,
                e.getCustomerFacingNotes(), e.getAcceptedAmount());
    }

    private AdminEnquiryView.ListItem listView(EnquiryEntity e) {
        return new AdminEnquiryView.ListItem(e.getId(), e.getReferenceCode(), e.getCustomerName(),
                e.getCustomerPhone(), e.getStatus(), e.getCreatedAt(), e.getKnownSubtotal(),
                e.isPricingRequiresQuote());
    }

    private String componentName(PackageItemEntity component, Map<UUID, ProductEntity> productsById) {
        return "PRODUCT".equals(component.getComponentType())
                ? productsById.get(component.getProductId()).getName() : component.getCustomName();
    }

    private void validateRequest(EnquiryRequest request) {
        for (EnquiryRequest.Item item : request.items()) {
            boolean valid = switch (item.type()) {
                case "PRODUCT" -> item.productId() != null && item.packageId() == null
                        && (item.name() == null || item.name().isBlank());
                case "PACKAGE" -> item.productId() == null && item.packageId() != null
                        && (item.name() == null || item.name().isBlank())
                        && item.variantId() == null && (item.personalization() == null || item.personalization().isEmpty());
                case "CUSTOM" -> item.productId() == null && item.packageId() == null
                        && item.name() != null && !item.name().isBlank() && item.variantId() == null
                        && (item.personalization() == null || item.personalization().isEmpty());
                default -> false;
            };
            if (!valid) throw badRequest("Each item must have exactly the fields required by its type");
        }
        if (request.budget() != null && !"INR".equals(request.budget().currencyCode()))
            throw badRequest("Budget currencyCode must be INR");
        EnquiryRequest.Delivery delivery = request.delivery();
        EnquiryRequest.Address address = delivery.address();
        if (!delivery.addressProvidedLater()) {
            if (address == null || blank(address.line1()) || blank(address.city()) || blank(address.state())
                    || blank(address.postalCode()) || blank(address.countryCode()))
                throw badRequest("Delivery address requires line1, city, state, postalCode and countryCode unless provided later");
        }
        if (address != null && address.countryCode() != null
                && !address.countryCode().matches("[A-Z]{2}"))
            throw badRequest("Delivery countryCode must be a two-letter uppercase ISO code");
    }

    private boolean eligible(ProductEntity product) {
        if (product == null || !product.isActive() || !product.isAvailable()) return false;
        JsonNode variants = product.getVariants();
        if (variants != null && variants.isArray() && !variants.isEmpty()) {
            for (JsonNode variant : variants) {
                if (!variant.path("active").asBoolean() || !variant.path("available").asBoolean()) continue;
                String fulfilment = variant.path("fulfilmentType").isNull()
                        ? product.getFulfilmentType() : variant.path("fulfilmentType").asText();
                Integer stock = variant.path("stockQuantity").isNumber()
                        ? variant.path("stockQuantity").intValue() : product.getStockQuantity();
                if (usableFulfilment(fulfilment, stock)) return true;
            }
            return false;
        }
        return usableFulfilment(product.getFulfilmentType(), product.getStockQuantity());
    }

    private boolean usableFulfilment(String fulfilment, Integer stock) {
        return fulfilment != null && !fulfilment.isBlank()
                && (!"READY_STOCK".equalsIgnoreCase(fulfilment) || stock != null && stock > 0);
    }

    private boolean eligiblePackageComponent(ProductEntity product) {
        JsonNode variants = product == null ? null : product.getVariants();
        return eligible(product) && (variants == null || !variants.isArray() || variants.isEmpty());
    }

    private BigDecimal checkedAmount(BigDecimal amount) {
        if (amount.compareTo(MAX_DATABASE_AMOUNT) > 0)
            throw badRequest("Calculated pricing exceeds supported monetary precision");
        return amount;
    }

    private EnquiryStatus parseStatus(String status) {
        try { return EnquiryStatus.valueOf(status); }
        catch (RuntimeException exception) { throw badRequest("Status must be NEW, CONTACTED, QUOTATION_PREPARED, AWAITING_CUSTOMER_CONFIRMATION, CONFIRMED, IN_PROGRESS, COMPLETED or CANCELLED"); }
    }

    private boolean allowedTransition(EnquiryStatus from, EnquiryStatus to) {
        return switch (from) {
            case NEW -> to == EnquiryStatus.CONTACTED || to == EnquiryStatus.QUOTATION_PREPARED
                    || to == EnquiryStatus.CANCELLED;
            case CONTACTED -> to == EnquiryStatus.QUOTATION_PREPARED || to == EnquiryStatus.CANCELLED;
            case QUOTATION_PREPARED -> to == EnquiryStatus.AWAITING_CUSTOMER_CONFIRMATION
                    || to == EnquiryStatus.CANCELLED;
            case AWAITING_CUSTOMER_CONFIRMATION -> to == EnquiryStatus.QUOTATION_PREPARED
                    || to == EnquiryStatus.CANCELLED;
            case CONFIRMED -> to == EnquiryStatus.IN_PROGRESS || to == EnquiryStatus.CANCELLED;
            case IN_PROGRESS -> to == EnquiryStatus.COMPLETED || to == EnquiryStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    private ApiException catalogueUnavailable() {
        return new ApiException(HttpStatus.CONFLICT, "CATALOGUE_UNAVAILABLE",
                "A selected product or package is no longer available");
    }
    private ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ENQUIRY", message);
    }
    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ENQUIRY_NOT_FOUND", "The requested enquiry was not found");
    }
    private String trimToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private boolean blank(String value) { return value == null || value.isBlank(); }

    private record ResolvedItem(String type, UUID productId, UUID packageId, String name,
            String description, BigDecimal price, int quantity, String customization,
            List<PackageItemEntity> components, JsonNode variantSnapshot, JsonNode personalizationSnapshot) {}

    private JsonNode resolveVariant(ProductEntity product, String variantId) {
        JsonNode variants = product.getVariants();
        if (variants == null || !variants.isArray() || variants.isEmpty()) {
            if (variantId != null) throw badRequest("Selected variant is not configured for this product");
            return JsonNodeFactory.instance.objectNode();
        }
        if (variantId == null) {
            boolean variantsConfigured = false;
            for (JsonNode variant : variants) {
                if (variant.path("active").asBoolean() && variant.path("available").asBoolean())
                    variantsConfigured = true;
            }
            if (variantsConfigured)
                throw badRequest("Select an available product variant");
            return JsonNodeFactory.instance.objectNode();
        }
        for (JsonNode variant : variants) {
            String fulfilment = variant.path("fulfilmentType").isNull()
                    ? product.getFulfilmentType() : variant.path("fulfilmentType").asText();
            Integer stock = variant.path("stockQuantity").isNumber()
                    ? variant.path("stockQuantity").intValue() : product.getStockQuantity();
            if (variantId.equals(variant.path("id").asText())
                    && variant.path("active").asBoolean() && variant.path("available").asBoolean()
                    && (!"READY_STOCK".equalsIgnoreCase(fulfilment)
                            || stock != null && stock > 0)) {
                return variant.deepCopy();
            }
        }
        throw catalogueUnavailable();
    }

    private JsonNode resolvePersonalization(ProductEntity product, Map<String, String> values) {
        JsonNode fields = product.getPersonalizationOptions();
        Map<String, String> selected = values == null ? Map.of() : values;
        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();
        if (fields == null || !fields.isArray()) {
            if (!selected.isEmpty()) throw badRequest("Personalization is not configured for this product");
            return snapshot;
        }
        java.util.Set<String> accepted = new java.util.HashSet<>();
        for (JsonNode field : fields) {
            String key = field.path("key").asText();
            accepted.add(key);
            String value = selected.get(key);
            if (field.path("required").asBoolean() && (value == null || value.isBlank()))
                throw badRequest("Personalization field '" + key + "' is required");
            if (value != null) {
                if (List.of("IMAGE", "IMAGE_UPLOAD", "PHOTO").contains(
                        field.path("type").asText().toUpperCase(java.util.Locale.ROOT)))
                    validateCloudinaryImageUrl(value);
                if (field.path("options").isArray() && field.path("options").size() > 0) {
                    boolean optionExists = false;
                    for (JsonNode option : field.path("options")) {
                        if (option.asText().equals(value)) optionExists = true;
                    }
                    if (!optionExists) throw badRequest("Invalid option for personalization field '" + key + "'");
                }
                ObjectNode valueSnapshot = snapshot.putObject(key);
                valueSnapshot.put("label", field.path("label").asText());
                valueSnapshot.put("type", field.path("type").asText());
                valueSnapshot.put("value", value);
            }
        }
        if (!accepted.containsAll(selected.keySet()))
            throw badRequest("Personalization includes a field that is not configured for this product");
        return snapshot;
    }

    private void validateCloudinaryImageUrl(String value) {
        try {
            java.net.URI uri = java.net.URI.create(value);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !"res.cloudinary.com".equalsIgnoreCase(uri.getHost())
                    || uri.getPath() == null || !uri.getPath().contains("/image/upload/"))
                throw badRequest("Personalization images must use a secure Cloudinary upload URL");
        } catch (IllegalArgumentException exception) {
            throw badRequest("Personalization images must use a secure Cloudinary upload URL");
        }
    }

    private JsonNode notificationPayload(EnquiryEntity enquiry, List<ResolvedItem> resolved,
            Map<UUID, ProductEntity> productsById) {
        ObjectNode payload = JsonNodeFactory.instance.objectNode();
        payload.put("referenceCode", enquiry.getReferenceCode());
        payload.put("customerName", enquiry.getCustomerName());
        payload.put("customerPhone", enquiry.getCustomerPhone());
        payload.put("customerEmail", enquiry.getCustomerEmail());
        payload.put("occasion", textOrEmpty(enquiry.getOccasion()));
        payload.put("recipientName", textOrEmpty(enquiry.getRecipientName()));
        payload.put("recipientPhone", textOrEmpty(enquiry.getRecipientPhone()));
        payload.put("requestedDeliveryDate", enquiry.getRequestedDeliveryDate() == null
                ? "" : enquiry.getRequestedDeliveryDate().toString());
        payload.put("addressProvidedLater", enquiry.isDeliveryAddressLater());
        ObjectNode address = payload.putObject("deliveryAddress");
        address.put("line1", textOrEmpty(enquiry.getDeliveryAddressLine1()));
        address.put("line2", textOrEmpty(enquiry.getDeliveryAddressLine2()));
        address.put("city", textOrEmpty(enquiry.getDeliveryCity()));
        address.put("state", textOrEmpty(enquiry.getDeliveryState()));
        address.put("postalCode", textOrEmpty(enquiry.getDeliveryPostalCode()));
        address.put("countryCode", textOrEmpty(enquiry.getDeliveryCountryCode()));
        payload.put("message", textOrEmpty(enquiry.getMessage()));
        payload.put("budget", enquiry.getBudget() == null ? "" : enquiry.getBudget().toPlainString());
        var itemArray = payload.putArray("items");
        resolved.forEach(item -> {
            ObjectNode row = itemArray.addObject();
            row.put("type", item.type);
            row.put("name", item.name);
            row.put("description", textOrEmpty(item.description));
            row.put("quantity", item.quantity);
            row.put("customizationDetails", textOrEmpty(item.customization));
            if (!item.variantSnapshot.isEmpty()) row.set("variant", item.variantSnapshot);
            if (!item.personalizationSnapshot.isEmpty())
                row.set("personalization", item.personalizationSnapshot);
            if ("PACKAGE".equals(item.type)) {
                var contents = row.putArray("components");
                item.components.stream().sorted(Comparator.comparingInt(PackageItemEntity::getDisplayOrder))
                        .forEach(component -> {
                            ObjectNode content = contents.addObject();
                            content.put("name", componentName(component, productsById));
                            content.put("type", component.getComponentType());
                            content.put("quantity", component.getQuantity());
                            content.put("description", textOrEmpty(component.getDescription()));
                            content.put("customizationDetails", textOrEmpty(component.getCustomizationDetails()));
                        });
            }
        });
        return payload;
    }

    private String textOrEmpty(String value) { return value == null ? "" : value; }
}
