package com.example.sitp.notification.service.impl;

import com.example.sitp.notification.service.NotificationPublisher;
import com.example.sitp.notification.service.NotificationWriter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.notification.model.NotificationType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class NotificationPublisherImpl implements NotificationPublisher {

    private static final Logger log = LoggerFactory.getLogger(NotificationPublisherImpl.class);

    private final NotificationWriter writer;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    public NotificationPublisherImpl(NotificationWriter writer,
                                 UserRepository userRepository,
                                 CourseRepository courseRepository) {
        this.writer = writer;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
    }

    public void publish(NotificationType type,
                        Long learnerId,
                        Long courseId,
                        Long chapterId,
                        Long quizAttemptId,
                        Long examAttemptId,
                        Integer scorePercent) {
        Runnable task = () -> dispatch(type, learnerId, courseId, chapterId,
                quizAttemptId, examAttemptId, scorePercent);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private void dispatch(NotificationType type,
                          Long learnerId,
                          Long courseId,
                          Long chapterId,
                          Long quizAttemptId,
                          Long examAttemptId,
                          Integer scorePercent) {
        try {
            Course course = courseRepository.findById(courseId).orElse(null);
            if (course == null) {
                return;
            }
            Set<Long> recipients = new LinkedHashSet<>();
            for (User boss : userRepository.findByRole(Role.BOSS)) {
                recipients.add(boss.getId());
            }
            User trainer = course.getTrainer();
            if (trainer != null) {
                recipients.add(trainer.getId());
            }
            for (Long recipientId : recipients) {
                writer.write(type, recipientId, learnerId, courseId, chapterId,
                        quizAttemptId, examAttemptId, scorePercent);
            }
        } catch (RuntimeException exception) {
            log.warn("Could not publish {} notification for learner {} / course {}",
                    type, learnerId, courseId, exception);
        }
    }
}
