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
        validateRequest(request);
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
        List<UUID> categoryIds = java.util.stream.Stream.concat(
                productsById.values().stream().map(ProductEntity::getCategoryId),
                packagesById.values().stream().map(GiftPackageEntity::getCategoryId))
                .distinct().sorted().toList();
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
            CategoryEntity packageCategory = giftPackage == null ? null
                    : categoriesById.get(giftPackage.getCategoryId());
            if (giftPackage == null || !giftPackage.isActive() || !giftPackage.isAvailable()
                    || packageCategory == null || !packageCategory.isActive())
                throw catalogueUnavailable();
            List<PackageItemEntity> content = componentsByPackage.getOrDefault(id, List.of());
            if (content.stream().filter(c -> "PRODUCT".equals(c.getComponentType()))
                    .map(PackageItemEntity::getProductId).map(productsById::get).anyMatch(p -> !eligible(p)))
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
        entityManager.persist(persistedEnquiry);
        entityManager.flush();
        entityManager.refresh(persistedEnquiry);

        List<EnquiryItemEntity> savedItems = new ArrayList<>();
        Map<UUID, List<EnquiryItemComponentEntity>> savedComponents = new HashMap<>();
        for (ResolvedItem line : resolved) {
            EnquiryItemEntity item = new EnquiryItemEntity(UUID.randomUUID(), persistedEnquiry.getId(),
                    line.type, line.productId, line.packageId, line.name, line.description,
                    line.quantity, line.price, line.customization);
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
                yield new ResolvedItem("PRODUCT", product.getId(), null, product.getName(),
                        product.getDescription(), product.getPrice(), item.quantity(),
                        trimToNull(item.customizationDetails()), List.of());
            }
            case "PACKAGE" -> {
                GiftPackageEntity giftPackage = packagesById.get(item.packageId());
                List<PackageItemEntity> activeContent = packageContent.stream().sorted(
                        Comparator.comparingInt(PackageItemEntity::getDisplayOrder).thenComparing(PackageItemEntity::getId))
                        .toList();
                yield new ResolvedItem("PACKAGE", null, giftPackage.getId(), giftPackage.getName(),
                        giftPackage.getDescription(), giftPackage.getPrice(), item.quantity(),
                        trimToNull(item.customizationDetails()), activeContent);
            }
            default -> new ResolvedItem("CUSTOM", null, null, item.name().trim(),
                    trimToNull(item.description()), null, item.quantity(),
                    trimToNull(item.customizationDetails()), List.of());
        };
    }

    private EnquiryResponse publicResponse(EnquiryEntity enquiry, List<EnquiryItemEntity> itemRows,
            Map<UUID, List<EnquiryItemComponentEntity>> componentRows) {
        List<EnquiryResponse.ItemView> itemViews = itemRows.stream().map(i ->
                new EnquiryResponse.ItemView(i.getItemType(), i.getItemNameSnapshot(), i.getQuantity(),
                        i.getUnitPriceSnapshot(), i.getLineTotalSnapshot(),
                        componentRows.getOrDefault(i.getId(), List.of()).stream()
                                .map(c -> new EnquiryResponse.ComponentView(c.getComponentType(), c.getProductId(),
                                        c.getComponentNameSnapshot(), c.getComponentDescriptionSnapshot(),
                                        c.getComponentQuantitySnapshot(), c.getCustomizationDetailsSnapshot())).toList()))
                .toList();
        return new EnquiryResponse(enquiry.getReferenceCode(), enquiry.getStatus(), ACKNOWLEDGEMENT, "INR",
                new EnquiryResponse.Pricing(enquiry.getKnownSubtotal(), true,
                        enquiry.getEstimatedTotal(), enquiry.isPricingRequiresQuote()), itemViews);
    }

    private AdminEnquiryView adminView(EnquiryEntity e, List<EnquiryItemEntity> itemRows,
            Map<UUID, List<EnquiryItemComponentEntity>> componentRows) {
        List<AdminEnquiryView.ItemView> itemViews = itemRows.stream().map(i ->
                new AdminEnquiryView.ItemView(i.getId(), i.getItemType(), i.getProductId(), i.getPackageId(),
                        i.getItemNameSnapshot(), i.getDescriptionSnapshot(), i.getQuantity(),
                        i.getUnitPriceSnapshot(), i.getLineTotalSnapshot(), i.getCustomizationDetails(),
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
                e.isPricingRequiresQuote(), e.getCreatedAt(), e.getUpdatedAt(), itemViews);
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
                        && (item.name() == null || item.name().isBlank());
                case "CUSTOM" -> item.productId() == null && item.packageId() == null
                        && item.name() != null && !item.name().isBlank();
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
        return product != null && product.isActive() && product.isAvailable();
    }

    private BigDecimal checkedAmount(BigDecimal amount) {
        if (amount.compareTo(MAX_DATABASE_AMOUNT) > 0)
            throw badRequest("Calculated pricing exceeds supported monetary precision");
        return amount;
    }

    private EnquiryStatus parseStatus(String status) {
        try { return EnquiryStatus.valueOf(status); }
        catch (RuntimeException exception) { throw badRequest("Status must be one of NEW, CONTACTED, CONFIRMED, IN_PROGRESS, COMPLETED or CANCELLED"); }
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
            List<PackageItemEntity> components) {}
}
