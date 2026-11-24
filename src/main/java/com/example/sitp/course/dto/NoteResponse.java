package com.example.sitp.course.dto;

import com.example.sitp.course.model.ChapterNote;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
@Schema(description = "A private learner note, tied to one episode and an optional video position.")
public class NoteResponse {

    private final Long id;
    private final Long chapterId;
    private final String body;
    private final Integer timestampSeconds;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public static NoteResponse fromEntity(ChapterNote note) {
        return NoteResponse.builder()
                .id(note.getId())
                .chapterId(note.getChapter().getId())
                .body(note.getBody())
                .timestampSeconds(note.getTimestampSeconds())
                .createdAt(note.getCreatedAt())
                .updatedAt(note.getUpdatedAt())
                .build();
    }
}
