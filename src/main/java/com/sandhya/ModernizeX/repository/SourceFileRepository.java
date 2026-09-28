package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.SourceFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SourceFileRepository extends JpaRepository<SourceFile, Long> {
    List<SourceFile> findByAnalysisRunId(Long analysisRunId);
}
