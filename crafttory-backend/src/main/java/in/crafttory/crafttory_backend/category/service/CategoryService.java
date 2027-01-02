package in.crafttory.crafttory_backend.category.service;

import in.crafttory.crafttory_backend.category.dto.CategoryView;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.giftpackage.repository.GiftPackageRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {
    private final CategoryRepository categories;
    private final GiftPackageRepository packages;
    public CategoryService(CategoryRepository categories, GiftPackageRepository packages) {
        this.categories = categories;
        this.packages = packages;
    }

    @Transactional(readOnly = true)
    public List<CategoryView> listPublic() {
        Set<java.util.UUID> tierCategoryIds = new HashSet<>(packages.findLegacyTierCategoryIds());
        return categories.findByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
                .filter(category -> !tierCategoryIds.contains(category.getId()))
                .map(c -> new CategoryView(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getDisplayOrder()))
                .toList();
    }
}
