package com.example.sitp.certificate.repository;

import com.example.sitp.certificate.model.CertificateSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateSettingsRepository extends JpaRepository<CertificateSettings, Long> {
}
