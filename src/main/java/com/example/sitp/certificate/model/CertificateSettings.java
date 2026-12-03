package com.example.sitp.certificate.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "certificate_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CertificateSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id;

    @Column(name = "institution_line", nullable = false, length = 200)
    private String institutionLine;

    @Column(name = "certificate_title", nullable = false, length = 200)
    private String certificateTitle;

    @Column(name = "signatory_name", nullable = false, length = 160)
    private String signatoryName;

    @Column(name = "signatory_title", nullable = false, length = 160)
    private String signatoryTitle;

    @Column(name = "footer_note", length = 500)
    private String footerNote;

    @Column(name = "signature_url", length = 500)
    private String signatureUrl;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "logo_mode", length = 20)
    private CertificateLogoMode logoMode;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_name", length = 160)
    private String updatedByName;

    public CertificateLogoMode effectiveLogoMode() {
        return logoMode == null ? CertificateLogoMode.BOTH : logoMode;
    }
}
