package com.example.sitp.coding.dto;

import com.example.sitp.coding.model.CodingDraft;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CodingDraftResponse {

    private final Long exerciseId;

    private final String code;

    private final boolean completed;

    private final LocalDateTime completedAt;

    private final LocalDateTime lastSavedAt;

    public static CodingDraftResponse from(CodingDraft draft) {
        return CodingDraftResponse.builder()
                .exerciseId(draft.getExercise().getId())
                .code(draft.getCode())
                .completed(draft.getCompletedAt() != null)
                .completedAt(draft.getCompletedAt())
                .lastSavedAt(draft.getLastSavedAt())
                .build();
    }
}
