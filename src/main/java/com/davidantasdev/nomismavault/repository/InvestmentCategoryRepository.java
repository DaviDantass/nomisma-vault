package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.InvestmentCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestmentCategoryRepository extends JpaRepository<InvestmentCategory, Long> {

  boolean existsByName(String name);
}
