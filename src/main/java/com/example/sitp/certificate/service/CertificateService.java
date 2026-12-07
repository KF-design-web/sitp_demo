package com.example.sitp.certificate.service;

import com.example.sitp.certificate.dto.CertificateResponse;
import com.example.sitp.certificate.dto.CertificateSettingsRequest;
import com.example.sitp.certificate.dto.CertificateSettingsResponse;
import com.example.sitp.certificate.dto.IssueCertificateRequest;
import com.example.sitp.certificate.dto.PublicCertificateResponse;
import java.util.List;

public interface CertificateService {

    CertificateSettingsResponse settings();
    CertificateSettingsResponse saveSettings(CertificateSettingsRequest request, Long actorId);
    List<CertificateResponse> list();
    List<CertificateResponse> myCertificates();
    CertificateResponse issue(IssueCertificateRequest request, Long actorId);
    PublicCertificateResponse bySerial(String serial);
    void email(Long certificateId, String format, Long actorId);
}
