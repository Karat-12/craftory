package in.crafttory.crafttory_backend.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.product.dto.CatalogueImportRequest;
import in.crafttory.crafttory_backend.product.dto.CatalogueImportSummary;
import in.crafttory.crafttory_backend.product.entity.ProductEntity;
import in.crafttory.crafttory_backend.product.repository.ProductRepository;
import in.crafttory.crafttory_backend.product.service.CatalogueImportService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

class CatalogueImportServiceTests {
    @Test
    void invalidRowCountIsRejectedBeforeAnyCatalogueWrites() {
        CategoryRepository categories = mock(CategoryRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        CatalogueImportService service = new CatalogueImportService(categories, products);

        CatalogueImportSummary summary = service.importRows(new CatalogueImportRequest(List.of(
                new CatalogueImportRequest.Row("Category One", "Sample Product"))));

        assertThat(summary.createdProducts()).isZero();
        assertThat(summary.errors()).anyMatch(message -> message.contains("exactly 83"));
        verifyNoInteractions(categories, products);
    }

    @Test
    void importCreatesUnavailableUnpricedRowsAndIsRerunnable() {
        CategoryRepository categories = mock(CategoryRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        Map<String, CategoryEntity> categoryRows = new HashMap<>();
        Map<String, ProductEntity> productRows = new HashMap<>();
        when(categories.findBySlugIgnoreCase(anyString()))
                .thenAnswer(call -> Optional.ofNullable(categoryRows.get(call.getArgument(0))));
        when(categories.save(any())).thenAnswer(call -> {
            CategoryEntity row = call.getArgument(0);
            categoryRows.put(row.getSlug(), row);
            return row;
        });
        when(products.findBySlugIgnoreCase(anyString()))
                .thenAnswer(call -> Optional.ofNullable(productRows.get(call.getArgument(0))));
        when(products.save(any())).thenAnswer(call -> {
            ProductEntity row = call.getArgument(0);
            productRows.put(row.getSlug(), row);
            return row;
        });
        CatalogueImportService service = new CatalogueImportService(categories, products);
        List<CatalogueImportRequest.Row> rows = new ArrayList<>();
        for (int i = 0; i < 83; i++)
            rows.add(new CatalogueImportRequest.Row("Category " + (i % 10), "Product " + i));

        CatalogueImportSummary summary = service.importRows(new CatalogueImportRequest(rows));

        assertThat(summary.createdCategories()).isEqualTo(10);
        assertThat(summary.createdProducts()).isEqualTo(83);
        assertThat(summary.skippedCategories()).isZero();
        assertThat(summary.errors()).isEmpty();
        CatalogueImportSummary rerun = service.importRows(new CatalogueImportRequest(rows));
        assertThat(rerun.createdCategories()).isZero();
        assertThat(rerun.createdProducts()).isZero();
        assertThat(rerun.skippedCategories()).isEqualTo(10);
        assertThat(rerun.skippedProducts()).isEqualTo(83);
        org.mockito.ArgumentCaptor<ProductEntity> product =
                org.mockito.ArgumentCaptor.forClass(ProductEntity.class);
        org.mockito.Mockito.verify(products, org.mockito.Mockito.times(83)).save(product.capture());
        assertThat(product.getAllValues()).allSatisfy(row -> {
            assertThat(row.isAvailable()).isFalse();
            assertThat(row.getPrice()).isNull();
            assertThat(row.getImageUrl()).isNull();
            assertThat(row.getFulfilmentType()).isNull();
        });
    }
}
