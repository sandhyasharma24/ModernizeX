package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.AnalysisRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnalysisRunRepository extends JpaRepository<AnalysisRun, Long> {
    List<AnalysisRun> findByProjectId(Long projectId);

    List<AnalysisRun> findByProjectIdOrderByStartedAtDescIdDesc(Long projectId);
}
