
package com.dataguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.AuditLog;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByUserEmailOrderByCreatedAtDesc(
            String userEmail);

    Optional<AuditLog> findByIdAndUserEmail(
            Long id,
            String userEmail);

    long countByUserEmail(String userEmail);
}
