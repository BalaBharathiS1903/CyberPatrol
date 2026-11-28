package com.cyberpatrol.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_analysis")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "website_profile_id", nullable = false)
    private WebsiteProfile websiteProfile;

    @Column(name = "upi_detected")
    private Boolean upiDetected;

    @Column(name = "qr_detected")
    private Boolean qrDetected;

    @Column(name = "gateway_detected")
    private Boolean gatewayDetected;

    @Column(name = "crypto_detected")
    private Boolean cryptoDetected;

    @Column(name = "gift_card_detected")
    private Boolean giftCardDetected;

    @Column(name = "detected_upi_ids", length = 1000)
    private String detectedUpiIds;

    @Column(name = "detected_gateways", length = 500)
    private String detectedGateways;

    @Column(name = "red_flags_triggered", length = 2000)
    private String redFlagsTriggered;

    @Column(name = "red_flag_count")
    private Integer redFlagCount;

    @Column(name = "payment_risk_score")
    private Double paymentRiskScore;

    @Column(name = "analyzed_at", nullable = false)
    private LocalDateTime analyzedAt;

    @PrePersist
    protected void onCreate() {
        if (analyzedAt == null) {
            analyzedAt = LocalDateTime.now();
        }
    }
}
