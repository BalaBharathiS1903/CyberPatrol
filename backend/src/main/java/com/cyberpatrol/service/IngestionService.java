package com.cyberpatrol.service;

import com.cyberpatrol.agent.IndicatorAgent;
import com.cyberpatrol.model.Complaint;
import com.cyberpatrol.repository.ComplaintRepository;
import com.opencsv.CSVReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    private final ComplaintRepository complaintRepository;
    private final IndicatorAgent indicatorAgent;

    @Transactional
    public List<Complaint> ingestFile(MultipartFile file) throws Exception {
        String filename = Optional.ofNullable(file.getOriginalFilename()).orElse("upload.csv");
        String lower = filename.toLowerCase(Locale.ROOT);

        List<Map<String, String>> rows;
        if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) {
            rows = parseExcel(file);
        } else if (lower.endsWith(".csv")) {
            rows = parseCsv(file);
        } else {
            throw new IllegalArgumentException("Unsupported file format. Please upload .xlsx or .csv");
        }

        List<Complaint> savedComplaints = new ArrayList<>();
        for (Map<String, String> row : rows) {
            Complaint complaint = mapRowToComplaint(row, filename);
            if (complaint.getAcknowledgementNo() != null
                    && !complaint.getAcknowledgementNo().isBlank()
                    && complaintRepository.existsByAcknowledgementNo(complaint.getAcknowledgementNo())) {
                log.debug("Skipping duplicate complaint acknowledgementNo={}", complaint.getAcknowledgementNo());
                continue;
            }
            Complaint saved = complaintRepository.save(complaint);
            indicatorAgent.extractAndSave(saved);
            savedComplaints.add(saved);
        }
        log.info("Ingested {} complaints from {}", savedComplaints.size(), filename);
        return savedComplaints;
    }

    private List<Map<String, String>> parseCsv(MultipartFile file) throws Exception {
        List<Map<String, String>> rows = new ArrayList<>();
        try (CSVReader reader = new CSVReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String[] rawHeaders = reader.readNext();
            if (rawHeaders == null || rawHeaders.length == 0) {
                return rows;
            }
            List<String> headers = new ArrayList<>(rawHeaders.length);
            for (int i = 0; i < rawHeaders.length; i++) {
                String h = rawHeaders[i];
                if (i == 0 && h != null && h.startsWith("\uFEFF")) {
                    h = h.substring(1);
                }
                headers.add(normalizeHeader(h));
            }
            String[] values;
            while ((values = reader.readNext()) != null) {
                Map<String, String> rowMap = new LinkedHashMap<>();
                boolean hasValue = false;
                for (int i = 0; i < headers.size(); i++) {
                    String val = (i < values.length && values[i] != null) ? values[i].trim() : "";
                    if (!val.isEmpty()) hasValue = true;
                    rowMap.put(headers.get(i), val);
                }
                if (hasValue) {
                    rows.add(rowMap);
                }
            }
        }
        return rows;
    }

    private List<Map<String, String>> parseExcel(MultipartFile file) throws Exception {
        List<Map<String, String>> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIter = sheet.iterator();
            if (!rowIter.hasNext()) return rows;

            Row headerRow = rowIter.next();
            List<String> headers = new ArrayList<>();
            for (Cell cell : headerRow) {
                headers.add(normalizeHeader(formatter.formatCellValue(cell)));
            }

            while (rowIter.hasNext()) {
                Row dataRow = rowIter.next();
                Map<String, String> rowMap = new LinkedHashMap<>();
                boolean hasValue = false;
                for (int i = 0; i < headers.size(); i++) {
                    Cell cell = dataRow.getCell(i, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                    String val = cell == null ? "" : formatter.formatCellValue(cell).trim();
                    if (!val.isEmpty()) hasValue = true;
                    rowMap.put(headers.get(i), val);
                }
                if (hasValue) {
                    rows.add(rowMap);
                }
            }
        }
        return rows;
    }

    private String normalizeHeader(String header) {
        if (header == null) return "";
        return header.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    private Complaint mapRowToComplaint(Map<String, String> row, String filename) {
        String ackNo = firstNonBlank(row, "acknowledgement_no", "ack_no", "complaint_id", "ncrp_id");
        String state = firstNonBlank(row, "state", "state_name");
        String district = firstNonBlank(row, "district", "district_name");
        String ps = firstNonBlank(row, "police_station", "ps_name");
        String category = firstNonBlank(row, "category", "crime_category");
        String subCategory = firstNonBlank(row, "sub_category", "crime_sub_category");
        String incidentDate = firstNonBlank(row, "incident_date", "date_of_incident");
        String complaintDate = firstNonBlank(row, "complaint_date", "date_of_complaint");
        String suspectUrl = firstNonBlank(row, "suspect_url", "website", "url", "fraud_url");
        String suspectMobile = firstNonBlank(row, "suspect_mobile", "mobile", "phone");
        String addInfo = firstNonBlank(row, "crime_additional_information", "additional_information", "description", "remarks");
        Double fraudAmount = parseDoubleSafe(firstNonBlank(row, "fraud_amount", "amount", "loss_amount"));

        return Complaint.builder()
                .acknowledgementNo(truncate(ackNo, 100))
                .stateName(truncate(state, 100))
                .districtName(truncate(district, 100))
                .policeStation(truncate(ps, 150))
                .category(truncate(category, 150))
                .subCategory(truncate(subCategory, 150))
                .incidentDate(truncate(incidentDate, 60))
                .complaintDate(truncate(complaintDate, 60))
                .suspectUrl(truncate(suspectUrl, 1000))
                .suspectMobile(truncate(suspectMobile, 100))
                .fraudAmount(fraudAmount)
                .crimeAdditionalInfo(addInfo)
                .sourceFilename(truncate(filename, 255))
                .build();
    }

    private String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) return val;
        return val.substring(0, maxLen);
    }

    private String firstNonBlank(Map<String, String> row, String... keys) {
        for (String key : keys) {
            String val = row.get(key);
            if (val != null && !val.isBlank()) {
                return val;
            }
        }
        return null;
    }

    private Double parseDoubleSafe(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Double.parseDouble(raw.replaceAll("[^0-9.]", ""));
        } catch (Exception e) {
            return null;
        }
    }
}
