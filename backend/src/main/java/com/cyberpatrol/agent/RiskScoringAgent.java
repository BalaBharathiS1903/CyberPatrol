package com.cyberpatrol.agent;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.service.RiskScoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RiskScoringAgent {

    private final RiskScoringService riskScoringService;

    public void evaluate(WebsiteProfile profile, DomainIntelligence domainIntel, PaymentAnalysis payment) {
        log.debug("RiskScoringAgent evaluating profile id={}", profile.getId());
        riskScoringService.computeRiskScore(profile, domainIntel, payment);
    }
}
