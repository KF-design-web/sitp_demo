package com.example.sitp.certificate.controller;

import com.example.sitp.certificate.dto.CertificateResponse;
import com.example.sitp.certificate.service.CertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/certificates")
@Tag(name = "My certificates", description = "The signed-in learner's own certificates.")
public class LearnerCertificateController {

    private final CertificateService certificateService;

    public LearnerCertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping("/mine")
    @Operation(summary = "Every certificate issued to the signed-in learner")
    public List<CertificateResponse> mine() {
        return certificateService.myCertificates();
    }
}
