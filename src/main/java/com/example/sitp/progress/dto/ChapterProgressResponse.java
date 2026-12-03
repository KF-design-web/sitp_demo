package com.example.sitp.progress.dto;

import com.example.sitp.progress.model.ChapterProgress;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ChapterProgressResponse {

    private final Long chapterId;

    private final String status;

    private final int positionSeconds;

    private final LocalDateTime lastWatchedAt;

    public static ChapterProgressResponse fromEntity(ChapterProgress progress) {
        return ChapterProgressResponse.builder()
                .chapterId(progress.getChapter().getId())
                .status(progress.getStatus().name())
                .positionSeconds(progress.getPositionSeconds())
                .lastWatchedAt(progress.getLastWatchedAt())
                .build();
    }
}
