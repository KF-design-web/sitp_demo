package com.example.sitp.user.service.impl;

import com.example.sitp.user.service.PublicTrainerService;
import com.example.sitp.course.dto.CourseResponse;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.user.dto.PublicTrainerResponse;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PublicTrainerServiceImpl implements PublicTrainerService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    public PublicTrainerServiceImpl(UserRepository userRepository,
                                CourseRepository courseRepository) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
    }

    @Transactional(readOnly = true)
    public PublicTrainerResponse profile(Long id) {
        User trainer = userRepository.findById(id)
                .filter(user -> user.getRole() == Role.TRAINER && user.isEnabled())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Instructor not found."));

        List<CourseResponse> courses = courseRepository.findByTrainerId(id).stream()
                .filter(course -> course.effectiveStatus() == CourseStatus.APPROVED)
                .map(course -> CourseResponse.fromEntity(course, false))
                .toList();

        return PublicTrainerResponse.from(trainer, courses);
    }
}
