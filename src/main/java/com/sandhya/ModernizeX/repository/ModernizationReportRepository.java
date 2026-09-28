package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.ModernizationReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ModernizationReportRepository extends JpaRepository<ModernizationReport, Long> {
    Optional<ModernizationReport> findByAnalysisRunId(Long analysisRunId);
}
