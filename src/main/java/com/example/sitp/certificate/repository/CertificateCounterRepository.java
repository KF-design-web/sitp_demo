package com.example.sitp.certificate.repository;

import com.example.sitp.certificate.model.CertificateCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CertificateCounterRepository extends JpaRepository<CertificateCounter, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select counter from CertificateCounter counter where counter.year = :year")

    Optional<CertificateCounter> lockByYear(@Param("year") Integer year);
}
