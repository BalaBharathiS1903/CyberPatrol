package com.cyberpatrol.dto;

import com.cyberpatrol.model.WebsiteProfile;
import lombok.Data;

import java.util.List;

@Data
public class VerificationRequest {
    private WebsiteProfile.VerificationStatus verificationStatus;
    private String officerClassification;
    private List<String> confirmedRedFlags;
    private List<String> rejectedRedFlags;
    private String officerRemarks;
    private String evidenceReference;
    private String verifiedBy;
}
