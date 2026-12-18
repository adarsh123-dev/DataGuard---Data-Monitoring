
package com.dataguard.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "quality_scans")
@Getter
@Setter
@NoArgsConstructor
public class QualityScan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "data_source_id", nullable = false)
    private DataSource dataSource;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QualityScanStatus status = QualityScanStatus.PENDING;

    private Integer totalRecords = 0;

    private Integer validRecords = 0;

    private Integer invalidRecords = 0;

    private Integer totalIssues = 0;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
