package in.crafttory.crafttory_backend.order;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.order.dto.EnquiryRequest;
import in.crafttory.crafttory_backend.order.repository.EnquiryItemComponentRepository;
import in.crafttory.crafttory_backend.order.repository.EnquiryItemRepository;
import in.crafttory.crafttory_backend.order.repository.EnquiryRepository;
import in.crafttory.crafttory_backend.order.service.EnquiryService;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.PackageItemRepository;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnquiryValidationTests {
    private EnquiryService service() {
        return new EnquiryService(mock(EnquiryRepository.class), mock(EnquiryItemRepository.class),
                mock(EnquiryItemComponentRepository.class), mock(GiftPackageRepository.class),
                mock(PackageItemRepository.class), mock(ProductRepository.class),
                mock(CategoryRepository.class), mock(EntityManager.class));
    }

    @Test
    void customerEmailIsRequiredByTheRequestValidationContract() {
        EnquiryRequest request = new EnquiryRequest(new EnquiryRequest.Customer("Customer", "9999999999", null),
                null, null, new EnquiryRequest.Delivery(null, true, null), null, null,
                List.of(new EnquiryRequest.Item("CUSTOM", null, null, "Custom request", null, 1, null)));
        var violations = jakarta.validation.Validation.buildDefaultValidatorFactory()
                .getValidator().validate(request);
        assertThat(violations).anySatisfy(violation ->
                org.assertj.core.api.Assertions.assertThat(violation.getPropertyPath().toString())
                        .isEqualTo("customer.email"));
    }

    @Test
    void rejectsCatalogueItemWithMissingOrConflictingReferenceBeforeDatabaseAccess() {
        EnquiryRequest request = new EnquiryRequest(new EnquiryRequest.Customer("Customer", "9999999999", null),
                null, null, new EnquiryRequest.Delivery(null, true, null), null, null,
                List.of(new EnquiryRequest.Item("PACKAGE", null, null, null, null, 1, null)));

        assertThatThrownBy(() -> service().submit(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("exactly the fields required");
    }

    @Test
    void rejectsNonInrBudget() {
        EnquiryRequest request = new EnquiryRequest(new EnquiryRequest.Customer("Customer", "9999999999", null),
                null, null, new EnquiryRequest.Delivery(null, true, null),
                new EnquiryRequest.Budget(new java.math.BigDecimal("100.00"), "USD"), null,
                List.of(new EnquiryRequest.Item("CUSTOM", null, null, "Custom request", null, 1, null)));

        assertThatThrownBy(() -> service().submit(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Budget currencyCode must be INR");
    }
}
