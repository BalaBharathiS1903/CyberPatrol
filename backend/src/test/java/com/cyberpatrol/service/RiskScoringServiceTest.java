package com.cyberpatrol.service;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.CyberIndicatorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RiskScoringServiceTest {

    @Mock
    private CyberIndicatorRepository indicatorRepository;

    @InjectMocks
    private RiskScoringService riskScoringService;

    @Test
    void assignsCriticalRiskWhenAllSignalsAreHigh() {
        ReflectionTestUtils.setField(riskScoringService, "domainWeight", 0.30);
        ReflectionTestUtils.setField(riskScoringService, "contentWeight", 0.25);
        ReflectionTestUtils.setField(riskScoringService, "paymentWeight", 0.25);
        ReflectionTestUtils.setField(riskScoringService, "correlationWeight", 0.20);

        WebsiteProfile profile = WebsiteProfile.builder()
                .id(1L)
                .domain("evil-phish.xyz")
                .blacklistStatus(WebsiteProfile.BlacklistStatus.BLACKLISTED)
                .hasLoginForm(true)
                .hasPaymentForm(true)
                .visibleText("Urgent KYC verify account with OTP for RBI compliance")
                .build();

        DomainIntelligence intel = DomainIntelligence.builder()
                .domainAgeDays(5L)
                .whoisPrivacyProtected(true)
                .sslIssuer(null)
                .build();

        PaymentAnalysis payment = PaymentAnalysis.builder()
                .paymentRiskScore(90.0)
                .build();

        when(indicatorRepository.countByNormalizedDomain("evil-phish.xyz")).thenReturn(5L);

        riskScoringService.computeRiskScore(profile, intel, payment);

        assertEquals(WebsiteProfile.RiskLevel.CRITICAL, profile.getRiskLevel());
        assertTrue(profile.getTotalRiskScore() >= 75.0);
    }
}
