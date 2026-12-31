package in.crafttory.crafttory_backend.order;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.PackageItemRepository;
import in.crafttory.crafttory_backend.order.dto.EnquiryRequest;
import in.crafttory.crafttory_backend.order.repository.EnquiryItemComponentRepository;
import in.crafttory.crafttory_backend.order.repository.EnquiryItemRepository;
import in.crafttory.crafttory_backend.order.repository.EnquiryRepository;
import in.crafttory.crafttory_backend.order.service.EnquiryService;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EnquiryAvailabilityTests {
    @Test
    void rejectsProductFromInactiveCategoryBeforePersistingEnquiry() {
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        ProductRepository products = mock(ProductRepository.class);
        CategoryRepository categories = mock(CategoryRepository.class);
        EntityManager entityManager = mock(EntityManager.class);
        ProductEntity product = new ProductEntity(productId, categoryId, "Keepsake", "keepsake",
                null, null, "FIXED", new java.math.BigDecimal("10.00"), null, null, true, true);
        CategoryEntity category = new CategoryEntity(categoryId, "Keepsakes", "keepsakes",
                null, false, 0);
        when(products.lockForShareOrdered(List.of(productId))).thenReturn(List.of(productId));
        when(products.findAllById(List.of(productId))).thenReturn(List.of(product));
        when(categories.lockForShareOrdered(List.of(categoryId))).thenReturn(List.of(categoryId));
        when(categories.findAllById(List.of(categoryId))).thenReturn(List.of(category));

        EnquiryService service = new EnquiryService(mock(EnquiryRepository.class),
                mock(EnquiryItemRepository.class), mock(EnquiryItemComponentRepository.class),
                mock(GiftPackageRepository.class), mock(PackageItemRepository.class), products,
                categories, entityManager);
        EnquiryRequest request = new EnquiryRequest(
                new EnquiryRequest.Customer("Customer", "9999999999", null),
                null, null, new EnquiryRequest.Delivery(null, true, null), null, null,
                List.of(new EnquiryRequest.Item("PRODUCT", productId, null, null, null, 1, null)));

        assertThatThrownBy(() -> service.submit(request))
                .hasMessageContaining("no longer available");
        verify(entityManager, never()).persist(org.mockito.ArgumentMatchers.any());
    }
}
