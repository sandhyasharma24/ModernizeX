package com.sandhya.ModernizeX.entity;

import com.sandhya.ModernizeX.enums.CompatibilityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "compatibility_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompatibilityResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "test_case_id", nullable = false)
    private Long testCaseId;

    @Column(name = "analysis_run_id", nullable = false)
    private Long analysisRunId;

    @Column(nullable = false)
    private Boolean passed;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompatibilityStatus status;

    @Column(name = "legacy_status", nullable = false)
    private Integer legacyStatus;

    @Column(name = "modern_status", nullable = false)
    private Integer modernStatus;

    @Column(columnDefinition = "TEXT")
    private String differences;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;
}
