package in.crafttory.crafttory_backend.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import in.crafttory.crafttory_backend.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class ProductServiceTests {
    @Test
    void priceSortingIsRejectedToAvoidExposingPrivateCataloguePricing() {
        ProductRepository products = mock(ProductRepository.class);
        ProductService service = new ProductService(products);

        assertThatThrownBy(() -> service.list(null, 0, 12, "price-asc"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Sort must be name");
        verifyNoInteractions(products);
    }

    @Test
    void rejectsUnsupportedSortBeforeQueryingProducts() {
        ProductRepository products = mock(ProductRepository.class);
        ProductService service = new ProductService(products);

        assertThatThrownBy(() -> service.list(null, 0, 12, "random"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Sort must be name");
        verifyNoInteractions(products);
    }

    @Test
    void publicProductContractContainsNoPriceFields() {
        assertThat(java.util.Arrays.stream(in.crafttory.crafttory_backend.product.dto.ProductView.class
                .getRecordComponents()).map(java.lang.reflect.RecordComponent::getName))
                .doesNotContain("price", "pricingMode", "currencyCode", "total");
    }
}
