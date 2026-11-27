package com.example.sitp.course.controller;

import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.dto.AssignCategoryRequest;
import com.example.sitp.course.dto.CategoryRequest;
import com.example.sitp.course.dto.CategoryResponse;
import com.example.sitp.course.dto.CourseResponse;
import com.example.sitp.course.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/categories")
@Tag(name = "Category management", description = "The Boss owns the field list: create, rename, delete, and move courses into it.")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(summary = "Create a category (Boss only)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "The category card, slug derived from the name."),
            @ApiResponse(responseCode = "400", description = "The name is missing or too long."),
            @ApiResponse(responseCode = "401", description = "Anonymous knock - not signed in."),
            @ApiResponse(responseCode = "403", description = "The knocker is not the Boss."),
            @ApiResponse(responseCode = "409", description = "A category with this name already exists.")
    })
    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @ModelAttribute CategoryRequest request) {
        requireBoss();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryService.create(request));
    }

    @Operation(summary = "Rename a category (Boss only; the URL piece stays stable)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The renamed category card."),
            @ApiResponse(responseCode = "401", description = "Anonymous knock - not signed in."),
            @ApiResponse(responseCode = "403", description = "The knocker is not the Boss."),
            @ApiResponse(responseCode = "404", description = "No category carries this number."),
            @ApiResponse(responseCode = "409", description = "Another category already carries this name.")
    })
    @PutMapping("/{id}")
    public CategoryResponse rename(@PathVariable Long id,
                                   @Valid @ModelAttribute CategoryRequest request) {
        requireBoss();

        return categoryService.rename(id, request);
    }

    @Operation(summary = "Delete an empty category (Boss only)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "The category is gone."),
            @ApiResponse(responseCode = "401", description = "Anonymous knock - not signed in."),
            @ApiResponse(responseCode = "403", description = "The knocker is not the Boss."),
            @ApiResponse(responseCode = "404", description = "No category carries this number."),
            @ApiResponse(responseCode = "409", description = "Courses still sit in this category.")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requireBoss();
        categoryService.delete(id);

        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Move a course into a category, or take it out (Boss only)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The course card with its new category."),
            @ApiResponse(responseCode = "401", description = "Anonymous knock - not signed in."),
            @ApiResponse(responseCode = "403", description = "The knocker is not the Boss."),
            @ApiResponse(responseCode = "404", description = "No course or category carries this number.")
    })
    @PostMapping("/courses/{courseId}")
    public CourseResponse assign(@PathVariable Long courseId,
                                 @Valid @ModelAttribute AssignCategoryRequest request) {
        requireBoss();

        return categoryService.assignCourse(courseId, request);
    }

    private void requireBoss() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean isBoss = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_BOSS"));
        if (!isBoss) {
            throw new NoAccessGrantedException();
        }
    }
}
