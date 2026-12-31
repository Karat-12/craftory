package in.crafttory.crafttory_backend.category.service;

import in.crafttory.crafttory_backend.category.dto.AdminCategoryView;
import in.crafttory.crafttory_backend.category.dto.CategoryRequest;
import in.crafttory.crafttory_backend.category.entity.CategoryEntity;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import in.crafttory.crafttory_backend.common.exception.ApiException;
import in.crafttory.crafttory_backend.common.util.CatalogueRules;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminCategoryService {
    private final CategoryRepository categories;

    public AdminCategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<AdminCategoryView> list() {
        return categories.findAllByOrderByDisplayOrderAscNameAsc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public AdminCategoryView get(UUID id) {
        return categories.findById(id).map(this::view).orElseThrow(this::notFound);
    }

    @Transactional
    public AdminCategoryView create(CategoryRequest request) {
        String slug = CatalogueRules.normalizeSlug(request.slug(), 180);
        ensureSlugAvailable(slug, null);
        CategoryEntity category = new CategoryEntity(UUID.randomUUID(), clean(request.name()), slug,
                cleanNullable(request.description()), request.active(), request.displayOrder());
        return view(categories.save(category));
    }

    @Transactional
    public AdminCategoryView update(UUID id, CategoryRequest request) {
        if (categories.lockForUpdate(id).isEmpty()) throw notFound();
        CategoryEntity category = categories.findById(id).orElseThrow(this::notFound);
        String slug = CatalogueRules.normalizeSlug(request.slug(), 180);
        ensureSlugAvailable(slug, id);
        category.update(clean(request.name()), slug, cleanNullable(request.description()),
                request.active(), request.displayOrder());
        return view(category);
    }

    private void ensureSlugAvailable(String slug, UUID currentId) {
        boolean exists = currentId == null ? categories.existsBySlugIgnoreCase(slug)
                : categories.existsBySlugIgnoreCaseAndIdNot(slug, currentId);
        if (exists) throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_SLUG_EXISTS",
                "A category with this slug already exists");
    }

    private AdminCategoryView view(CategoryEntity category) {
        return new AdminCategoryView(category.getId(), category.getName(), category.getSlug(),
                category.getDescription(), category.isActive(), category.getDisplayOrder());
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "The requested category was not found");
    }

    private String clean(String value) { return value.trim(); }
    private String cleanNullable(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
