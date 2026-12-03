package com.example.sitp.progress.repository;

import com.example.sitp.progress.model.ChapterProgress;
import com.example.sitp.progress.model.ProgressStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ChapterProgressRepository extends JpaRepository<ChapterProgress, Long> {

    Optional<ChapterProgress> findByUserIdAndChapterId(Long userId, Long chapterId);

    List<ChapterProgress> findByUserId(Long userId);

    List<ChapterProgress> findByUserIdAndChapterCourseId(Long userId, Long courseId);

    long countByUserIdAndChapterCourseIdAndStatus(Long userId, Long courseId, ProgressStatus status);

    long countByChapterCourseIdAndStatus(Long courseId, ProgressStatus status);

    @Query("select max(p.lastWatchedAt) from ChapterProgress p where p.chapter.course.id = :courseId")
    LocalDateTime findLastWatchedForCourse(@Param("courseId") Long courseId);

    void deleteByUserIdAndChapterId(Long userId, Long chapterId);

    void deleteByChapterId(Long chapterId);

    void deleteByChapterCourseId(Long courseId);
}
