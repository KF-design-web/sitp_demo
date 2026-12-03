package com.example.sitp.certificate.dto;

import com.example.sitp.certificate.model.CertificateSettings;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CertificateSettingsResponse {

    private final String institutionLine;

    private final String certificateTitle;

    private final String signatoryName;

    private final String signatoryTitle;

    private final String footerNote;

    private final String signatureUrl;

    private final String logoUrl;

    private final String logoMode;

    private final boolean ready;

    private final LocalDateTime updatedAt;

    private final String updatedByName;

    public static CertificateSettingsResponse fromEntity(CertificateSettings settings) {
        return CertificateSettingsResponse.builder()
                .institutionLine(settings.getInstitutionLine())
                .certificateTitle(settings.getCertificateTitle())
                .signatoryName(settings.getSignatoryName())
                .signatoryTitle(settings.getSignatoryTitle())
                .footerNote(settings.getFooterNote())
                .signatureUrl(settings.getSignatureUrl())
                .logoUrl(settings.getLogoUrl())
                .logoMode(settings.effectiveLogoMode().name())
                .ready(isReady(settings))
                .updatedAt(settings.getUpdatedAt())
                .updatedByName(settings.getUpdatedByName())
                .build();
    }

    public static boolean isReady(CertificateSettings settings) {
        return notBlank(settings.getInstitutionLine())
                && notBlank(settings.getCertificateTitle())
                && notBlank(settings.getSignatoryName())
                && notBlank(settings.getSignatoryTitle());
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
