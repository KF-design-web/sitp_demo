package com.example.sitp.certificate.repository;

import com.example.sitp.certificate.model.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    Optional<Certificate> findBySerial(String serial);

    Optional<Certificate> findByHolderIdAndCourseId(Long holderId, Long courseId);

    List<Certificate> findAllByOrderByIssuedAtDescIdDesc();

    List<Certificate> findAllByHolderIdOrderByIssuedAtDescIdDesc(Long holderId);

    long countByCourseId(Long courseId);

    long countByHolderId(Long holderId);

    void deleteByCourseId(Long courseId);

    void deleteByHolderId(Long holderId);
}
