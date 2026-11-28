package com.cyberpatrol.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "blacklist_records", indexes = {
        @Index(name = "idx_blacklist_indicator", columnList = "indicator_value")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlacklistRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "indicator_value", nullable = false, length = 512)
    private String indicatorValue;

    @Column(name = "domain", length = 255)
    private String domain;

    @Column(name = "source", nullable = false, length = 50)
    private String source; // INTERNAL, PHISHTANK, OPENPHISH

    @Column(name = "status", nullable = false, length = 30)
    private String status; // BLACKLISTED, REPORTED, BENIGN

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "added_by", length = 150)
    private String addedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
