package in.crafttory.crafttory_backend.giftpackage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.giftpackage.dto.PackageRequest;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.PackageItemRepository;
import in.crafttory.crafttory_backend.giftpackage.service.AdminGiftPackageService;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdminGiftPackageServiceTests {
    @Test
    void createsAnUnavailablePackageWithoutComponents() {
        UUID categoryId = UUID.randomUUID();
        CategoryEntity category = category(categoryId);
        CategoryRepository categories = mock(CategoryRepository.class);
        GiftPackageRepository packages = mock(GiftPackageRepository.class);
        PackageItemRepository packageItems = mock(PackageItemRepository.class);
        when(categories.findById(categoryId)).thenReturn(Optional.of(category));
        when(categories.lockForShareOrdered(List.of(categoryId))).thenReturn(List.of(categoryId));
        when(categories.findAllById(List.of(categoryId))).thenReturn(List.of(category));
        when(packages.existsBySlugIgnoreCase("thoughtful-wrap")).thenReturn(false);

        var result = service(categories, packages, packageItems, mock(ProductRepository.class))
                .create(request(categoryId, false));

        assertThat(result.available()).isFalse();
        assertThat(result.components()).isEmpty();
        verify(packageItems).saveAll(List.of());
    }

    @Test
    void rejectsMarkingAnEmptyPackageAvailable() {
        UUID categoryId = UUID.randomUUID();
        CategoryRepository categories = mock(CategoryRepository.class);
        GiftPackageRepository packages = mock(GiftPackageRepository.class);
        PackageItemRepository packageItems = mock(PackageItemRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        CategoryEntity category = category(categoryId);
        when(categories.findById(categoryId)).thenReturn(Optional.of(category));
        when(packages.existsBySlugIgnoreCase("thoughtful-wrap")).thenReturn(false);

        assertThatThrownBy(() -> service(categories, packages, packageItems, products)
                .create(request(categoryId, true)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Add package contents");

        verify(packages, never()).saveAndFlush(any());
        verifyNoInteractions(packageItems, products);
    }

    private CategoryEntity category(UUID id) {
        CategoryEntity category = mock(CategoryEntity.class);
        when(category.getId()).thenReturn(id);
        when(category.getSlug()).thenReturn("basic");
        when(category.isActive()).thenReturn(true);
        return category;
    }

    private AdminGiftPackageService service(CategoryRepository categories,
            GiftPackageRepository packages, PackageItemRepository packageItems,
            ProductRepository products) {
        return new AdminGiftPackageService(packages, packageItems, products, categories);
    }

    private PackageRequest request(UUID categoryId, boolean available) {
        return new PackageRequest(categoryId, "The Thoughtful Wrap", "thoughtful-wrap",
                "A gift, beautifully wrapped.", "A gift, beautifully wrapped.",
                "QUOTE_ONLY", null, null, null, available, true, false, List.of());
    }
}
