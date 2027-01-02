package in.crafttory.crafttory_backend.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CatalogueImportRequest(@NotEmpty @Size(min = 83, max = 83)
        List<@Valid Row> rows) {
    public record Row(@NotBlank @Size(max = 160) String categoryName,
            @NotBlank @Size(max = 200) String productName) {}
}
