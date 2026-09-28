package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.CompatibilityTestCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompatibilityTestCaseRepository extends JpaRepository<CompatibilityTestCase, Long> {
    List<CompatibilityTestCase> findByAnalysisRunId(Long analysisRunId);
}
