package com.example.sitp.course;

import com.example.sitp.course.model.Category;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.repository.CategoryRepository;
import com.example.sitp.course.repository.CourseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class CategorySeeder {

    private static final Logger log = LoggerFactory.getLogger(CategorySeeder.class);

    private static final Map<String, String[]> SEED = new LinkedHashMap<>();

    static {
        SEED.put("development", new String[]{"Development", "Développement"});
        SEED.put("business", new String[]{"Business", "Affaires"});
        SEED.put("design", new String[]{"Design", "Design"});
        SEED.put("marketing", new String[]{"Marketing", "Marketing"});
        SEED.put("it", new String[]{"IT & Software", "Informatique"});
    }

    private static final Map<String, String> COURSE_FILES = Map.of(
            "Git Foundations", "development",
            "Graphic Design Fundamentals", "design",
            "Port Logistics & Freight Operations", "business",
            "HR Essentials for the Port Workforce", "business",
            "Freight Documentation & Customs English", "business",
            "Workplace Communication (EN/FR)", "business");

    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;

    public CategorySeeder(CategoryRepository categoryRepository, CourseRepository courseRepository) {
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        try {
            SEED.forEach(this::seedCategory);
            fileLegacyCourses();
        } catch (RuntimeException ex) {
            log.warn("Could not seed the public categories; the landing page will show an empty list.", ex);
        }
    }

    private void seedCategory(String slug, String[] names) {
        Category category = categoryRepository.findBySlugIgnoreCase(slug)
                .or(() -> categoryRepository.findByNameIgnoreCase(names[0]))
                .orElseGet(() -> categoryRepository.save(Category.builder()
                        .name(names[0])
                        .nameFr(names[1])
                        .slug(slug)
                        .build()));

        if (category.getNameFr() == null) {
            category.setNameFr(names[1]);
            categoryRepository.save(category);
        }
    }

    private void fileLegacyCourses() {
        COURSE_FILES.forEach((title, slug) -> {
            Category category = categoryRepository.findBySlugIgnoreCase(slug).orElse(null);
            if (category == null) {
                return;
            }
            for (Course course : courseRepository.findAll()) {
                if (course.getCategory() == null && title.equalsIgnoreCase(course.getTitle())) {
                    course.setCategory(category);
                    courseRepository.save(course);
                }
            }
        });
    }
}
