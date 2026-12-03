package com.example.sitp.certificate.dto;

import com.example.sitp.certificate.model.Certificate;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CertificateResponse {

    private final Long id;

    private final String serial;

    private final String holderName;

    private final String holderEmail;

    private final String courseTitle;

    private final LocalDateTime issuedAt;

    private final String issuedByName;

    private final boolean issuedByOverride;

    private final String overrideReason;

    public static CertificateResponse fromEntity(Certificate certificate) {
        return CertificateResponse.builder()
                .id(certificate.getId())
                .serial(certificate.getSerial())
                .holderName(displayName(certificate.getHolder().getFirstName(),
                        certificate.getHolder().getLastName(), certificate.getHolder().getUsername()))
                .holderEmail(certificate.getHolder().getEmail())
                .courseTitle(certificate.printedCourseTitle())
                .issuedAt(certificate.getIssuedAt())
                .issuedByName(certificate.getIssuedByName())
                .issuedByOverride(certificate.isIssuedByOverride())
                .overrideReason(certificate.getOverrideReason())
                .build();
    }

    public static String displayName(String firstName, String lastName, String username) {
        String joined = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        return joined.isEmpty() ? username : joined;
    }
}
