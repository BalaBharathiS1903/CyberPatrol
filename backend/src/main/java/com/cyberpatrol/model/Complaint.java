package com.cyberpatrol.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaints")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "acknowledgement_no", unique = true, length = 100)
    private String acknowledgementNo;

    @Column(name = "state_name", length = 100)
    private String stateName;

    @Column(name = "district_name", length = 100)
    private String districtName;

    @Column(name = "police_station", length = 150)
    private String policeStation;

    @Column(name = "category", length = 150)
    private String category;

    @Column(name = "sub_category", length = 150)
    private String subCategory;

    @Column(name = "incident_date", length = 60)
    private String incidentDate;

    @Column(name = "complaint_date", length = 60)
    private String complaintDate;

    @Column(name = "suspect_url", length = 1000)
    private String suspectUrl;

    @Column(name = "suspect_mobile", length = 100)
    private String suspectMobile;

    @Column(name = "fraud_amount")
    private Double fraudAmount;

    @Lob
    @Column(name = "crime_additional_info", columnDefinition = "LONGTEXT")
    private String crimeAdditionalInfo;

    @Column(name = "source_filename", length = 255)
    private String sourceFilename;

    @Column(name = "ingested_at", nullable = false)
    private LocalDateTime ingestedAt;

    @PrePersist
    protected void onCreate() {
        if (ingestedAt == null) {
            ingestedAt = LocalDateTime.now();
        }
    }
}
