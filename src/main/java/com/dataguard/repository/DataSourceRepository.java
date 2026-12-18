package com.dataguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dataguard.entity.DataSource;

public interface DataSourceRepository
        extends JpaRepository<DataSource, Long> {

    List<DataSource> findAllByUserId(Long userId);

    Optional<DataSource> findByIdAndUserId(Long id, Long userId);

    boolean existsByNameAndUserId(String name, Long userId);

    long countByUserId(Long userId);
}