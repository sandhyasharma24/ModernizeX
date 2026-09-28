package com.sandhya.ModernizeX.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "modernization_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModernizationReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "analysis_run_id", nullable = false)
    private Long analysisRunId;

    @Column(name = "executive_summary", nullable = false, columnDefinition = "TEXT")
    private String executiveSummary;

    @Column(name = "current_state", nullable = false, columnDefinition = "TEXT")
    private String currentState;

    @Column(name = "target_state", nullable = false, columnDefinition = "TEXT")
    private String targetState;

    @Column(name = "identified_risks", nullable = false, columnDefinition = "TEXT")
    private String identifiedRisks;

    @Column(name = "migration_phases", nullable = false, columnDefinition = "TEXT")
    private String migrationPhases;

    @Column(name = "compatibility_requirements", nullable = false, columnDefinition = "TEXT")
    private String compatibilityRequirements;

    @Column(name = "testing_requirements", nullable = false, columnDefinition = "TEXT")
    private String testingRequirements;

    @Column(name = "human_review_items", nullable = false, columnDefinition = "TEXT")
    private String humanReviewItems;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
