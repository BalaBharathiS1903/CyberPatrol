package com.cyberpatrol.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "website_profiles", indexes = {
        @Index(name = "idx_profile_domain", columnList = "domain"),
        @Index(name = "idx_profile_risk", columnList = "risk_level")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebsiteProfile {

    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum BlacklistStatus {
        BLACKLISTED, REPORTED, MONITORING, NEW, BENIGN
    }

    public enum CaptureStatus {
        SUCCESS, TIMEOUT, CAPTCHA, GEO_BLOCKED, CONNECTION_ERROR, HTTP_ERROR, PENDING
    }

    public enum VerificationStatus {
        PENDING_REVIEW, ACCEPTED, MODIFIED, REJECTED, BENIGN_FALSE_POSITIVE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indicator_id")
    private CyberIndicator indicator;

    @Column(name = "target_url", nullable = false, length = 1000)
    private String targetUrl;

    @Column(name = "final_redirect_url", length = 1000)
    private String finalRedirectUrl;

    @Column(name = "domain", length = 255)
    private String domain;

    @Enumerated(EnumType.STRING)
    @Column(name = "capture_status", length = 30)
    private CaptureStatus captureStatus;

    @Lob
    @Column(name = "capture_error", columnDefinition = "TEXT")
    private String captureError;

    @Column(name = "http_status_code")
    private Integer httpStatusCode;

    @Column(name = "screenshot_path", length = 500)
    private String screenshotPath;

    @Column(name = "screenshot_sha256", length = 64)
    private String screenshotSha256;

    @JsonIgnore
    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "screenshot_data", columnDefinition = "LONGBLOB")
    private byte[] screenshotData;

    @Lob
    @Column(name = "visible_text", columnDefinition = "LONGTEXT")
    private String visibleText;

    @Column(name = "content_sha256", length = 64)
    private String contentSha256;

    @Column(name = "has_login_form")
    private Boolean hasLoginForm;

    @Column(name = "has_payment_form")
    private Boolean hasPaymentForm;

    @Column(name = "has_input_forms")
    private Boolean hasInputForms;

    @Column(name = "detected_contacts", length = 1000)
    private String detectedContacts;

    @Enumerated(EnumType.STRING)
    @Column(name = "blacklist_status", length = 30)
    private BlacklistStatus blacklistStatus;

    @Column(name = "blacklist_sources", length = 500)
    private String blacklistSources;

    // Risk Scoring Breakdown
    @Column(name = "domain_risk_score")
    private Double domainRiskScore;

    @Column(name = "content_risk_score")
    private Double contentRiskScore;

    @Column(name = "payment_risk_score")
    private Double paymentRiskScore;

    @Column(name = "correlation_risk_score")
    private Double correlationRiskScore;

    @Column(name = "total_risk_score")
    private Double totalRiskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", length = 20)
    private RiskLevel riskLevel;

    // AI Fraud Classification (Recommendation Only)
    @Column(name = "ai_classification", length = 100)
    private String aiClassification;

    @Column(name = "ai_confidence")
    private Double aiConfidence;

    @Lob
    @Column(name = "ai_explanation", columnDefinition = "TEXT")
    private String aiExplanation;

    @Column(name = "ai_disclaimer", length = 255)
    private String aiDisclaimer;

    // Human Officer Verification
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", length = 30)
    private VerificationStatus verificationStatus;

    @Column(name = "officer_classification", length = 100)
    private String officerClassification;

    @Column(name = "confirmed_red_flags", length = 2000)
    private String confirmedRedFlags;

    @Column(name = "rejected_red_flags", length = 2000)
    private String rejectedRedFlags;

    @Lob
    @Column(name = "officer_remarks", columnDefinition = "TEXT")
    private String officerRemarks;

    @Column(name = "evidence_reference", length = 255)
    private String evidenceReference;

    @Column(name = "verified_by", length = 150)
    private String verifiedBy;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "monitoring_enabled")
    private Boolean monitoringEnabled;

    @Column(name = "last_checked_at")
    private LocalDateTime lastCheckedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (verificationStatus == null) {
            verificationStatus = VerificationStatus.PENDING_REVIEW;
        }
        if (monitoringEnabled == null) {
            monitoringEnabled = true;
        }
        if (aiDisclaimer == null) {
            aiDisclaimer = "AI recommendation only — requires human officer verification.";
        }
    }
}
