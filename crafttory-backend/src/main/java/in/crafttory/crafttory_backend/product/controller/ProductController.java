package in.crafttory.crafttory_backend.product.controller;

import in.crafttory.crafttory_backend.common.response.PageResponse;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.product.dto.ProductView;
import in.crafttory.crafttory_backend.product.service.ProductService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service = service; }

    @GetMapping
    public PageResponse<ProductView> list(@RequestParam(required = false) UUID categoryId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort) {
        if (page < 0 || size < 1 || size > 100)
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION",
                    "Page must be non-negative and size between 1 and 100");
        return service.list(categoryId, page, size, sort);
    }

    @GetMapping("/{slug}")
    public ProductView detail(@PathVariable String slug) { return service.detail(slug); }
}
