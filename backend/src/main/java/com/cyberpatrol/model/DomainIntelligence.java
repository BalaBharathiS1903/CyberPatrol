package com.cyberpatrol.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "domain_intelligence")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DomainIntelligence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "website_profile_id", nullable = false)
    private WebsiteProfile websiteProfile;

    @Column(name = "domain_name", nullable = false, length = 255)
    private String domainName;

    @Column(name = "registrar", length = 255)
    private String registrar;

    @Column(name = "creation_date")
    private LocalDate creationDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "domain_age_days")
    private Long domainAgeDays;

    @Column(name = "abuse_email", length = 255)
    private String abuseEmail;

    @Column(name = "whois_privacy_protected")
    private Boolean whoisPrivacyProtected;

    @Column(name = "a_records", length = 1000)
    private String aRecords;

    @Column(name = "mx_records", length = 1000)
    private String mxRecords;

    @Column(name = "ns_records", length = 1000)
    private String nsRecords;

    @Column(name = "resolved_ip", length = 100)
    private String resolvedIp;

    @Column(name = "hosting_provider", length = 255)
    private String hostingProvider;

    @Column(name = "asn", length = 100)
    private String asn;

    @Column(name = "ssl_issuer", length = 255)
    private String sslIssuer;

    @Column(name = "ssl_valid_until")
    private LocalDateTime sslValidUntil;

    @Lob
    @Column(name = "raw_whois", columnDefinition = "LONGTEXT")
    private String rawWhois;

    @Column(name = "collected_at", nullable = false)
    private LocalDateTime collectedAt;

    @PrePersist
    protected void onCreate() {
        if (collectedAt == null) {
            collectedAt = LocalDateTime.now();
        }
    }
}
