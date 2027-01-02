package in.crafttory.crafttory_backend.giftpackage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.giftpackage.entity.GiftPackageEntity;
import in.crafttory.crafttory_backend.giftpackage.entity.PackageItemEntity;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.PackageItemRepository;
import in.crafttory.crafttory_backend.giftpackage.service.GiftPackageService;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class GiftPackageServiceTests {
    @Test
    void publicListShowsAnUnconfiguredPackageAsUnavailableWithNoInventedContents() {
        UUID packageId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        var pageable = PageRequest.of(0, 12);
        GiftPackageEntity giftPackage = new GiftPackageEntity(packageId, categoryId,
                "The Thoughtful Wrap", "the-thoughtful-wrap", "A gift, beautifully wrapped.",
                "A gift, beautifully wrapped.", "QUOTE_ONLY", null, null, null, false, true, false);
        GiftPackageRepository packages = mock(GiftPackageRepository.class);
        PackageItemRepository packageItems = mock(PackageItemRepository.class);
        when(packages.findPublic(false, pageable))
                .thenReturn(new PageImpl<>(List.of(giftPackage), pageable, 1));
        when(packageItems.findByPackageIdInAndActiveTrueOrderByPackageIdAscDisplayOrderAscIdAsc(
                List.of(packageId))).thenReturn(List.of());
        GiftPackageService service = new GiftPackageService(packages, packageItems,
                mock(ProductRepository.class), mock(CategoryRepository.class));

        var response = service.list(0, 12, false);

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().available()).isFalse();
        assertThat(response.content().getFirst().components()).isEmpty();
    }

    @Test
    void publicListIncludesOrderedConfiguredPackageComponentsAndCanFilterFeatured() {
        UUID packageId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        var pageable = PageRequest.of(0, 12);
        GiftPackageEntity giftPackage = new GiftPackageEntity(packageId, categoryId,
                "Thoughtful wrap", "thoughtful-wrap", null, "A configured package.",
                "QUOTE_ONLY", null, null, null, true, true, true);
        ProductEntity product = new ProductEntity(productId, categoryId,
                "Keepsake", "keepsake", null, null, "QUOTE_ONLY", null,
                null, null, true, true);
        PackageItemEntity productComponent = new PackageItemEntity(UUID.randomUUID(), packageId,
                "PRODUCT", productId, null, "A keepsake selected for this gift.", null, 1, 0);
        PackageItemEntity customComponent = new PackageItemEntity(UUID.randomUUID(), packageId,
                "CUSTOM", null, "Premium wrapping", "Finished by hand.", null, 1, 1);
        GiftPackageRepository packages = mock(GiftPackageRepository.class);
        PackageItemRepository packageItems = mock(PackageItemRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        when(packages.findPublic(true, pageable))
                .thenReturn(new PageImpl<>(List.of(giftPackage), pageable, 1));
        when(packageItems.findByPackageIdInAndActiveTrueOrderByPackageIdAscDisplayOrderAscIdAsc(
                List.of(packageId))).thenReturn(List.of(productComponent, customComponent));
        when(products.findAllById(List.of(productId))).thenReturn(List.of(product));
        GiftPackageService service = new GiftPackageService(packages, packageItems, products,
                mock(CategoryRepository.class));

        var response = service.list(0, 12, true);

        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.content().getFirst().featured()).isTrue();
        assertThat(response.content().getFirst().components())
                .extracting(component -> component.name())
                .containsExactly("Keepsake", "Premium wrapping");
        assertThat(response.content().getFirst().components())
                .extracting(component -> component.displayOrder())
                .containsExactly(0, 1);
    }
}
