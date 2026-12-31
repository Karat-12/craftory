package in.crafttory.crafttory_backend.category.controller;

import in.crafttory.crafttory_backend.category.dto.CategoryView;
import in.crafttory.crafttory_backend.category.service.CategoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {
    private final CategoryService service;
    public CategoryController(CategoryService service) { this.service = service; }
    @GetMapping
    public List<CategoryView> list() { return service.listPublic(); }
}
