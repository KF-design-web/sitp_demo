package com.example.sitp.course.controller;

import com.example.sitp.course.dto.NoteRequest;
import com.example.sitp.course.dto.NoteResponse;
import com.example.sitp.course.service.ChapterNoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ChapterNoteController {

    private final ChapterNoteService noteService;

    public ChapterNoteController(ChapterNoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/chapters/{chapterId}/notes")
    @Operation(summary = "List the signed-in learner's private notes on one episode.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "The learner's notes, in video order."))
    public List<NoteResponse> list(@PathVariable Long chapterId) {
        return noteService.list(requireUserId(), chapterId);
    }

    @PostMapping("/chapters/{chapterId}/notes")
    @Operation(summary = "Save a private note on one episode.")
    @ApiResponses(@ApiResponse(responseCode = "201", description = "The saved note."))
    public ResponseEntity<NoteResponse> create(@PathVariable Long chapterId,
                                               @Valid @ModelAttribute NoteRequest request) {
        NoteResponse response = noteService.create(requireUserId(), chapterId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/notes/{id}")
    @Operation(summary = "Edit one of the signed-in learner's private notes.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "The updated note."))
    public NoteResponse update(@PathVariable Long id,
                               @Valid @ModelAttribute NoteRequest request) {
        return noteService.update(requireUserId(), id, request);
    }

    @DeleteMapping("/notes/{id}")
    @Operation(summary = "Delete one of the signed-in learner's private notes.")
    @ApiResponses(@ApiResponse(responseCode = "204", description = "The note is gone."))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        noteService.delete(requireUserId(), id);
        return ResponseEntity.noContent().build();
    }

    private Long requireUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Long userId)) {
            throw new com.example.sitp.common.NoAccessGrantedException();
        }
        return userId;
    }
}
