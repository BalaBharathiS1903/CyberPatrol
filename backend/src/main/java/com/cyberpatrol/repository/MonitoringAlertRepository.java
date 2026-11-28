package com.cyberpatrol.repository;

import com.cyberpatrol.model.MonitoringAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MonitoringAlertRepository extends JpaRepository<MonitoringAlert, Long> {
    List<MonitoringAlert> findAllByOrderByDetectedAtDesc();
    List<MonitoringAlert> findByAcknowledgedFalseOrderByDetectedAtDesc();
    long countByAcknowledgedFalse();
}
