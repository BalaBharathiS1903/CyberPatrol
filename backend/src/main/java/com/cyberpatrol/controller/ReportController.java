package com.cyberpatrol.controller;

import com.cyberpatrol.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/report/generate/{id}")
    public ResponseEntity<byte[]> generatePdfReport(@PathVariable Long id) throws Exception {
        byte[] pdf = reportService.generateInvestigationPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cyberpatrol_report_" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/notice/generate/{id}")
    public ResponseEntity<byte[]> generateNotice79_3b(@PathVariable Long id) throws Exception {
        byte[] docx = reportService.generateNotice79_3b(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=notice_79_3b_" + id + ".docx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(docx);
    }

    @GetMapping("/notice/generate/{id}/pdf")
    public ResponseEntity<byte[]> generateNotice79_3bPdf(@PathVariable Long id) throws Exception {
        byte[] pdf = reportService.generateNotice79_3bPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=notice_79_3b_" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/report/export/csv")
    public ResponseEntity<byte[]> exportCsv() throws Exception {
        byte[] csv = reportService.exportIntelligenceCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cyberpatrol_intelligence.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/report/export/xlsx")
    public ResponseEntity<byte[]> exportXlsx() throws Exception {
        byte[] xlsx = reportService.exportIntelligenceExcel();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cyberpatrol_intelligence.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(xlsx);
    }
}
