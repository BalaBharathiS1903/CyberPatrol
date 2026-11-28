package com.cyberpatrol.service;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.DomainIntelligenceRepository;
import com.cyberpatrol.repository.PaymentAnalysisRepository;
import com.cyberpatrol.repository.WebsiteProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private WebsiteProfileRepository profileRepository;
    @Mock
    private DomainIntelligenceRepository domainIntelRepository;
    @Mock
    private PaymentAnalysisRepository paymentAnalysisRepository;

    @InjectMocks
    private ReportService reportService;

    @Test
    void generatesPdfAndDocxNoticeBytes() throws Exception {
        WebsiteProfile profile = WebsiteProfile.builder()
                .id(42L)
                .targetUrl("https://fake-kyc.xyz")
                .domain("fake-kyc.xyz")
                .screenshotSha256("abc123def456")
                .aiClassification("PHISHING")
                .totalRiskScore(88.0)
                .riskLevel(WebsiteProfile.RiskLevel.CRITICAL)
                .verifiedBy("Inspector Raj")
                .build();

        DomainIntelligence intel = DomainIntelligence.builder()
                .registrar("Example Registrar")
                .abuseEmail("abuse@example.com")
                .resolvedIp("1.2.3.4")
                .build();

        when(profileRepository.findById(42L)).thenReturn(Optional.of(profile));
        when(domainIntelRepository.findByWebsiteProfileId(42L)).thenReturn(Optional.of(intel));
        when(paymentAnalysisRepository.findByWebsiteProfileId(42L)).thenReturn(Optional.of(PaymentAnalysis.builder().build()));

        byte[] pdf = reportService.generateInvestigationPdf(42L);
        byte[] docx = reportService.generateNotice79_3b(42L);

        assertNotNull(pdf);
        assertTrue(pdf.length > 100);
        assertEquals("%PDF", new String(pdf, 0, 4));

        assertNotNull(docx);
        assertTrue(docx.length > 100);
    }
}
