package com.cyberpatrol.service;

import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.PaymentAnalysisRepository;
import com.cyberpatrol.util.RegexExtractor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class PaymentAnalysisService {

    private final PaymentAnalysisRepository paymentAnalysisRepository;

    public PaymentAnalysis analyzeAndSave(WebsiteProfile profile) {
        String text = Optional.ofNullable(profile.getVisibleText()).orElse("");
        String lower = text.toLowerCase(Locale.ROOT);

        Set<String> upiIds = RegexExtractor.extractUpiIds(text);
        boolean upiDetected = !upiIds.isEmpty() || containsAny(lower, "upi", "gpay", "phonepe", "paytm", "bhim");
        boolean qrDetected = containsAny(lower, "qr code", "scan & pay", "scan and pay", "upi://pay");
        boolean gatewayDetected = containsAny(lower, "razorpay", "cashfree", "payu", "instamojo", "stripe", "paypal", "ccavenue");
        boolean cryptoDetected = containsAny(lower, "usdt", "bitcoin", "btc", "ethereum", "eth", "trc20", "erc20", "binance", "crypto wallet");
        boolean giftCardDetected = containsAny(lower, "gift card", "amazon pay code", "google play code", "steam card", "itunes card");

        List<String> gateways = new ArrayList<>();
        for (String gw : List.of("razorpay", "cashfree", "payu", "instamojo", "stripe", "paypal", "ccavenue")) {
            if (lower.contains(gw)) gateways.add(gw);
        }

        // 16 Payment Red Flags Checklist
        List<String> triggeredFlags = new ArrayList<>();
        if (upiDetected && !gatewayDetected) triggeredFlags.add("RF01_PERSONAL_OR_UNVERIFIED_UPI_ONLY");
        if (qrDetected) triggeredFlags.add("RF02_STATIC_QR_PAYMENT_SOLICITATION");
        if (cryptoDetected) triggeredFlags.add("RF03_CRYPTOCURRENCY_ONLY_OR_WALLET");
        if (giftCardDetected) triggeredFlags.add("RF04_GIFT_CARD_PAYMENT_DEMAND");
        if (containsAny(lower, "registration fee", "processing fee", "joining fee", "activation fee")) {
            triggeredFlags.add("RF05_UPFRONT_REGISTRATION_OR_PROCESSING_FEE");
        }
        if (containsAny(lower, "guaranteed return", "double your money", "daily profit", "fixed return")) {
            triggeredFlags.add("RF06_GUARANTEED_HIGH_RETURN_PROMISE");
        }
        if (containsAny(lower, "pay within", "limited time", "urgent payment", "expires in", "account will be blocked")) {
            triggeredFlags.add("RF07_ARTIFICIAL_URGENCY_PRESSURE");
        }
        if (containsAny(lower, "no refund", "non-refundable", "non refundable")) {
            triggeredFlags.add("RF08_STRICT_NO_REFUND_CLAUSE");
        }
        if (containsAny(lower, "telegram", "whatsapp") && (upiDetected || cryptoDetected || qrDetected)) {
            triggeredFlags.add("RF09_OFF_PLATFORM_MESSAGING_PAYMENT");
        }
        if (containsAny(lower, "bank transfer", "imps", "neft", "rtgs") && !containsAny(lower, "gst", "cin", "llpin")) {
            triggeredFlags.add("RF10_UNVERIFIED_DIRECT_BANK_TRANSFER");
        }
        if (Boolean.TRUE.equals(profile.getHasPaymentForm()) && !lower.contains("https://")) {
            triggeredFlags.add("RF11_INSECURE_PAYMENT_CONTEXT");
        }
        if (containsAny(lower, "loan approval", "cibil", "instant loan") && containsAny(lower, "fee", "deposit", "charge")) {
            triggeredFlags.add("RF12_ADVANCE_FEE_LOAN_PATTERN");
        }
        if (containsAny(lower, "task", "part-time", "work from home") && containsAny(lower, "recharge", "deposit", "vip level")) {
            triggeredFlags.add("RF13_TASK_SCAM_RECHARGE_DEPOSIT");
        }
        if (containsAny(lower, "customs", "courier", "parcel", "clearance fee", "fine")) {
            triggeredFlags.add("RF14_FAKE_CUSTOMS_OR_PARCEL_FEE");
        }
        if (containsAny(lower, "kyc", "pan update", "aadhaar update") && containsAny(lower, "card", "cvv", "otp", "pin")) {
            triggeredFlags.add("RF15_KYC_CREDENTIAL_HARVESTING");
        }
        if (!containsAny(lower, "privacy policy", "terms and conditions", "terms of service") && (upiDetected || gatewayDetected || cryptoDetected)) {
            triggeredFlags.add("RF16_MISSING_MERCHANT_LEGAL_DISCLOSURES");
        }

        Map<String, Double> flagWeights = Map.ofEntries(
                Map.entry("RF01_PERSONAL_OR_UNVERIFIED_UPI_ONLY", 14.0),
                Map.entry("RF02_STATIC_QR_PAYMENT_SOLICITATION", 12.0),
                Map.entry("RF03_CRYPTOCURRENCY_ONLY_OR_WALLET", 18.0),
                Map.entry("RF04_GIFT_CARD_PAYMENT_DEMAND", 18.0),
                Map.entry("RF05_UPFRONT_REGISTRATION_OR_PROCESSING_FEE", 15.0),
                Map.entry("RF06_GUARANTEED_HIGH_RETURN_PROMISE", 15.0),
                Map.entry("RF07_ARTIFICIAL_URGENCY_PRESSURE", 12.0),
                Map.entry("RF08_STRICT_NO_REFUND_CLAUSE", 10.0),
                Map.entry("RF09_OFF_PLATFORM_MESSAGING_PAYMENT", 14.0),
                Map.entry("RF10_UNVERIFIED_DIRECT_BANK_TRANSFER", 12.0),
                Map.entry("RF11_INSECURE_PAYMENT_CONTEXT", 16.0),
                Map.entry("RF12_ADVANCE_FEE_LOAN_PATTERN", 15.0),
                Map.entry("RF13_TASK_SCAM_RECHARGE_DEPOSIT", 16.0),
                Map.entry("RF14_FAKE_CUSTOMS_OR_PARCEL_FEE", 16.0),
                Map.entry("RF15_KYC_CREDENTIAL_HARVESTING", 20.0),
                Map.entry("RF16_MISSING_MERCHANT_LEGAL_DISCLOSURES", 10.0)
        );

        double weightedSum = 0.0;
        for (String flag : triggeredFlags) {
            weightedSum += flagWeights.getOrDefault(flag, 10.0);
        }
        double score = Math.min(100.0, weightedSum);
        score = Math.round(score * 10.0) / 10.0;

        PaymentAnalysis analysis = paymentAnalysisRepository.findByWebsiteProfileId(profile.getId())
                .orElse(PaymentAnalysis.builder().websiteProfile(profile).build());

        analysis.setUpiDetected(upiDetected);
        analysis.setQrDetected(qrDetected);
        analysis.setGatewayDetected(gatewayDetected);
        analysis.setCryptoDetected(cryptoDetected);
        analysis.setGiftCardDetected(giftCardDetected);
        analysis.setDetectedUpiIds(String.join(", ", upiIds));
        analysis.setDetectedGateways(String.join(", ", gateways));
        analysis.setRedFlagsTriggered(String.join(", ", triggeredFlags));
        analysis.setRedFlagCount(triggeredFlags.size());
        analysis.setPaymentRiskScore(score);

        return paymentAnalysisRepository.save(analysis);
    }

    private boolean containsAny(String text, String... terms) {
        for (String t : terms) {
            if (text.contains(t)) return true;
        }
        return false;
    }
}
