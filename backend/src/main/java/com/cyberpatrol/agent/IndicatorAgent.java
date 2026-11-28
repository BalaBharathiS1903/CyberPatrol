package com.cyberpatrol.agent;

import com.cyberpatrol.model.Complaint;
import com.cyberpatrol.model.CyberIndicator;
import com.cyberpatrol.service.IndicatorExtractionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class IndicatorAgent {

    private final IndicatorExtractionService extractionService;

    public List<CyberIndicator> extractAndSave(Complaint complaint) {
        log.debug("IndicatorAgent running for complaint id={}", complaint.getId());
        return extractionService.extractIndicators(complaint);
    }
}
