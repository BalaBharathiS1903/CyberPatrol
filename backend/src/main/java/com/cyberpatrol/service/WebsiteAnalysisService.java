package com.cyberpatrol.service;

import com.cyberpatrol.agent.ClassificationAgent;
import com.cyberpatrol.agent.DomainIntelAgent;
import com.cyberpatrol.agent.RiskScoringAgent;
import com.cyberpatrol.dto.WebsiteProfileResponse;
import com.cyberpatrol.model.*;
import com.cyberpatrol.repository.CyberIndicatorRepository;
import com.cyberpatrol.repository.DomainIntelligenceRepository;
import com.cyberpatrol.repository.PaymentAnalysisRepository;
import com.cyberpatrol.repository.WebsiteProfileRepository;
import com.cyberpatrol.util.RegexExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebsiteAnalysisService {

    private final CyberIndicatorRepository indicatorRepository;
    private final WebsiteProfileRepository profileRepository;
    private final DomainIntelligenceRepository domainIntelRepository;
    private final PaymentAnalysisRepository paymentAnalysisRepository;

    private final DomainIntelAgent domainIntelAgent;
    private final PlaywrightService playwrightService;
    private final BlacklistService blacklistService;
    private final PaymentAnalysisService paymentAnalysisService;
    private final RiskScoringAgent riskScoringAgent;
    private final ClassificationAgent classificationAgent;
    private final CorrelationService correlationService;

    @Transactional
    public WebsiteProfileResponse analyzeIndicator(Long indicatorId) {
        CyberIndicator indicator = indicatorRepository.findById(indicatorId)
                .orElseThrow(() -> new IllegalArgumentException("Indicator not found: " + indicatorId));

        String targetUrl = truncate(indicator.getIndicatorValue(), 1000);
        String domain = indicator.getNormalizedDomain();
        if (domain == null || domain.isBlank()) {
            domain = RegexExtractor.extractDomainFromUrl(targetUrl);
        }
        domain = truncate(domain, 255);

        WebsiteProfile profile = profileRepository.findByIndicatorId(indicatorId)
                .orElse(WebsiteProfile.builder()
                        .indicator(indicator)
                        .targetUrl(targetUrl)
                        .domain(domain)
                        .captureStatus(WebsiteProfile.CaptureStatus.PENDING)
                        .build());

        profile.setTargetUrl(targetUrl);
        profile.setDomain(domain);
        profile = profileRepository.save(profile);

        // Step 1: WHOIS & DNS Intelligence
        DomainIntelligence domainIntel = null;
        if (domain != null && !domain.isBlank()) {
            domainIntel = domainIntelAgent.enrich(profile, domain);
        }

        // Step 2: Headless Playwright Capture & DOM inspection
        playwrightService.captureAndInspect(profile);

        // Step 3: Blacklist Check
        BlacklistService.BlacklistCheckResult blResult = blacklistService.check(targetUrl, domain);
        profile.setBlacklistStatus(blResult.status());
        profile.setBlacklistSources(truncate(String.join(", ", blResult.sources()), 500));

        // Step 4: Payment Analysis (16 red flags)
        PaymentAnalysis payment = paymentAnalysisService.analyzeAndSave(profile);

        // Step 5: Composite Risk Scoring
        riskScoringAgent.evaluate(profile, domainIntel, payment);

        // Step 6: AI Fraud Classification (Recommendation Only)
        classificationAgent.classify(profile, domainIntel, payment);

        profile.setLastCheckedAt(LocalDateTime.now());
        profile = profileRepository.save(profile);

        return WebsiteProfileResponse.builder()
                .profile(profile)
                .domainIntelligence(domainIntel)
                .paymentAnalysis(payment)
                .correlations(correlationService.findCorrelations(profile, domainIntel, payment))
                .build();
    }

    private String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) return val;
        return val.substring(0, maxLen);
    }

    public WebsiteProfileResponse getProfile(Long profileId) {
        WebsiteProfile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("WebsiteProfile not found: " + profileId));
        DomainIntelligence intel = domainIntelRepository.findByWebsiteProfileId(profileId).orElse(null);
        PaymentAnalysis payment = paymentAnalysisRepository.findByWebsiteProfileId(profileId).orElse(null);
        return WebsiteProfileResponse.builder()
                .profile(profile)
                .domainIntelligence(intel)
                .paymentAnalysis(payment)
                .correlations(correlationService.findCorrelations(profile, intel, payment))
                .build();
    }
}
