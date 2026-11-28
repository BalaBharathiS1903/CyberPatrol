package com.cyberpatrol.controller;

import com.cyberpatrol.dto.DashboardStatsResponse;
import com.cyberpatrol.model.MonitoringAlert;
import com.cyberpatrol.model.WebsiteProfile.RiskLevel;
import com.cyberpatrol.model.WebsiteProfile.VerificationStatus;
import com.cyberpatrol.repository.*;
import com.cyberpatrol.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MonitoringController {

    private final MonitoringAlertRepository alertRepository;
    private final MonitoringService monitoringService;
    private final ComplaintRepository complaintRepository;
    private final CyberIndicatorRepository indicatorRepository;
    private final WebsiteProfileRepository profileRepository;

    @GetMapping("/monitor/alerts")
    public ResponseEntity<List<MonitoringAlert>> getAlerts(@RequestParam(defaultValue = "false") boolean unacknowledgedOnly) {
        return ResponseEntity.ok(unacknowledgedOnly
                ? alertRepository.findByAcknowledgedFalseOrderByDetectedAtDesc()
                : alertRepository.findAllByOrderByDetectedAtDesc());
    }

    @PutMapping("/monitor/alerts/{id}/ack")
    public ResponseEntity<MonitoringAlert> acknowledgeAlert(@PathVariable Long id) {
        MonitoringAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + id));
        alert.setAcknowledged(true);
        return ResponseEntity.ok(alertRepository.save(alert));
    }

    @PostMapping("/monitor/run")
    public ResponseEntity<Map<String, String>> triggerRecheck() {
        monitoringService.runDailyRecheck();
        return ResponseEntity.ok(Map.of("status", "Monitoring recheck completed"));
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<DashboardStatsResponse> getDashboardStats() {
        Map<String, Long> riskDist = new LinkedHashMap<>();
        for (RiskLevel level : RiskLevel.values()) {
            riskDist.put(level.name(), profileRepository.countByRiskLevel(level));
        }

        long totalAnalyzed = profileRepository.count();
        long pending = profileRepository.countByVerificationStatus(VerificationStatus.PENDING_REVIEW);

        return ResponseEntity.ok(DashboardStatsResponse.builder()
                .totalComplaints(complaintRepository.count())
                .totalIndicators(indicatorRepository.count())
                .totalWebsitesAnalyzed(totalAnalyzed)
                .pendingVerification(pending)
                .verifiedCases(Math.max(0, totalAnalyzed - pending))
                .unacknowledgedAlerts(alertRepository.countByAcknowledgedFalse())
                .riskDistribution(riskDist)
                .build());
    }
}
