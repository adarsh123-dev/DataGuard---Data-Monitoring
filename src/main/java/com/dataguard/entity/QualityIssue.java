package com.dataguard.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "quality_issues")
@Getter
@Setter
@NoArgsConstructor
public class QualityIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quality_scan_id", nullable = false)
    private QualityScan qualityScan;

    @Column(nullable = false, length = 100)
    private String issueType;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "source_row_number")
    private Integer rowNumber;

    @Column(length = 150)
    private String columnName;

    @Column(columnDefinition = "TEXT")
    private String originalValue;

    @Column(length = 30)
    private String severity;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}