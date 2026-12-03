package com.example.sitp.certificate.controller;

import com.example.sitp.certificate.dto.CertificateResponse;
import com.example.sitp.certificate.dto.CertificateSettingsRequest;
import com.example.sitp.certificate.dto.CertificateSettingsResponse;
import com.example.sitp.certificate.dto.IssueCertificateRequest;
import com.example.sitp.certificate.service.CertificateService;
import com.example.sitp.common.NoAccessGrantedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin certificates", description = "The Boss certificate maker: the saved details, plus issuing a certificate.")
public class AdminCertificateController {

    private final CertificateService certificateService;

    public AdminCertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping("/certificate-settings")
    @Operation(summary = "Read the saved certificate details (Boss only)")
    public CertificateSettingsResponse settings() {
        requireBoss();
        return certificateService.settings();
    }

    @PutMapping("/certificate-settings")
    @Operation(summary = "Save the certificate details the maker prints (Boss only)")
    public CertificateSettingsResponse saveSettings(@ModelAttribute CertificateSettingsRequest request) {
        return certificateService.saveSettings(request, requireBoss());
    }

    @GetMapping("/certificates")
    @Operation(summary = "Every issued certificate, newest first (Boss only)")
    public List<CertificateResponse> list() {
        requireBoss();
        return certificateService.list();
    }

    @PostMapping("/certificates")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Issue one certificate to an enrolled learner (Boss only)")
    public CertificateResponse issue(@ModelAttribute IssueCertificateRequest request) {
        return certificateService.issue(request, requireBoss());
    }

    @PostMapping("/certificates/{id}/email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Email the learner a secure link to the certificate (Boss only)")
    public void email(@PathVariable Long id,
                      @RequestParam(defaultValue = "LINK") String format) {
        certificateService.email(id, format, requireBoss());
    }

    private Long requireBoss() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean boss = auth.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_BOSS"));
        if (!boss) {
            throw new NoAccessGrantedException();
        }
        return userId;
    }
}
