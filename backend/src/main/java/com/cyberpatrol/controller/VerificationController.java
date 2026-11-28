package com.cyberpatrol.controller;

import com.cyberpatrol.dto.VerificationRequest;
import com.cyberpatrol.model.BlacklistRecord;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.model.WebsiteProfile.VerificationStatus;
import com.cyberpatrol.repository.BlacklistRepository;
import com.cyberpatrol.repository.WebsiteProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/verify")
@RequiredArgsConstructor
public class VerificationController {

    private final WebsiteProfileRepository profileRepository;
    private final BlacklistRepository blacklistRepository;

    @PutMapping("/{id}")
    public ResponseEntity<WebsiteProfile> verifyProfile(
            @PathVariable Long id,
            @RequestBody VerificationRequest request) {

        WebsiteProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("WebsiteProfile not found: " + id));

        profile.setVerificationStatus(request.getVerificationStatus());
        profile.setOfficerClassification(request.getOfficerClassification());
        if (request.getConfirmedRedFlags() != null) {
            profile.setConfirmedRedFlags(String.join(", ", request.getConfirmedRedFlags()));
        }
        if (request.getRejectedRedFlags() != null) {
            profile.setRejectedRedFlags(String.join(", ", request.getRejectedRedFlags()));
        }
        profile.setOfficerRemarks(request.getOfficerRemarks());
        profile.setEvidenceReference(request.getEvidenceReference());
        profile.setVerifiedBy(request.getVerifiedBy());
        profile.setVerifiedAt(LocalDateTime.now());

        if (request.getVerificationStatus() == VerificationStatus.BENIGN_FALSE_POSITIVE) {
            profile.setBlacklistStatus(WebsiteProfile.BlacklistStatus.BENIGN);
            blacklistRepository.save(BlacklistRecord.builder()
                    .indicatorValue(profile.getTargetUrl())
                    .domain(profile.getDomain())
                    .source("INTERNAL")
                    .status("BENIGN")
                    .reason(request.getOfficerRemarks())
                    .addedBy(request.getVerifiedBy())
                    .build());
        } else if (request.getVerificationStatus() == VerificationStatus.ACCEPTED
                || request.getVerificationStatus() == VerificationStatus.MODIFIED) {
            blacklistRepository.save(BlacklistRecord.builder()
                    .indicatorValue(profile.getTargetUrl())
                    .domain(profile.getDomain())
                    .source("INTERNAL")
                    .status("BLACKLISTED")
                    .reason(request.getOfficerClassification())
                    .addedBy(request.getVerifiedBy())
                    .build());
        }

        return ResponseEntity.ok(profileRepository.save(profile));
    }
}
