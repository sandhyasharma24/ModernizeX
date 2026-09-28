package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.ApiEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApiEndpointRepository extends JpaRepository<ApiEndpoint, Long> {
    List<ApiEndpoint> findByAnalysisRunId(Long analysisRunId);
}
