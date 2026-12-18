
package com.dataguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.QualityScan;

public interface QualityScanRepository
        extends JpaRepository<QualityScan, Long> {

    List<QualityScan> findAllByDataSourceId(Long dataSourceId);

    Optional<QualityScan> findByIdAndDataSourceUserId(
            Long id, Long userId);

}
