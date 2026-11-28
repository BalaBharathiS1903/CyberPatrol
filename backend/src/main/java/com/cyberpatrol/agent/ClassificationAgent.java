package com.cyberpatrol.agent;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.service.FraudClassificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClassificationAgent {

    private final FraudClassificationService classificationService;

    public void classify(WebsiteProfile profile, DomainIntelligence domainIntel, PaymentAnalysis payment) {
        log.debug("ClassificationAgent running for profile id={}", profile.getId());
        classificationService.classify(profile, domainIntel, payment);
    }
}
