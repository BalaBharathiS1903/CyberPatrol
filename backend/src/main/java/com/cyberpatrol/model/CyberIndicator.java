package com.cyberpatrol.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cyber_indicators", indexes = {
        @Index(name = "idx_indicator_complaint", columnList = "complaint_id"),
        @Index(name = "idx_indicator_value", columnList = "indicator_value")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CyberIndicator {

    public enum IndicatorType {
        URL, DOMAIN, PHONE, UPI_ID, EMAIL, SOCIAL_HANDLE
    }

    public enum ExtractionSource {
        REGEX, JSOUP, GEMINI, MANUAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @Enumerated(EnumType.STRING)
    @Column(name = "indicator_type", nullable = false, length = 30)
    private IndicatorType indicatorType;

    @Column(name = "indicator_value", nullable = false, length = 512)
    private String indicatorValue;

    @Column(name = "normalized_domain", length = 255)
    private String normalizedDomain;

    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_source", nullable = false, length = 20)
    private ExtractionSource extractionSource;

    @Column(name = "context_snippet", length = 500)
    private String contextSnippet;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
