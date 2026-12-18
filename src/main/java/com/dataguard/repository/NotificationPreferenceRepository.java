
package com.dataguard.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.NotificationPreference;

public interface NotificationPreferenceRepository
        extends JpaRepository<NotificationPreference, Long> {

    Optional<NotificationPreference> findByUserId(Long userId);

    boolean existsByUserId(Long userId);
}
