package com.dataguard.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cleaning_jobs")
@Getter
@Setter
@NoArgsConstructor
public class CleaningJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quality_scan_id", nullable = false)
    private QualityScan qualityScan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CleaningJobStatus status = CleaningJobStatus.PENDING;

    private Integer totalRecords = 0;

    private Integer cleanedRecords = 0;

    private Integer quarantinedRecords = 0;

    private Integer failedRecords = 0;
    
    @Column(length = 1000)
    private String cleanedFilePath;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}