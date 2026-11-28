package com.cyberpatrol.controller;

import com.cyberpatrol.model.Complaint;
import com.cyberpatrol.repository.ComplaintRepository;
import com.cyberpatrol.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ingest")
@RequiredArgsConstructor
public class IngestionController {

    private final IngestionService ingestionService;
    private final ComplaintRepository complaintRepository;

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file) throws Exception {
        List<Complaint> ingested = ingestionService.ingestFile(file);
        return ResponseEntity.ok(Map.of(
                "message", "Ingestion completed successfully",
                "ingestedCount", ingested.size(),
                "complaints", ingested
        ));
    }

    @GetMapping("/complaints")
    public ResponseEntity<List<Complaint>> listComplaints() {
        return ResponseEntity.ok(complaintRepository.findAll());
    }
}
