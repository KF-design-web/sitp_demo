package com.example.sitp.course.controller;

import com.example.sitp.course.dto.CategoryResponse;
import com.example.sitp.course.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "The public field list the landing page and the catalog browse by.")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(summary = "Every category with its number of published courses")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "The public list - an empty list answers [], never 404.")
    })
    @GetMapping
    public List<CategoryResponse> list() {
        return categoryService.list();
    }

    @Operation(summary = "One category by its URL piece")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The category card with its published-course count."),
            @ApiResponse(responseCode = "404", description = "No category carries this URL piece.")
    })
    @GetMapping("/{slug}")
    public CategoryResponse bySlug(@PathVariable String slug) {
        return categoryService.bySlug(slug);
    }
}
