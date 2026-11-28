package com.cyberpatrol.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class DashboardStatsResponse {
    private long totalComplaints;
    private long totalIndicators;
    private long totalWebsitesAnalyzed;
    private long pendingVerification;
    private long verifiedCases;
    private long unacknowledgedAlerts;
    private Map<String, Long> riskDistribution;
}
