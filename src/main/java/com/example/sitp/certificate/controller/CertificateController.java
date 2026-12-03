package com.example.sitp.certificate.controller;

import com.example.sitp.certificate.dto.PublicCertificateResponse;
import com.example.sitp.certificate.service.CertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/certificates")
@Tag(name = "Public certificates", description = "Anonymous verification of one certificate by its serial.")
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping("/{serial}")
    @Operation(summary = "Read one certificate by serial")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The certificate, valid."),
            @ApiResponse(responseCode = "404", description = "No certificate carries that serial.")
    })
    public PublicCertificateResponse bySerial(@PathVariable String serial) {
        return certificateService.bySerial(serial);
    }
}
