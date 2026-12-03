package com.example.sitp.certificate.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class IssueCertificateRequest {

    private String email;

    private Long courseId;

    private String courseTitle;

    private Boolean override;

    private String overrideReason;
}
