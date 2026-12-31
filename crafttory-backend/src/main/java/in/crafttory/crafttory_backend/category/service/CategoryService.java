package in.crafttory.crafttory_backend.category.service;

import in.crafttory.crafttory_backend.category.dto.CategoryView;
import in.crafttory.crafttory_backend.category.repository.CategoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {
    private final CategoryRepository categories;
    public CategoryService(CategoryRepository categories) { this.categories = categories; }

    @Transactional(readOnly = true)
    public List<CategoryView> listPublic() {
        return categories.findByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
                .map(c -> new CategoryView(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getDisplayOrder()))
                .toList();
    }
}
