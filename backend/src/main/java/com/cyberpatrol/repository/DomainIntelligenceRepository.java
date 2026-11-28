package com.cyberpatrol.repository;

import com.cyberpatrol.model.DomainIntelligence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DomainIntelligenceRepository extends JpaRepository<DomainIntelligence, Long> {
    Optional<DomainIntelligence> findByWebsiteProfileId(Long websiteProfileId);
}
