package com.example.sitp.activity.repository;

import com.example.sitp.activity.model.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long>,
        JpaSpecificationExecutor<ActivityLog> {

    List<ActivityLog> findTop20ByOrderByCreatedAtDesc();

    List<ActivityLog> findAllByOrderByCreatedAtDesc();

    Optional<ActivityLog> findFirstByOrderByCreatedAtAsc();
}
