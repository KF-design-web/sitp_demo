package com.example.sitp.progress.service;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.course.model.Course;
import com.example.sitp.progress.model.Enrollment;
import com.example.sitp.user.model.User;
import java.time.LocalDateTime;

public interface EnrollmentService {

    Enrollment enroll(User user, Course course, RedeemableCode code, LocalDateTime accessUntil);
    void enrollFromCode(RedeemableCode code);
    Enrollment ensureForCourse(Long userId, Course course);
    int backfillFromRedeemedCodes();
}
