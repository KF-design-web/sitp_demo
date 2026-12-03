package com.example.sitp.certificate.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CertificateSettingsRequest {

    private String institutionLine;

    private String certificateTitle;

    private String signatoryName;

    private String signatoryTitle;

    private String footerNote;

    private String signatureUrl;

    private String logoUrl;

    private String logoMode;
}
