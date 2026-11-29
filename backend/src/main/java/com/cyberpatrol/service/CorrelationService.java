package com.cyberpatrol.service;

import com.cyberpatrol.model.BlacklistRecord;
import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.BlacklistRepository;
import com.cyberpatrol.repository.DomainIntelligenceRepository;
import com.cyberpatrol.repository.PaymentAnalysisRepository;
import com.cyberpatrol.repository.WebsiteProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CorrelationService {

    private final WebsiteProfileRepository profileRepository;
    private final DomainIntelligenceRepository domainIntelRepository;
    private final PaymentAnalysisRepository paymentAnalysisRepository;
    private final BlacklistRepository blacklistRepository;

    /**
     * Correlates a website profile against existing analyzed profiles and blacklist records
     * for shared infrastructure (IP, NS, ASN, SSL, UPI) and look-alike / TLD-variation domains.
     */
    public List<Map<String, String>> findCorrelations(WebsiteProfile target, DomainIntelligence targetIntel, PaymentAnalysis targetPayment) {
        List<Map<String, String>> results = new ArrayList<>();
        if (target == null) return results;

        String targetDomain = normalizeDomain(target.getDomain());
        String targetIp = targetIntel != null ? safeLower(targetIntel.getResolvedIp()) : "";
        String targetAsn = targetIntel != null ? safeLower(targetIntel.getAsn()) : "";
        String targetSsl = targetIntel != null ? safeLower(targetIntel.getSslIssuer()) : "";
        Set<String> targetNs = splitTokens(targetIntel != null ? targetIntel.getNsRecords() : null);
        Set<String> targetUpis = splitTokens(targetPayment != null ? targetPayment.getDetectedUpiIds() : null);

        Set<String> seenKeys = new HashSet<>();

        for (WebsiteProfile other : profileRepository.findAll()) {
            if (Objects.equals(other.getId(), target.getId())) continue;
            String otherDomain = normalizeDomain(other.getDomain());

            if (!targetDomain.isEmpty() && !otherDomain.isEmpty()) {
                if (targetDomain.equals(otherDomain)) {
                    addUnique(results, seenKeys, "REPEATED_DOMAIN", otherDomain,
                            "Repeated domain in profile #" + other.getId() + " (" + other.getRiskLevel() + ")");
                } else if (isTldVariation(targetDomain, otherDomain)) {
                    addUnique(results, seenKeys, "TLD_VARIATION", otherDomain,
                            "Same domain label with different TLD (profile #" + other.getId() + ")");
                } else if (isLookAlike(targetDomain, otherDomain)) {
                    addUnique(results, seenKeys, "LOOK_ALIKE", otherDomain,
                            "Typosquatting / look-alike domain similarity (profile #" + other.getId() + ")");
                }
            }

            DomainIntelligence otherIntel = domainIntelRepository.findByWebsiteProfileId(other.getId()).orElse(null);
            if (otherIntel != null) {
                String otherIp = safeLower(otherIntel.getResolvedIp());
                if (!targetIp.isEmpty() && targetIp.equals(otherIp)) {
                    addUnique(results, seenKeys, "SHARED_IP", otherDomain.isEmpty() ? otherIp : otherDomain,
                            "Shares hosting IP " + targetIp + " with profile #" + other.getId());
                }
                Set<String> otherNs = splitTokens(otherIntel.getNsRecords());
                otherNs.retainAll(targetNs);
                if (!otherNs.isEmpty()) {
                    addUnique(results, seenKeys, "SHARED_NAMESERVER", otherDomain,
                            "Shares nameserver(s) " + String.join(", ", otherNs) + " (profile #" + other.getId() + ")");
                }
                String otherAsn = safeLower(otherIntel.getAsn());
                if (!targetAsn.isEmpty() && targetAsn.equals(otherAsn)) {
                    addUnique(results, seenKeys, "SHARED_ASN", otherDomain,
                            "Hosted on same ASN " + otherIntel.getAsn() + " (profile #" + other.getId() + ")");
                }
                String otherSsl = safeLower(otherIntel.getSslIssuer());
                if (!targetSsl.isEmpty() && targetSsl.equals(otherSsl)) {
                    addUnique(results, seenKeys, "SHARED_SSL", otherDomain,
                            "Same SSL issuer (profile #" + other.getId() + ")");
                }
            }

            if (!targetUpis.isEmpty()) {
                PaymentAnalysis otherPay = paymentAnalysisRepository.findByWebsiteProfileId(other.getId()).orElse(null);
                if (otherPay != null) {
                    Set<String> otherUpis = splitTokens(otherPay.getDetectedUpiIds());
                    otherUpis.retainAll(targetUpis);
                    if (!otherUpis.isEmpty()) {
                        addUnique(results, seenKeys, "SHARED_PAYMENT_UPI", otherDomain,
                                "Reuses UPI ID(s): " + String.join(", ", otherUpis) + " (profile #" + other.getId() + ")");
                    }
                }
            }
        }

        if (!targetDomain.isEmpty()) {
            for (BlacklistRecord rec : blacklistRepository.findAll()) {
                String blDomain = normalizeDomain(rec.getDomain());
                if (blDomain.isEmpty() || blDomain.equals(targetDomain)) continue;
                if (isTldVariation(targetDomain, blDomain)) {
                    addUnique(results, seenKeys, "BLACKLIST_TLD_VARIATION", blDomain,
                            "TLD variation of " + rec.getStatus() + " domain (" + rec.getSource() + ")");
                } else if (isLookAlike(targetDomain, blDomain)) {
                    addUnique(results, seenKeys, "BLACKLIST_LOOK_ALIKE", blDomain,
                            "Look-alike of " + rec.getStatus() + " domain (" + rec.getSource() + ")");
                }
            }
        }

        return results;
    }

    private void addUnique(List<Map<String, String>> results, Set<String> seen, String type, String domain, String detail) {
        String key = type + "|" + domain;
        if (seen.add(key)) {
            results.add(Map.of("type", type, "domain", domain, "detail", detail));
        }
    }

    private boolean isTldVariation(String d1, String d2) {
        String l1 = secondLevelLabel(d1);
        String l2 = secondLevelLabel(d2);
        return l1.length() >= 4 && l1.equals(l2) && !d1.equals(d2);
    }

    private boolean isLookAlike(String d1, String d2) {
        String l1 = secondLevelLabel(d1);
        String l2 = secondLevelLabel(d2);
        if (l1.length() < 5 || l2.length() < 5 || l1.equals(l2)) return false;
        if (Math.abs(l1.length() - l2.length()) > 2) return false;
        return levenshtein(l1, l2) <= 2;
    }

    private String secondLevelLabel(String domain) {
        String[] parts = domain.split("\\.");
        return parts.length >= 2 ? parts[0] : domain;
    }

    private int levenshtein(String a, String b) {
        int[] dp = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) dp[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int prev = dp[0];
            dp[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int tmp = dp[j];
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[j] = Math.min(Math.min(dp[j] + 1, dp[j - 1] + 1), prev + cost);
                prev = tmp;
            }
        }
        return dp[b.length()];
    }

    private String normalizeDomain(String d) {
        if (d == null) return "";
        String clean = d.trim().toLowerCase(Locale.ROOT);
        return clean.startsWith("www.") ? clean.substring(4) : clean;
    }

    private String safeLower(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private Set<String> splitTokens(String raw) {
        Set<String> set = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) return set;
        for (String part : raw.split(",")) {
            String t = part.trim().toLowerCase(Locale.ROOT);
            if (!t.isEmpty()) set.add(t);
        }
        return set;
    }
}
