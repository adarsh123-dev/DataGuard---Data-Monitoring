
package com.dataguard.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "quarantined_records")
@Getter
@Setter
@NoArgsConstructor
public class QuarantinedRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cleaning_job_id", nullable = false)
    private CleaningJob cleaningJob;

    @Column(name = "source_row_number", nullable = false)
    private Integer rowNumber;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String originalData;

    @Column(columnDefinition = "TEXT")
    private String reason;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
