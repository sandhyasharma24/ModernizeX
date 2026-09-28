package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.BusinessRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BusinessRuleRepository extends JpaRepository<BusinessRule, Long> {
    List<BusinessRule> findByAnalysisRunId(Long analysisRunId);
}
