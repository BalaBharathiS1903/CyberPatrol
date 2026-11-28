package com.cyberpatrol.agent;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.service.WhoisDnsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DomainIntelAgent {

    private final WhoisDnsService whoisDnsService;

    public DomainIntelligence enrich(WebsiteProfile profile, String domain) {
        log.debug("DomainIntelAgent enriching domain={}", domain);
        return whoisDnsService.collectAndSave(profile, domain);
    }
}
