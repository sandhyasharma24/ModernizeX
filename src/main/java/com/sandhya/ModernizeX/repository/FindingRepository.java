package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.Finding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FindingRepository extends JpaRepository<Finding, Long> {
    List<Finding> findByAnalysisRunId(Long analysisRunId);
}
