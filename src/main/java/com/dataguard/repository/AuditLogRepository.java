
package com.dataguard.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.AuditLog;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findAllByUserEmailOrderByCreatedAtDesc(
            String userEmail,
            Pageable pageable
    );

    Optional<AuditLog> findByIdAndUserEmail(
            Long id,
            String userEmail
    );

    Page<AuditLog> findByUserEmailAndActionContainingIgnoreCaseOrderByCreatedAtDesc(
            String userEmail,
            String action,
            Pageable pageable
    );

    long countByUserEmail(String userEmail);
}
