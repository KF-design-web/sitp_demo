package com.example.sitp.course.repository;

import com.example.sitp.course.model.ChapterNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChapterNoteRepository extends JpaRepository<ChapterNote, Long> {

    List<ChapterNote> findByUserIdAndChapterIdOrderByTimestampSecondsAscIdAsc(Long userId, Long chapterId);

    void deleteByChapterId(Long chapterId);

    long countByUserId(Long userId);

    @Modifying
    @Query("delete from ChapterNote n where n.chapter.course.id = :courseId")
    void deleteByCourseId(@Param("courseId") Long courseId);
}
