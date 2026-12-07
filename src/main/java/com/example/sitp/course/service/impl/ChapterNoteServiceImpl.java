package com.example.sitp.course.service.impl;

import com.example.sitp.course.service.ChapterNoteService;
import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.dto.NoteRequest;
import com.example.sitp.course.dto.NoteResponse;
import com.example.sitp.course.exception.ChapterNotFoundException;
import com.example.sitp.course.exception.NoteNotFoundException;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.ChapterNote;
import com.example.sitp.course.repository.ChapterNoteRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChapterNoteServiceImpl implements ChapterNoteService {

    private final ChapterNoteRepository noteRepository;
    private final ChapterRepository chapterRepository;
    private final UserRepository userRepository;
    private final CourseAccessGuard guard;

    public ChapterNoteServiceImpl(ChapterNoteRepository noteRepository,
                              ChapterRepository chapterRepository,
                              UserRepository userRepository,
                              CourseAccessGuard guard) {
        this.noteRepository = noteRepository;
        this.chapterRepository = chapterRepository;
        this.userRepository = userRepository;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> list(Long userId, Long chapterId) {
        Chapter chapter = chapter(chapterId);
        requireAccess(userId, chapter);
        return noteRepository.findByUserIdAndChapterIdOrderByTimestampSecondsAscIdAsc(userId, chapterId)
                .stream()
                .map(NoteResponse::fromEntity)
                .toList();
    }

    @Transactional
    public NoteResponse create(Long userId, Long chapterId, NoteRequest request) {
        Chapter chapter = chapter(chapterId);
        requireAccess(userId, chapter);

        LocalDateTime now = LocalDateTime.now();
        ChapterNote note = ChapterNote.builder()
                .chapter(chapter)
                .user(userRepository.getReferenceById(userId))
                .body(request.getBody().trim())
                .timestampSeconds(normalize(request.getTimestampSeconds()))
                .createdAt(now)
                .updatedAt(now)
                .build();

        return NoteResponse.fromEntity(noteRepository.save(note));
    }

    @Transactional
    public NoteResponse update(Long userId, Long noteId, NoteRequest request) {
        ChapterNote note = ownNote(userId, noteId);
        note.setBody(request.getBody().trim());
        note.setTimestampSeconds(normalize(request.getTimestampSeconds()));
        note.setUpdatedAt(LocalDateTime.now());
        return NoteResponse.fromEntity(noteRepository.save(note));
    }

    @Transactional
    public void delete(Long userId, Long noteId) {
        noteRepository.delete(ownNote(userId, noteId));
    }

    private Chapter chapter(Long chapterId) {
        return chapterRepository.findById(chapterId).orElseThrow(ChapterNotFoundException::new);
    }

    private void requireAccess(Long userId, Chapter chapter) {
        if (!guard.canAccess(userId, chapter.getCourse().getId())) {
            throw new NoAccessGrantedException();
        }
    }

    private ChapterNote ownNote(Long userId, Long noteId) {
        return noteRepository.findById(noteId)
                .filter(note -> note.getUser().getId().equals(userId))
                .orElseThrow(NoteNotFoundException::new);
    }

    private Integer normalize(Integer timestampSeconds) {
        return timestampSeconds == null ? null : Math.max(timestampSeconds, 0);
    }
}
