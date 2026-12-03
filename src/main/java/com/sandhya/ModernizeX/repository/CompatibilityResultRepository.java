package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.CompatibilityResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompatibilityResultRepository extends JpaRepository<CompatibilityResult, Long> {
    List<CompatibilityResult> findByAnalysisRunId(Long analysisRunId);

    void deleteByAnalysisRunId(Long analysisRunId);
}
