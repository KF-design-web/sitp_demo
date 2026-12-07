package com.example.sitp.course.service;

import com.example.sitp.course.dto.NoteRequest;
import com.example.sitp.course.dto.NoteResponse;
import java.util.List;

public interface ChapterNoteService {

    List<NoteResponse> list(Long userId, Long chapterId);
    NoteResponse create(Long userId, Long chapterId, NoteRequest request);
    NoteResponse update(Long userId, Long noteId, NoteRequest request);
    void delete(Long userId, Long noteId);
}
