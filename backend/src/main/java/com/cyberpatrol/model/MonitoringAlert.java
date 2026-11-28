package com.cyberpatrol.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "monitoring_alerts", indexes = {
        @Index(name = "idx_alert_profile", columnList = "website_profile_id"),
        @Index(name = "idx_alert_ack", columnList = "acknowledged")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonitoringAlert {

    public enum ChangeType {
        IP_CHANGE, DNS_CHANGE, SSL_CHANGE, BLACKLIST_CHANGE, CONTENT_CHANGE, AVAILABILITY_CHANGE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "website_profile_id", nullable = false)
    private WebsiteProfile websiteProfile;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, length = 40)
    private ChangeType changeType;

    @Column(name = "previous_value", length = 1000)
    private String previousValue;

    @Column(name = "new_value", length = 1000)
    private String newValue;

    @Column(name = "severity", length = 20)
    private String severity;

    @Column(name = "acknowledged", nullable = false)
    private Boolean acknowledged;

    @Column(name = "detected_at", nullable = false)
    private LocalDateTime detectedAt;

    @PrePersist
    protected void onCreate() {
        if (detectedAt == null) {
            detectedAt = LocalDateTime.now();
        }
        if (acknowledged == null) {
            acknowledged = false;
        }
    }
}
