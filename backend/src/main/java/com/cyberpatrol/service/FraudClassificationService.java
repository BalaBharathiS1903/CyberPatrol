package com.cyberpatrol.service;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FraudClassificationService {

    private static final String DISCLAIMER = "AI recommendation only — requires human officer verification.";

    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public void classify(WebsiteProfile profile, DomainIntelligence domainIntel, PaymentAnalysis payment) {
        profile.setAiDisclaimer(DISCLAIMER);

        if (geminiService.isConfigured()) {
            String prompt = buildPrompt(profile, domainIntel, payment);
            String raw = geminiService.generateText(prompt);
            if (raw != null && !raw.isBlank()) {
                try {
                    String json = raw.replaceAll("(?s)^```json\\s*|```$", "").trim();
                    JsonNode root = objectMapper.readTree(json);
                    profile.setAiClassification(root.path("classification").asText("SUSPICIOUS_UNKNOWN"));
                    profile.setAiConfidence(root.path("confidence").asDouble(0.75));
                    profile.setAiExplanation(root.path("explanation").asText("Classified by Gemini AI."));
                    return;
                } catch (Exception e) {
                    log.debug("Failed to parse Gemini classification JSON, falling back to heuristics: {}", e.getMessage());
                }
            }
        }

        applyHeuristicFallback(profile, payment);
    }

    private String buildPrompt(WebsiteProfile profile, DomainIntelligence domainIntel, PaymentAnalysis payment) {
        String snippet = Optional.ofNullable(profile.getVisibleText()).orElse("");
        if (snippet.length() > 1500) snippet = snippet.substring(0, 1500);

        return """
                You are a cybercrime intelligence analyst assisting law enforcement.
                Classify the website into one of: PHISHING, FAKE_INVESTMENT, FAKE_JOB, FAKE_ECOMMERCE, LOAN_SCAM, IMPERSONATION, CRYPTO_SCAM, BENIGN.
                Return ONLY valid JSON with keys: classification (string), confidence (number 0.0-1.0), explanation (concise 2-3 sentences).
                
                URL: %s
                Domain Age Days: %s
                Blacklist Status: %s
                Has Login Form: %s
                Payment Red Flags (%s): %s
                Risk Score: %s (%s)
                Page Text Snippet:
                %s
                """.formatted(
                profile.getTargetUrl(),
                domainIntel != null ? domainIntel.getDomainAgeDays() : "unknown",
                profile.getBlacklistStatus(),
                profile.getHasLoginForm(),
                payment != null ? payment.getRedFlagCount() : 0,
                payment != null ? payment.getRedFlagsTriggered() : "none",
                profile.getTotalRiskScore(),
                profile.getRiskLevel(),
                snippet
        );
    }

    private void applyHeuristicFallback(WebsiteProfile profile, PaymentAnalysis payment) {
        String lower = Optional.ofNullable(profile.getVisibleText()).orElse("").toLowerCase(Locale.ROOT);
        String flags = payment != null && payment.getRedFlagsTriggered() != null ? payment.getRedFlagsTriggered() : "";

        if (Boolean.TRUE.equals(profile.getHasLoginForm()) && (lower.contains("kyc") || lower.contains("bank") || flags.contains("RF15"))) {
            profile.setAiClassification("PHISHING");
            profile.setAiConfidence(0.82);
            profile.setAiExplanation("Detected credential/login form combined with banking or KYC verification keywords.");
        } else if (flags.contains("RF06") || lower.contains("trading") || lower.contains("profit")) {
            profile.setAiClassification("FAKE_INVESTMENT");
            profile.setAiConfidence(0.78);
            profile.setAiExplanation("Detected guaranteed return or trading investment claims with high-risk payment indicators.");
        } else if (flags.contains("RF13") || lower.contains("part-time") || lower.contains("work from home")) {
            profile.setAiClassification("FAKE_JOB");
            profile.setAiConfidence(0.76);
            profile.setAiExplanation("Detected task/part-time job solicitation paired with upfront deposit or recharge triggers.");
        } else if (flags.contains("RF12") || lower.contains("instant loan")) {
            profile.setAiClassification("LOAN_SCAM");
            profile.setAiConfidence(0.75);
            profile.setAiExplanation("Detected instant loan terminology paired with advance fee indicators.");
        } else if (profile.getTotalRiskScore() != null && profile.getTotalRiskScore() < 25.0) {
            profile.setAiClassification("BENIGN");
            profile.setAiConfidence(0.65);
            profile.setAiExplanation("Low composite risk score and no high-severity fraud indicators observed.");
        } else {
            profile.setAiClassification("SUSPICIOUS_FRAUD");
            profile.setAiConfidence(0.60);
            profile.setAiExplanation("Elevated composite risk score based on domain, content, or payment signals.");
        }
    }
}
