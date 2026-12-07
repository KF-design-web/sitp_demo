package com.example.sitp.course.service;

import com.example.sitp.course.dto.AssignCategoryRequest;
import com.example.sitp.course.dto.CategoryRequest;
import com.example.sitp.course.dto.CategoryResponse;
import com.example.sitp.course.dto.CourseResponse;
import java.util.List;

public interface CategoryService {

    List<CategoryResponse> list();
    CategoryResponse bySlug(String slug);
    CategoryResponse create(CategoryRequest request);
    CategoryResponse rename(Long id, CategoryRequest request);
    void delete(Long id);
    CourseResponse assignCourse(Long courseId, AssignCategoryRequest request);
}
