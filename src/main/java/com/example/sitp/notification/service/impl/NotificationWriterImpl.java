package com.example.sitp.notification.service.impl;

import com.example.sitp.notification.service.NotificationWriter;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.exam.repository.ExamAttemptRepository;
import com.example.sitp.notification.model.Notification;
import com.example.sitp.notification.model.NotificationType;
import com.example.sitp.notification.repository.NotificationRepository;
import com.example.sitp.quiz.repository.QuizAttemptRepository;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class NotificationWriterImpl implements NotificationWriter {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final ExamAttemptRepository examAttemptRepository;

    public NotificationWriterImpl(NotificationRepository notificationRepository,
                              UserRepository userRepository,
                              CourseRepository courseRepository,
                              ChapterRepository chapterRepository,
                              QuizAttemptRepository quizAttemptRepository,
                              ExamAttemptRepository examAttemptRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.examAttemptRepository = examAttemptRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void write(NotificationType type,
                      Long recipientId,
                      Long learnerId,
                      Long courseId,
                      Long chapterId,
                      Long quizAttemptId,
                      Long examAttemptId,
                      Integer scorePercent) {
        var recipient = userRepository.findById(recipientId).orElse(null);
        var learner = userRepository.findById(learnerId).orElse(null);
        var course = courseRepository.findById(courseId).orElse(null);
        if (recipient == null || learner == null || course == null) {
            return;
        }
        notificationRepository.save(Notification.builder()
                .recipient(recipient)
                .type(type)
                .learner(learner)
                .course(course)
                .chapter(chapterId == null ? null : chapterRepository.findById(chapterId).orElse(null))
                .quizAttempt(quizAttemptId == null
                        ? null
                        : quizAttemptRepository.findById(quizAttemptId).orElse(null))
                .examAttempt(examAttemptId == null
                        ? null
                        : examAttemptRepository.findById(examAttemptId).orElse(null))
                .scorePercent(scorePercent)
                .createdAt(LocalDateTime.now())
                .build());
    }
}
