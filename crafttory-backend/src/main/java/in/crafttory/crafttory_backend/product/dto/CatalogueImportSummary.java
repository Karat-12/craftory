package in.crafttory.crafttory_backend.product.dto;

import java.util.List;

public record CatalogueImportSummary(int createdCategories, int skippedCategories,
        int createdProducts, int skippedProducts, List<String> errors) {}
