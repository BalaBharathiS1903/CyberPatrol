package com.cyberpatrol.repository;

import com.cyberpatrol.model.WebsiteProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WebsiteProfileRepository extends JpaRepository<WebsiteProfile, Long> {
    Optional<WebsiteProfile> findByIndicatorId(Long indicatorId);
    List<WebsiteProfile> findByMonitoringEnabledTrue();
    long countByRiskLevel(WebsiteProfile.RiskLevel riskLevel);
    long countByVerificationStatus(WebsiteProfile.VerificationStatus verificationStatus);
    List<WebsiteProfile> findByDomain(String domain);
}
