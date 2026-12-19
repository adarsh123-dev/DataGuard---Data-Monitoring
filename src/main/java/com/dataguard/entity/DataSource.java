
package com.dataguard.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "data_sources")
@Getter
@Setter
@NoArgsConstructor
public class DataSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DataSourceType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DataSourceStatus status = DataSourceStatus.INACTIVE;

    @Column(length = 500)
    private String description;

    @Column(length = 500)
    private String filePath;

    // MySQL connection details
    @Column(length = 500)
    private String connectionUrl;

    @Column(length = 150)
    private String username;

    @Column(length = 1000)
    private String encryptedPassword;

    // REST API connection details
    @Column(length = 1000)
    private String apiEndpoint;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ApiAuthType apiAuthType = ApiAuthType.NONE;

    @Column(length = 255)
    private String apiAuthKey;

    @Column(length = 2000)
    private String encryptedApiAuthValue;

    // User relationship
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
