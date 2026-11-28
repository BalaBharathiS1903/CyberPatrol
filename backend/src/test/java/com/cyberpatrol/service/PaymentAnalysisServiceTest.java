package com.cyberpatrol.service;

import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.PaymentAnalysisRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentAnalysisServiceTest {

    @Mock
    private PaymentAnalysisRepository repository;

    @InjectMocks
    private PaymentAnalysisService service;

    @Test
    void detectsMultiplePaymentRedFlagsAndComputesScore() {
        WebsiteProfile profile = WebsiteProfile.builder()
                .id(1L)
                .targetUrl("http://scam-task.xyz")
                .hasPaymentForm(true)
                .visibleText("Pay registration fee via UPI to fraud@ybl or USDT TRC20. Guaranteed return! Pay within 10 mins. No refund. Contact on Telegram.")
                .build();

        when(repository.findByWebsiteProfileId(1L)).thenReturn(Optional.empty());
        when(repository.save(any(PaymentAnalysis.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentAnalysis result = service.analyzeAndSave(profile);

        assertTrue(result.getUpiDetected());
        assertTrue(result.getCryptoDetected());
        assertTrue(result.getRedFlagCount() >= 6);
        assertTrue(result.getPaymentRiskScore() > 50.0);
        assertTrue(result.getRedFlagsTriggered().contains("RF03_CRYPTOCURRENCY_ONLY_OR_WALLET"));
    }
}
