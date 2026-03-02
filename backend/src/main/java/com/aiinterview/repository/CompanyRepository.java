package com.aiinterview.repository;

import com.aiinterview.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {
    
    List<Company> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    Optional<Company> findByIdAndUserId(Long id, Long userId);
    
    List<Company> findByUserIdAndCompanyNameContaining(Long userId, String keyword);
    
    long countByUserId(Long userId);
}
