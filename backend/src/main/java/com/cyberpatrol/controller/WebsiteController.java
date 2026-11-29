package com.cyberpatrol.controller;

import com.cyberpatrol.dto.WebsiteProfileResponse;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.WebsiteProfileRepository;
import com.cyberpatrol.service.WebsiteAnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@RestController
@RequestMapping("/api/website")
@RequiredArgsConstructor
public class WebsiteController {

    private final WebsiteAnalysisService analysisService;
    private final WebsiteProfileRepository profileRepository;

    @PostMapping("/analyze/{id}")
    public ResponseEntity<WebsiteProfileResponse> analyzeIndicator(@PathVariable Long id) {
        return ResponseEntity.ok(analysisService.analyzeIndicator(id));
    }

    @GetMapping("/profile/{id}")
    public ResponseEntity<WebsiteProfileResponse> getProfile(@PathVariable Long id) {
        return ResponseEntity.ok(analysisService.getProfile(id));
    }

    @GetMapping("/profiles")
    public ResponseEntity<List<WebsiteProfile>> listProfiles() {
        return ResponseEntity.ok(profileRepository.findAll());
    }

    @GetMapping("/screenshot/{id}")
    public ResponseEntity<Resource> getScreenshot(@PathVariable Long id) {
        WebsiteProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("WebsiteProfile not found: " + id));
        if (profile.getScreenshotData() != null && profile.getScreenshotData().length > 0) {
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .body(new ByteArrayResource(profile.getScreenshotData()));
        }
        if (profile.getScreenshotPath() == null) {
            return ResponseEntity.notFound().build();
        }
        Path path = Paths.get(profile.getScreenshotPath());
        if (!Files.exists(path)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(new FileSystemResource(path));
    }
}
