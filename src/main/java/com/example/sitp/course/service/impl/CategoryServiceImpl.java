package com.example.sitp.course.service.impl;

import com.example.sitp.course.service.CategoryService;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.course.dto.AssignCategoryRequest;
import com.example.sitp.course.dto.CategoryRequest;
import com.example.sitp.course.dto.CategoryResponse;
import com.example.sitp.course.dto.CourseResponse;
import com.example.sitp.course.exception.CategoryInUseException;
import com.example.sitp.course.exception.CategoryNameTakenException;
import com.example.sitp.course.exception.CategoryNotFoundException;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Category;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CategoryRepository;
import com.example.sitp.course.repository.CourseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;
    private final ActivityLogger activityLogger;

    public CategoryServiceImpl(CategoryRepository categoryRepository,
                           CourseRepository courseRepository,
                           ActivityLogger activityLogger) {
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
        this.activityLogger = activityLogger;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(category -> CategoryResponse.fromEntity(category, publishedCount(category.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse bySlug(String slug) {
        Category category = categoryRepository.findBySlugIgnoreCase(slug.trim())
                .orElseThrow(CategoryNotFoundException::new);

        return CategoryResponse.fromEntity(category, publishedCount(category.getId()));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.getName();
        if (categoryRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new CategoryNameTakenException();
        }

        Category category = Category.builder()
                .name(name)
                .nameFr(request.getNameFr())
                .slug(uniqueSlug(slugify(name)))
                .build();

        Category saved = categoryRepository.save(category);
        activityLogger.record(ActivityAction.CATEGORY_CREATED, ActivityTargetType.CATEGORY,
                saved.getId(), saved.getName(), null);
        return CategoryResponse.fromEntity(saved, 0);
    }

    @Transactional
    public CategoryResponse rename(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(CategoryNotFoundException::new);

        String name = request.getName();
        categoryRepository.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new CategoryNameTakenException();
                });

        String previousName = category.getName();
        category.setName(name);
        category.setNameFr(request.getNameFr());

        Category saved = categoryRepository.save(category);
        activityLogger.record(ActivityAction.CATEGORY_RENAMED, ActivityTargetType.CATEGORY,
                saved.getId(), saved.getName(),
                previousName.equals(saved.getName()) ? null : previousName + " → " + saved.getName());
        return CategoryResponse.fromEntity(saved, publishedCount(id));
    }

    @Transactional
    public void delete(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(CategoryNotFoundException::new);

        if (courseRepository.countByCategoryId(id) > 0) {
            throw new CategoryInUseException();
        }

        String name = category.getName();
        categoryRepository.delete(category);
        activityLogger.record(ActivityAction.CATEGORY_DELETED, ActivityTargetType.CATEGORY,
                id, name, null);
    }

    @Transactional
    public CourseResponse assignCourse(Long courseId, AssignCategoryRequest request) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(CourseNotFoundException::new);

        Long categoryId = request.getCategoryId();
        course.setCategory(categoryId == null ? null : categoryRepository.findById(categoryId)
                .orElseThrow(CategoryNotFoundException::new));

        Course saved = courseRepository.save(course);
        activityLogger.record(ActivityAction.COURSE_CATEGORISED, ActivityTargetType.COURSE,
                saved.getId(), saved.getTitle(),
                saved.getCategory() == null ? "Uncategorised" : saved.getCategory().getName());
        return CourseResponse.fromEntity(saved, true);
    }

    private long publishedCount(Long categoryId) {
        return courseRepository.countByCategoryIdAndStatus(categoryId, CourseStatus.APPROVED);
    }

    private String uniqueSlug(String base) {
        String candidate = base.isEmpty() ? "category" : base;
        int suffix = 2;
        while (categoryRepository.existsBySlugIgnoreCase(candidate)) {
            candidate = base + "-" + suffix;
            suffix++;
        }
        return candidate;
    }

    private String slugify(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
    }
}
