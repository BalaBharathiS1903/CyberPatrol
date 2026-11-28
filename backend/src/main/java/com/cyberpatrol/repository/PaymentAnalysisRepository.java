package com.cyberpatrol.repository;

import com.cyberpatrol.model.PaymentAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentAnalysisRepository extends JpaRepository<PaymentAnalysis, Long> {
    Optional<PaymentAnalysis> findByWebsiteProfileId(Long websiteProfileId);
}
