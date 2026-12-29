package com.olp.courseservice.service;

import com.olp.common.web.exception.AppException;
import com.olp.courseservice.cache.CourseCache;
import com.olp.courseservice.domain.Category;
import com.olp.courseservice.dto.CategoryRequest;
import com.olp.courseservice.dto.CategoryResponse;
import com.olp.courseservice.repository.CategoryRepository;
import com.olp.courseservice.repository.CourseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final CourseRepository courses;
    private final CourseCache cache;
    private final Clock clock;

    public CategoryService(CategoryRepository categories, CourseRepository courses, CourseCache cache, Clock clock) {
        this.categories = categories;
        this.courses = courses;
        this.cache = cache;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return cache.getCategories().orElseGet(() -> {
            List<CategoryResponse> result = categories.findAllByOrderByNameAsc().stream()
                    .map(CategoryResponse::from).toList();
            cache.putCategories(result);
            return result;
        });
    }

    @Transactional(readOnly = true)
    public CategoryResponse get(Long id) {
        return CategoryResponse.from(find(id));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest req) {
        String name = req.name().trim();
        if (categories.existsByNameIgnoreCase(name)) {
            throw AppException.conflict("Danh mục đã tồn tại");
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(req.description());
        category.setCreatedAt(clock.instant());
        CategoryResponse saved = CategoryResponse.from(categories.save(category));
        cache.evictCategories();
        return saved;
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest req) {
        Category category = find(id);
        String name = req.name().trim();
        if (categories.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw AppException.conflict("Danh mục đã tồn tại");
        }
        category.setName(name);
        category.setDescription(req.description());
        CategoryResponse saved = CategoryResponse.from(categories.save(category));
        cache.evictCategories();
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Category category = find(id);
        if (courses.existsByCategoryId(id)) {
            throw AppException.conflict("Không thể xóa danh mục đang có khóa học");
        }
        categories.delete(category);
        cache.evictCategories();
    }

    private Category find(Long id) {
        return categories.findById(id).orElseThrow(() -> AppException.notFound("Danh mục", id));
    }
}
