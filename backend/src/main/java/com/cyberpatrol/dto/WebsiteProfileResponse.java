package com.cyberpatrol.dto;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class WebsiteProfileResponse {
    private WebsiteProfile profile;
    private DomainIntelligence domainIntelligence;
    private PaymentAnalysis paymentAnalysis;
    private List<Map<String, String>> correlations;
}
