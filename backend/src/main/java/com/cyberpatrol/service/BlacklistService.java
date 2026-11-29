package com.cyberpatrol.service;

import com.cyberpatrol.model.BlacklistRecord;
import com.cyberpatrol.model.WebsiteProfile.BlacklistStatus;
import com.cyberpatrol.repository.BlacklistRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlacklistService {

    private final BlacklistRepository blacklistRepository;

    @Qualifier("externalWebClient")
    private final WebClient externalWebClient;

    private final ObjectMapper objectMapper;

    @Value("${cyberpatrol.blacklist.openphish-url:https://openphish.com/feed.txt}")
    private String openPhishUrl;

    @Value("${cyberpatrol.blacklist.phishtank-api-key:}")
    private String phishTankApiKey;

    @Value("${cyberpatrol.blacklist.cache-hours:24}")
    private long cacheHours;

    private final Set<String> openPhishCache = ConcurrentHashMap.newKeySet();
    private volatile Instant lastFeedFetch = Instant.EPOCH;

    public record BlacklistCheckResult(BlacklistStatus status, List<String> sources) {
    }

    public BlacklistCheckResult check(String url, String domain) {
        List<String> matchedSources = new ArrayList<>();

        // 1. Check internal blacklist_records table
        List<BlacklistRecord> internalHits = blacklistRepository
                .findByIndicatorValueIgnoreCaseOrDomainIgnoreCase(url, domain == null ? "" : domain);

        boolean explicitlyBenign = false;
        for (BlacklistRecord rec : internalHits) {
            if ("BENIGN".equalsIgnoreCase(rec.getStatus())) {
                explicitlyBenign = true;
            } else if ("BLACKLISTED".equalsIgnoreCase(rec.getStatus())) {
                matchedSources.add("INTERNAL_DB");
            } else if ("REPORTED".equalsIgnoreCase(rec.getStatus())) {
                matchedSources.add("INTERNAL_REPORTED");
            }
        }

        if (explicitlyBenign && matchedSources.isEmpty()) {
            return new BlacklistCheckResult(BlacklistStatus.BENIGN, List.of("INTERNAL_BENIGN"));
        }

        // 2. Check cached OpenPhish feed
        refreshOpenPhishIfStale();
        if (openPhishCache.contains(url.toLowerCase(Locale.ROOT))
                || (domain != null && openPhishCache.stream().anyMatch(u -> u.contains(domain.toLowerCase(Locale.ROOT))))) {
            matchedSources.add("OPENPHISH");
        }

        // 3. Check PhishTank API
        if (checkPhishTank(url)) {
            matchedSources.add("PHISHTANK");
        }

        if (matchedSources.contains("INTERNAL_DB") || matchedSources.contains("OPENPHISH") || matchedSources.contains("PHISHTANK")) {
            return new BlacklistCheckResult(BlacklistStatus.BLACKLISTED, matchedSources);
        }
        if (matchedSources.contains("INTERNAL_REPORTED")) {
            return new BlacklistCheckResult(BlacklistStatus.REPORTED, matchedSources);
        }
        return new BlacklistCheckResult(BlacklistStatus.NEW, List.of());
    }

    private synchronized void refreshOpenPhishIfStale() {
        if (Instant.now().isBefore(lastFeedFetch.plus(cacheHours, ChronoUnit.HOURS))) {
            return;
        }
        try {
            String feed = externalWebClient.get()
                    .uri(openPhishUrl)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();
            if (feed != null && !feed.isBlank()) {
                openPhishCache.clear();
                Arrays.stream(feed.split("\\R"))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(s -> s.toLowerCase(Locale.ROOT))
                        .forEach(openPhishCache::add);
                lastFeedFetch = Instant.now();
                log.info("Refreshed OpenPhish feed: {} entries", openPhishCache.size());
            }
        } catch (Exception e) {
            lastFeedFetch = Instant.now().minus(cacheHours, ChronoUnit.HOURS).plus(10, ChronoUnit.MINUTES);
            log.debug("OpenPhish feed refresh failed (continuing with cached/empty): {}", e.getMessage());
        }
    }

    private boolean checkPhishTank(String url) {
        if (phishTankApiKey == null || phishTankApiKey.isBlank()) {
            return false;
        }
        try {
            String resp = externalWebClient.post()
                    .uri("https://checkurl.phishtank.com/checkurl/")
                    .body(BodyInserters.fromFormData("url", url)
                            .with("format", "json")
                            .with("app_key", phishTankApiKey))
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();
            if (resp != null) {
                JsonNode root = objectMapper.readTree(resp);
                return root.path("results").path("in_database").asBoolean(false)
                        && root.path("results").path("valid").asBoolean(false);
            }
        } catch (Exception e) {
            log.debug("PhishTank check failed: {}", e.getMessage());
        }
        return false;
    }
}
