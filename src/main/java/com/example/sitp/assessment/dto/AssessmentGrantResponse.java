package com.example.sitp.assessment.dto;

import com.example.sitp.assessment.model.AssessmentGrant;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AssessmentGrantResponse {

    private final Long id;

    private final Long learnerId;

    private final String learnerName;

    private final Long courseId;

    private final String courseTitle;

    private final String kind;

    private final Long quizId;

    private final Long examId;

    private final String reason;

    private final LocalDateTime grantedAt;

    private final String grantedByName;

    private final LocalDateTime consumedAt;

    public static AssessmentGrantResponse fromEntity(AssessmentGrant grant) {
        return AssessmentGrantResponse.builder()
                .id(grant.getId())
                .learnerId(grant.getLearner().getId())
                .learnerName(displayName(grant.getLearner()))
                .courseId(grant.getCourse().getId())
                .courseTitle(grant.getCourse().getTitle())
                .kind(grant.getKind().name())
                .quizId(grant.getQuiz() == null ? null : grant.getQuiz().getId())
                .examId(grant.getExam() == null ? null : grant.getExam().getId())
                .reason(grant.getReason())
                .grantedAt(grant.getGrantedAt())
                .grantedByName(grant.getGrantedBy() == null ? null : displayName(grant.getGrantedBy()))
                .consumedAt(grant.getConsumedAt())
                .build();
    }

    private static String displayName(com.example.sitp.user.model.User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getUsername() : name;
    }
}
