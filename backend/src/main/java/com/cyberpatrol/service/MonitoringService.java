package com.cyberpatrol.service;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.MonitoringAlert;
import com.cyberpatrol.model.MonitoringAlert.ChangeType;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.DomainIntelligenceRepository;
import com.cyberpatrol.repository.MonitoringAlertRepository;
import com.cyberpatrol.repository.WebsiteProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonitoringService {

    private final WebsiteProfileRepository profileRepository;
    private final DomainIntelligenceRepository domainIntelRepository;
    private final MonitoringAlertRepository alertRepository;
    private final WhoisDnsService whoisDnsService;
    private final PlaywrightService playwrightService;
    private final BlacklistService blacklistService;

    @Transactional
    public void runDailyRecheck() {
        List<WebsiteProfile> activeProfiles = profileRepository.findByMonitoringEnabledTrue();
        log.info("Starting scheduled monitoring recheck for {} profiles", activeProfiles.size());

        for (WebsiteProfile profile : activeProfiles) {
            try {
                recheckProfile(profile);
            } catch (Exception e) {
                log.warn("Monitoring recheck failed for profile id={}: {}", profile.getId(), e.getMessage());
            }
        }
    }

    private void recheckProfile(WebsiteProfile profile) {
        String prevIp = null;
        String prevDns = null;
        String prevSsl = null;
        DomainIntelligence existingIntel = domainIntelRepository.findByWebsiteProfileId(profile.getId()).orElse(null);
        if (existingIntel != null) {
            prevIp = existingIntel.getResolvedIp();
            prevDns = existingIntel.getARecords() + "|" + existingIntel.getNsRecords();
            prevSsl = existingIntel.getSslIssuer();
        }

        String prevContentHash = profile.getContentSha256();
        WebsiteProfile.CaptureStatus prevCapture = profile.getCaptureStatus();
        WebsiteProfile.BlacklistStatus prevBlacklist = profile.getBlacklistStatus();

        // Recheck WHOIS/DNS/SSL
        if (profile.getDomain() != null && !profile.getDomain().isBlank()) {
            DomainIntelligence updatedIntel = whoisDnsService.collectAndSave(profile, profile.getDomain());
            if (!Objects.equals(prevIp, updatedIntel.getResolvedIp())) {
                createAlert(profile, ChangeType.IP_CHANGE, prevIp, updatedIntel.getResolvedIp(), "HIGH");
            }
            String newDns = updatedIntel.getARecords() + "|" + updatedIntel.getNsRecords();
            if (!Objects.equals(prevDns, newDns)) {
                createAlert(profile, ChangeType.DNS_CHANGE, prevDns, newDns, "MEDIUM");
            }
            if (!Objects.equals(prevSsl, updatedIntel.getSslIssuer())) {
                createAlert(profile, ChangeType.SSL_CHANGE, prevSsl, updatedIntel.getSslIssuer(), "MEDIUM");
            }
        }

        // Recheck Blacklist
        BlacklistService.BlacklistCheckResult bl = blacklistService.check(profile.getTargetUrl(), profile.getDomain());
        if (prevBlacklist != bl.status()) {
            createAlert(profile, ChangeType.BLACKLIST_CHANGE,
                    String.valueOf(prevBlacklist), String.valueOf(bl.status()), "HIGH");
            profile.setBlacklistStatus(bl.status());
            profile.setBlacklistSources(String.join(", ", bl.sources()));
        }

        // Recheck Availability & Content Hash
        playwrightService.captureAndInspect(profile);
        if (prevCapture != profile.getCaptureStatus()) {
            createAlert(profile, ChangeType.AVAILABILITY_CHANGE,
                    String.valueOf(prevCapture), String.valueOf(profile.getCaptureStatus()), "MEDIUM");
        }
        if (prevContentHash != null && profile.getContentSha256() != null
                && !Objects.equals(prevContentHash, profile.getContentSha256())) {
            createAlert(profile, ChangeType.CONTENT_CHANGE, prevContentHash, profile.getContentSha256(), "HIGH");
        }

        profile.setLastCheckedAt(LocalDateTime.now());
        profileRepository.save(profile);
    }

    private void createAlert(WebsiteProfile profile, ChangeType type, String oldVal, String newVal, String severity) {
        MonitoringAlert alert = MonitoringAlert.builder()
                .websiteProfile(profile)
                .changeType(type)
                .previousValue(oldVal)
                .newValue(newVal)
                .severity(severity)
                .acknowledged(false)
                .build();
        alertRepository.save(alert);
    }
}
