package in.crafttory.crafttory_backend.product.service;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.product.dto.ProductView;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository products;
    public ProductService(ProductRepository products) { this.products = products; }

    @Transactional(readOnly = true)
    public PageResponse<ProductView> list(UUID categoryId, int page, int size, String sort) {
        Page<ProductEntity> result = products.findPublic(categoryId,
                PageRequest.of(page, size, requestedSort(sort)));
        return new PageResponse<>(result.map(this::view).getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ProductView detail(String slug) {
        return products.findPublicBySlug(slug).map(this::view)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND",
                        "The requested product is not available"));
    }

    private ProductView view(ProductEntity p) {
        return new ProductView(p.getId(), p.getCategoryId(), p.getName(), p.getSlug(),
                p.getShortDescription(), p.getDescription(), p.getImageUrl(), p.getImageAlt(),
                p.isAvailable(), p.getFulfilmentType(), p.getStockQuantity(), p.getLeadTimeDays(),
                p.isFeatured(), p.getVariants(), p.getPersonalizationOptions());
    }

    private Sort requestedSort(String value) {
        if (value == null || value.isBlank() || "name".equalsIgnoreCase(value))
            return Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"));
        throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SORT", "Sort must be name");
    }
}
