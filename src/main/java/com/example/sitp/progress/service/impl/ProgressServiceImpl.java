package com.example.sitp.progress.service.impl;

import com.example.sitp.progress.service.ProgressService;
import com.example.sitp.progress.service.EnrollmentService;
import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.exception.ChapterNotFoundException;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.progress.dto.ChapterProgressResponse;
import com.example.sitp.progress.dto.CourseProgressResponse;
import com.example.sitp.progress.dto.ProgressUpdateRequest;
import com.example.sitp.progress.model.ChapterProgress;
import com.example.sitp.progress.model.ProgressStatus;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProgressServiceImpl implements ProgressService {

    private final ChapterProgressRepository progressRepository;
    private final ChapterRepository chapterRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final CourseAccessGuard guard;
    private final EnrollmentService enrollmentService;

    public ProgressServiceImpl(ChapterProgressRepository progressRepository,
                           ChapterRepository chapterRepository,
                           CourseRepository courseRepository,
                           UserRepository userRepository,
                           CourseAccessGuard guard,
                           EnrollmentService enrollmentService) {
        this.progressRepository = progressRepository;
        this.chapterRepository = chapterRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.guard = guard;
        this.enrollmentService = enrollmentService;
    }

    @Transactional
    public ChapterProgressResponse save(Long userId, Long chapterId, ProgressUpdateRequest request) {
        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(ChapterNotFoundException::new);

        if (!guard.canAccess(userId, chapter.getCourse().getId())) {
            throw new NoAccessGrantedException();
        }

        enrollmentService.ensureForCourse(userId, chapter.getCourse());

        ProgressStatus requested = parseStatus(request.getStatus());
        int position = request.getPositionSeconds() == null
                ? 0
                : Math.max(0, request.getPositionSeconds());

        ChapterProgress progress = progressRepository.findByUserIdAndChapterId(userId, chapterId)
                .orElseGet(() -> ChapterProgress.builder()
                        .user(userRepository.getReferenceById(userId))
                        .chapter(chapter)
                        .status(ProgressStatus.NOT_STARTED)
                        .positionSeconds(0)
                        .build());

        if (progress.getStatus() == ProgressStatus.COMPLETED) {
            progress.setPositionSeconds(Math.max(progress.getPositionSeconds(), position));
        } else if (requested == ProgressStatus.COMPLETED) {
            progress.setStatus(ProgressStatus.COMPLETED);
            progress.setPositionSeconds(Math.max(progress.getPositionSeconds(), position));
        } else if (position > 0 || requested == ProgressStatus.IN_PROGRESS) {
            progress.setStatus(ProgressStatus.IN_PROGRESS);
            progress.setPositionSeconds(position);
        } else {
            progress.setPositionSeconds(0);
        }

        progress.setLastWatchedAt(LocalDateTime.now());
        return ChapterProgressResponse.fromEntity(progressRepository.save(progress));
    }

    @Transactional(readOnly = true)
    public CourseProgressResponse courseProgress(Long userId, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(CourseNotFoundException::new);

        if (course.effectiveStatus() != CourseStatus.APPROVED) {
            throw new CourseNotFoundException();
        }
        if (!guard.canAccess(userId, courseId)) {
            throw new NoAccessGrantedException();
        }

        List<Chapter> chapters = chapterRepository.findByCourseIdOrderByPositionAsc(courseId);
        Map<Long, ChapterProgress> byChapter = new HashMap<>();
        for (ChapterProgress progress : progressRepository.findByUserIdAndChapterCourseId(userId, courseId)) {
            byChapter.put(progress.getChapter().getId(), progress);
        }

        List<ChapterProgressResponse> rows = new ArrayList<>();
        int completed = 0;
        for (Chapter chapter : chapters) {
            ChapterProgress progress = byChapter.get(chapter.getId());
            if (progress != null && progress.getStatus() == ProgressStatus.COMPLETED) {
                completed++;
            }
            rows.add(ChapterProgressResponse.builder()
                    .chapterId(chapter.getId())
                    .status(progress == null ? ProgressStatus.NOT_STARTED.name() : progress.getStatus().name())
                    .positionSeconds(progress == null ? 0 : progress.getPositionSeconds())
                    .lastWatchedAt(progress == null ? null : progress.getLastWatchedAt())
                    .build());
        }

        int total = chapters.size();
        int percent = total == 0 ? 0 : (int) Math.round(100.0 * completed / total);

        return CourseProgressResponse.builder()
                .courseId(courseId)
                .percent(percent)
                .completedChapters(completed)
                .totalChapters(total)
                .resumeChapterId(resumeChapterId(chapters, byChapter))
                .chapters(rows)
                .build();
    }

    private Long resumeChapterId(List<Chapter> chapters, Map<Long, ChapterProgress> byChapter) {
        if (chapters.isEmpty()) {
            return null;
        }
        Long unfinishedWithoutVideo = null;
        for (Chapter chapter : chapters) {
            ChapterProgress progress = byChapter.get(chapter.getId());
            if (progress != null && progress.getStatus() == ProgressStatus.COMPLETED) {
                continue;
            }
            if (hasVideo(chapter)) {
                return chapter.getId();
            }
            if (unfinishedWithoutVideo == null) {
                unfinishedWithoutVideo = chapter.getId();
            }
        }
        if (unfinishedWithoutVideo != null) {
            return unfinishedWithoutVideo;
        }
        for (Chapter chapter : chapters) {
            if (hasVideo(chapter)) {
                return chapter.getId();
            }
        }
        return chapters.get(0).getId();
    }

    private static boolean hasVideo(Chapter chapter) {
        return chapter.getVideoUrl() != null && !chapter.getVideoUrl().isBlank();
    }

    private ProgressStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return ProgressStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Progress status must be NOT_STARTED, IN_PROGRESS or COMPLETED.");
        }
    }
}
