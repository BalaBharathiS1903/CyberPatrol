package com.cyberpatrol.controller;

import com.cyberpatrol.model.CyberIndicator;
import com.cyberpatrol.repository.CyberIndicatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/indicators")
@RequiredArgsConstructor
public class IndicatorController {

    private final CyberIndicatorRepository indicatorRepository;

    @GetMapping
    public ResponseEntity<List<CyberIndicator>> getAllIndicators() {
        return ResponseEntity.ok(indicatorRepository.findAll());
    }

    @GetMapping("/{complaintId}")
    public ResponseEntity<List<CyberIndicator>> getIndicatorsByComplaint(@PathVariable Long complaintId) {
        return ResponseEntity.ok(indicatorRepository.findByComplaintId(complaintId));
    }
}
