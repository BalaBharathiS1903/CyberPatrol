package com.cyberpatrol.repository;

import com.cyberpatrol.model.CyberIndicator;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CyberIndicatorRepository extends JpaRepository<CyberIndicator, Long> {
    List<CyberIndicator> findByComplaintId(Long complaintId);
    long countByNormalizedDomain(String normalizedDomain);
    long countByIndicatorValue(String indicatorValue);
    boolean existsByComplaintIdAndIndicatorTypeAndIndicatorValue(
            Long complaintId,
            CyberIndicator.IndicatorType indicatorType,
            String indicatorValue
    );
}
