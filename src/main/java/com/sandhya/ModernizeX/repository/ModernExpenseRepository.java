package com.sandhya.ModernizeX.repository;

import com.sandhya.ModernizeX.entity.ModernExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ModernExpenseRepository extends JpaRepository<ModernExpense, Long> {
}
