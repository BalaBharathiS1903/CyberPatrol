package com.cyberpatrol.service;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.PaymentAnalysis;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.DomainIntelligenceRepository;
import com.cyberpatrol.repository.PaymentAnalysisRepository;
import com.cyberpatrol.repository.WebsiteProfileRepository;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.opencsv.CSVWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final WebsiteProfileRepository profileRepository;
    private final DomainIntelligenceRepository domainIntelRepository;
    private final PaymentAnalysisRepository paymentAnalysisRepository;

    public byte[] generateInvestigationPdf(Long profileId) throws Exception {
        WebsiteProfile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("WebsiteProfile not found: " + profileId));
        DomainIntelligence intel = domainIntelRepository.findByWebsiteProfileId(profileId).orElse(null);
        PaymentAnalysis payment = paymentAnalysisRepository.findByWebsiteProfileId(profileId).orElse(null);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf);

            doc.add(new Paragraph("CYBERPATROL AI — CYBERCRIME INVESTIGATION REPORT").setBold().setFontSize(16));
            doc.add(new Paragraph("Generated Date: " + LocalDate.now()));
            doc.add(new Paragraph("Target URL: " + safe(profile.getTargetUrl())));
            doc.add(new Paragraph("Final Redirect URL: " + safe(profile.getFinalRedirectUrl())));
            doc.add(new Paragraph("Domain: " + safe(profile.getDomain())));
            doc.add(new Paragraph("Capture Status: " + safe(profile.getCaptureStatus())));
            doc.add(new Paragraph("Screenshot SHA-256: " + safe(profile.getScreenshotSha256())));
            doc.add(new Paragraph("Blacklist Status: " + safe(profile.getBlacklistStatus())
                    + " (" + safe(profile.getBlacklistSources()) + ")"));

            doc.add(new Paragraph("\n1. DOMAIN & INFRASTRUCTURE INTELLIGENCE").setBold().setFontSize(12));
            if (intel != null) {
                doc.add(new Paragraph("Registrar: " + safe(intel.getRegistrar())));
                doc.add(new Paragraph("Creation Date: " + safe(intel.getCreationDate())
                        + " | Age (Days): " + safe(intel.getDomainAgeDays())));
                doc.add(new Paragraph("Abuse Email: " + safe(intel.getAbuseEmail())));
                doc.add(new Paragraph("Resolved IP: " + safe(intel.getResolvedIp())
                        + " | ASN: " + safe(intel.getAsn())
                        + " | Hosting: " + safe(intel.getHostingProvider())));
                doc.add(new Paragraph("DNS A: " + safe(intel.getARecords())));
                doc.add(new Paragraph("DNS NS: " + safe(intel.getNsRecords())));
            } else {
                doc.add(new Paragraph("No domain intelligence recorded."));
            }

            doc.add(new Paragraph("\n2. PAYMENT & RED FLAG ANALYSIS").setBold().setFontSize(12));
            if (payment != null) {
                doc.add(new Paragraph("Payment Risk Score: " + safe(payment.getPaymentRiskScore()) + "%"));
                doc.add(new Paragraph("Red Flags Count: " + safe(payment.getRedFlagCount())));
                doc.add(new Paragraph("Triggered Flags: " + safe(payment.getRedFlagsTriggered())));
                doc.add(new Paragraph("Detected UPI IDs: " + safe(payment.getDetectedUpiIds())));
            } else {
                doc.add(new Paragraph("No payment indicators recorded."));
            }

            doc.add(new Paragraph("\n3. RISK SCORING & AI CLASSIFICATION").setBold().setFontSize(12));
            doc.add(new Paragraph("Total Risk Score: " + safe(profile.getTotalRiskScore())
                    + " | Risk Level: " + safe(profile.getRiskLevel())));
            doc.add(new Paragraph("AI Classification: " + safe(profile.getAiClassification())
                    + " (Confidence: " + safe(profile.getAiConfidence()) + ")"));
            doc.add(new Paragraph("AI Explanation: " + safe(profile.getAiExplanation())));
            doc.add(new Paragraph("Disclaimer: " + safe(profile.getAiDisclaimer())));

            doc.add(new Paragraph("\n4. OFFICER VERIFICATION").setBold().setFontSize(12));
            doc.add(new Paragraph("Verification Status: " + safe(profile.getVerificationStatus())));
            doc.add(new Paragraph("Officer Classification: " + safe(profile.getOfficerClassification())));
            doc.add(new Paragraph("Verified By: " + safe(profile.getVerifiedBy())
                    + " at " + safe(profile.getVerifiedAt())));
            doc.add(new Paragraph("Remarks: " + safe(profile.getOfficerRemarks())));

            doc.close();
            return baos.toByteArray();
        }
    }

    public byte[] generateNotice79_3b(Long profileId) throws Exception {
        WebsiteProfile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("WebsiteProfile not found: " + profileId));
        DomainIntelligence intel = domainIntelRepository.findByWebsiteProfileId(profileId).orElse(null);

        Map<String, String> tokens = Map.of(
                "{{DATE}}", LocalDate.now().toString(),
                "{{CASE_ID}}", "CP-" + profile.getId(),
                "{{TARGET_URL}}", safe(profile.getTargetUrl()),
                "{{DOMAIN}}", safe(profile.getDomain()),
                "{{RESOLVED_IP}}", intel != null ? safe(intel.getResolvedIp()) : "N/A",
                "{{REGISTRAR}}", intel != null ? safe(intel.getRegistrar()) : "N/A",
                "{{ABUSE_EMAIL}}", intel != null ? safe(intel.getAbuseEmail()) : "N/A",
                "{{CLASSIFICATION}}", safe(Optional.ofNullable(profile.getOfficerClassification()).orElse(profile.getAiClassification())),
                "{{EVIDENCE_HASH}}", safe(profile.getScreenshotSha256()),
                "{{OFFICER_NAME}}", safe(profile.getVerifiedBy())
        );

        ClassPathResource templateRes = new ClassPathResource("templates/notice_79_3b.docx");
        try (XWPFDocument doc = templateRes.exists()
                ? openDocx(templateRes)
                : createDefaultNoticeDocx();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            for (XWPFParagraph p : doc.getParagraphs()) {
                replaceInParagraph(p, tokens);
            }
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph p : cell.getParagraphs()) {
                            replaceInParagraph(p, tokens);
                        }
                    }
                }
            }
            doc.write(baos);
            return baos.toByteArray();
        }
    }

    public byte[] generateNotice79_3bPdf(Long profileId) throws Exception {
        WebsiteProfile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("WebsiteProfile not found: " + profileId));
        DomainIntelligence intel = domainIntelRepository.findByWebsiteProfileId(profileId).orElse(null);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            document.add(new Paragraph("TAMIL NADU POLICE - CYBER CRIME WING").setBold().setFontSize(14));
            document.add(new Paragraph("NOTICE UNDER SECTION 79(3)(b) OF INFORMATION TECHNOLOGY ACT, 2000").setBold().setFontSize(12));
            document.add(new Paragraph("Date: " + LocalDate.now() + "   |   Case Ref: CP-" + profile.getId()));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("To: Intermediary / Domain Registrar (" + (intel != null ? safe(intel.getRegistrar()) : "N/A")
                    + ") / Abuse Contact (" + (intel != null ? safe(intel.getAbuseEmail()) : "N/A") + ")"));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Whereas information/complaint has been received and verified regarding unlawful cybercrime activity on the following digital resource:"));
            document.add(new Paragraph("Target URL: " + safe(profile.getTargetUrl())));
            document.add(new Paragraph("Domain: " + safe(profile.getDomain())));
            document.add(new Paragraph("Resolved IP: " + (intel != null ? safe(intel.getResolvedIp()) : "N/A")));
            document.add(new Paragraph("Verified Classification: " + safe(Optional.ofNullable(profile.getOfficerClassification()).orElse(profile.getAiClassification()))));
            document.add(new Paragraph("Risk Score / Level: " + safe(profile.getTotalRiskScore()) + " / " + safe(profile.getRiskLevel())));
            document.add(new Paragraph("Evidence SHA-256: " + safe(profile.getScreenshotSha256())));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("You are hereby directed under Section 79(3)(b) of the IT Act, 2000 to expeditiously remove or disable access to the above unlawful resource and preserve associated logs/records."));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Authorized Officer: " + safe(profile.getVerifiedBy())));
            document.add(new Paragraph("Officer Remarks: " + safe(profile.getOfficerRemarks())));

            document.close();
            return baos.toByteArray();
        }
    }

    public byte[] exportIntelligenceCsv() throws Exception {
        List<WebsiteProfile> profiles = profileRepository.findAll();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             CSVWriter writer = new CSVWriter(new OutputStreamWriter(baos, StandardCharsets.UTF_8))) {
            writer.writeNext(new String[]{
                    "ProfileID", "TargetURL", "Domain", "RiskScore", "RiskLevel",
                    "BlacklistStatus", "AIClassification", "VerificationStatus", "ScreenshotSHA256"
            });
            for (WebsiteProfile p : profiles) {
                writer.writeNext(new String[]{
                        safe(p.getId()), safe(p.getTargetUrl()), safe(p.getDomain()),
                        safe(p.getTotalRiskScore()), safe(p.getRiskLevel()),
                        safe(p.getBlacklistStatus()), safe(p.getAiClassification()),
                        safe(p.getVerificationStatus()), safe(p.getScreenshotSha256())
                });
            }
            writer.flush();
            return baos.toByteArray();
        }
    }

    public byte[] exportIntelligenceExcel() throws Exception {
        List<WebsiteProfile> profiles = profileRepository.findAll();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Website Intelligence");
            Row header = sheet.createRow(0);
            String[] cols = {"ProfileID", "TargetURL", "Domain", "RiskScore", "RiskLevel",
                    "BlacklistStatus", "AIClassification", "VerificationStatus", "ScreenshotSHA256"};
            for (int i = 0; i < cols.length; i++) header.createCell(i).setCellValue(cols[i]);

            int rowIdx = 1;
            for (WebsiteProfile p : profiles) {
                Row r = sheet.createRow(rowIdx++);
                r.createCell(0).setCellValue(safe(p.getId()));
                r.createCell(1).setCellValue(safe(p.getTargetUrl()));
                r.createCell(2).setCellValue(safe(p.getDomain()));
                r.createCell(3).setCellValue(safe(p.getTotalRiskScore()));
                r.createCell(4).setCellValue(safe(p.getRiskLevel()));
                r.createCell(5).setCellValue(safe(p.getBlacklistStatus()));
                r.createCell(6).setCellValue(safe(p.getAiClassification()));
                r.createCell(7).setCellValue(safe(p.getVerificationStatus()));
                r.createCell(8).setCellValue(safe(p.getScreenshotSha256()));
            }
            wb.write(baos);
            return baos.toByteArray();
        }
    }

    private XWPFDocument openDocx(ClassPathResource res) throws Exception {
        try (InputStream is = res.getInputStream()) {
            return new XWPFDocument(is);
        }
    }

    private XWPFDocument createDefaultNoticeDocx() {
        XWPFDocument doc = new XWPFDocument();
        XWPFParagraph title = doc.createParagraph();
        XWPFRun tr = title.createRun();
        tr.setBold(true);
        tr.setFontSize(14);
        tr.setText("NOTICE UNDER SECTION 79(3)(b) OF THE INFORMATION TECHNOLOGY ACT, 2000");

        String[] lines = {
                "Date: {{DATE}} | Reference Case ID: {{CASE_ID}}",
                "To: {{REGISTRAR}} ({{ABUSE_EMAIL}})",
                "Subject: Immediate Takedown / Disablement of Access to Unlawful Resource {{TARGET_URL}}",
                "Domain: {{DOMAIN}} | Resolved IP: {{RESOLVED_IP}}",
                "Observed Fraud Classification: {{CLASSIFICATION}}",
                "Digital Evidence SHA-256 Hash: {{EVIDENCE_HASH}}",
                "You are hereby notified under Section 79(3)(b) of the IT Act, 2000 to expeditiously remove/disable access to the above-mentioned unlawful resource.",
                "Authorized Officer: {{OFFICER_NAME}}"
        };
        for (String line : lines) {
            XWPFParagraph p = doc.createParagraph();
            p.createRun().setText(line);
        }
        return doc;
    }

    private void replaceInParagraph(XWPFParagraph p, Map<String, String> tokens) {
        String fullText = p.getText();
        if (fullText == null || fullText.isEmpty()) return;
        String replaced = fullText;
        for (Map.Entry<String, String> e : tokens.entrySet()) {
            replaced = replaced.replace(e.getKey(), e.getValue());
        }
        if (!replaced.equals(fullText)) {
            for (int i = p.getRuns().size() - 1; i >= 0; i--) {
                p.removeRun(i);
            }
            p.createRun().setText(replaced);
        }
    }

    private String safe(Object o) {
        return o == null ? "N/A" : o.toString();
    }
}
