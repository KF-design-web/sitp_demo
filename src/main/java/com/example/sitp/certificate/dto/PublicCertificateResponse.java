package com.example.sitp.certificate.dto;

import com.example.sitp.certificate.model.Certificate;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class PublicCertificateResponse {

    private final String serial;

    private final String holderName;

    private final String courseTitle;

    private final LocalDateTime issuedAt;

    private final String institutionLine;

    private final String certificateTitle;

    private final String signatoryName;

    private final String signatoryTitle;

    private final String footerNote;

    private final String signatureUrl;

    private final String logoUrl;

    private final String logoMode;

    private final boolean valid;

    public static PublicCertificateResponse fromEntity(Certificate certificate) {
        return PublicCertificateResponse.builder()
                .serial(certificate.getSerial())
                .holderName(CertificateResponse.displayName(certificate.getHolder().getFirstName(),
                        certificate.getHolder().getLastName(), certificate.getHolder().getUsername()))
                .courseTitle(certificate.printedCourseTitle())
                .issuedAt(certificate.getIssuedAt())
                .institutionLine(certificate.getInstitutionLine())
                .certificateTitle(certificate.getCertificateTitle())
                .signatoryName(certificate.getSignatoryName())
                .signatoryTitle(certificate.getSignatoryTitle())
                .footerNote(certificate.getFooterNote())
                .signatureUrl(certificate.getSignatureUrl())
                .logoUrl(certificate.getLogoUrl())
                .logoMode(certificate.effectiveLogoMode().name())
                .valid(true)
                .build();
    }
}
