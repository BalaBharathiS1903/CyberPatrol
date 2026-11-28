package com.cyberpatrol.service;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.model.WebsiteProfile.BlacklistStatus;
import com.cyberpatrol.model.WebsiteProfile.RiskLevel;
import com.cyberpatrol.repository.CyberIndicatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RiskScoringService {

    private final CyberIndicatorRepository indicatorRepository;

    @Value("${cyberpatrol.risk.weight.domain:0.30}")
    private double domainWeight;

    @Value("${cyberpatrol.risk.weight.content:0.25}")
    private double contentWeight;

    @Value("${cyberpatrol.risk.weight.payment:0.25}")
    private double paymentWeight;

    @Value("${cyberpatrol.risk.weight.correlation:0.20}")
    private double correlationWeight;

    public void computeRiskScore(WebsiteProfile profile, DomainIntelligence domainIntel, PaymentAnalysis payment) {
        double domainScore = calculateDomainScore(profile, domainIntel);
        double contentScore = calculateContentScore(profile);
        double paymentScore = payment != null && payment.getPaymentRiskScore() != null
                ? payment.getPaymentRiskScore()
                : 0.0;
        double correlationScore = calculateCorrelationScore(profile);

        double total = (domainScore * domainWeight)
                + (contentScore * contentWeight)
                + (paymentScore * paymentWeight)
                + (correlationScore * correlationWeight);

        total = Math.min(100.0, Math.round(total * 10.0) / 10.0);

        profile.setDomainRiskScore(domainScore);
        profile.setContentRiskScore(contentScore);
        profile.setPaymentRiskScore(paymentScore);
        profile.setCorrelationRiskScore(correlationScore);
        profile.setTotalRiskScore(total);
        profile.setRiskLevel(toRiskLevel(total));
    }

    private double calculateDomainScore(WebsiteProfile profile, DomainIntelligence intel) {
        double score = 0.0;
        if (profile.getBlacklistStatus() == BlacklistStatus.BLACKLISTED) {
            score += 60.0;
        } else if (profile.getBlacklistStatus() == BlacklistStatus.REPORTED) {
            score += 35.0;
        }

        if (intel != null) {
            if (intel.getDomainAgeDays() != null) {
                if (intel.getDomainAgeDays() < 30) score += 30.0;
                else if (intel.getDomainAgeDays() < 180) score += 18.0;
                else if (intel.getDomainAgeDays() < 365) score += 8.0;
            }
            if (Boolean.TRUE.equals(intel.getWhoisPrivacyProtected())) {
                score += 10.0;
            }
            if (intel.getSslIssuer() == null) {
                score += 10.0;
            }
        }
        return Math.min(100.0, score);
    }

    private double calculateContentScore(WebsiteProfile profile) {
        double score = 0.0;
        String text = Optional.ofNullable(profile.getVisibleText()).orElse("").toLowerCase(Locale.ROOT);

        if (Boolean.TRUE.equals(profile.getHasLoginForm())) score += 25.0;
        if (Boolean.TRUE.equals(profile.getHasPaymentForm())) score += 25.0;
        if (Boolean.TRUE.equals(profile.getHasInputForms())) score += 10.0;

        if (text.contains("kyc") || text.contains("verify account") || text.contains("otp")) score += 20.0;
        if (text.contains("guaranteed") || text.contains("double money") || text.contains("jackpot")) score += 20.0;
        if (text.contains("rbi") || text.contains("sebi") || text.contains("police") || text.contains("govt")) {
            score += 15.0;
        }
        return Math.min(100.0, score);
    }

    private double calculateCorrelationScore(WebsiteProfile profile) {
        String domain = profile.getDomain();
        if (domain == null || domain.isBlank()) return 0.0;
        long count = indicatorRepository.countByNormalizedDomain(domain);
        if (count >= 5) return 100.0;
        if (count >= 3) return 70.0;
        if (count >= 2) return 40.0;
        return 10.0;
    }

    private RiskLevel toRiskLevel(double score) {
        if (score >= 75.0) return RiskLevel.CRITICAL;
        if (score >= 50.0) return RiskLevel.HIGH;
        if (score >= 25.0) return RiskLevel.MEDIUM;
        return RiskLevel.LOW;
    }
}
