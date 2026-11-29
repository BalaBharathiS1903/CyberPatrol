package com.cyberpatrol.service;

import com.cyberpatrol.model.Complaint;
import com.cyberpatrol.model.CyberIndicator;
import com.cyberpatrol.model.CyberIndicator.ExtractionSource;
import com.cyberpatrol.model.CyberIndicator.IndicatorType;
import com.cyberpatrol.repository.CyberIndicatorRepository;
import com.cyberpatrol.util.RegexExtractor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IndicatorExtractionService {

    private final CyberIndicatorRepository indicatorRepository;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    @Transactional
    public List<CyberIndicator> extractIndicators(Complaint complaint) {
        List<CyberIndicator> created = new ArrayList<>();
        String combinedText = buildCombinedText(complaint);
        if (combinedText.isBlank()) {
            return created;
        }

        // 1. Direct Regex extraction
        RegexExtractor.extractUrls(combinedText)
                .forEach(u -> saveIfNew(complaint, IndicatorType.URL, u, ExtractionSource.REGEX, combinedText, created));
        RegexExtractor.extractDomains(combinedText)
                .forEach(d -> saveIfNew(complaint, IndicatorType.DOMAIN, d, ExtractionSource.REGEX, combinedText, created));
        RegexExtractor.extractPhones(combinedText)
                .forEach(p -> saveIfNew(complaint, IndicatorType.PHONE, p, ExtractionSource.REGEX, combinedText, created));
        RegexExtractor.extractUpiIds(combinedText)
                .forEach(upi -> saveIfNew(complaint, IndicatorType.UPI_ID, upi, ExtractionSource.REGEX, combinedText, created));
        RegexExtractor.extractEmails(combinedText)
                .forEach(em -> saveIfNew(complaint, IndicatorType.EMAIL, em, ExtractionSource.REGEX, combinedText, created));
        RegexExtractor.extractSocialHandles(combinedText)
                .forEach(h -> saveIfNew(complaint, IndicatorType.SOCIAL_HANDLE, h, ExtractionSource.REGEX, combinedText, created));

        // 2. Jsoup HTML-aware extraction (in case narrative contains HTML anchors/tags)
        if (combinedText.contains("<") && combinedText.contains(">")) {
            Document doc = Jsoup.parse(combinedText);
            for (Element link : doc.select("a[href]")) {
                String href = link.attr("abs:href");
                if (href.isBlank()) href = link.attr("href");
                if (!href.isBlank()) {
                    saveIfNew(complaint, IndicatorType.URL, href, ExtractionSource.JSOUP, link.text(), created);
                }
            }
            String plainText = doc.text();
            RegexExtractor.extractUrls(plainText)
                    .forEach(u -> saveIfNew(complaint, IndicatorType.URL, u, ExtractionSource.JSOUP, plainText, created));
        }

        // 3. Gemini LLM-based extraction for obfuscated or complex text
        if (geminiService.isConfigured() && complaint.getCrimeAdditionalInfo() != null
                && complaint.getCrimeAdditionalInfo().length() > 30) {
            extractWithGemini(complaint, created);
        }

        return created;
    }

    private void extractWithGemini(Complaint complaint, List<CyberIndicator> created) {
        String prompt = """
                Extract all cybercrime indicators from the following complaint narrative.
                Return ONLY valid JSON with keys: urls (array), domains (array), phones (array), upiIds (array), emails (array), socialHandles (array).
                Normalize obfuscated URLs like 'hxxp' or '[.]' if present.
                Narrative:
                """ + complaint.getCrimeAdditionalInfo();

        String raw = geminiService.generateText(prompt);
        if (raw == null || raw.isBlank()) return;

        try {
            String json = raw.replaceAll("(?s)^```json\\s*|```$", "").trim();
            JsonNode root = objectMapper.readTree(json);
            saveArray(root.path("urls"), complaint, IndicatorType.URL, created);
            saveArray(root.path("domains"), complaint, IndicatorType.DOMAIN, created);
            saveArray(root.path("phones"), complaint, IndicatorType.PHONE, created);
            saveArray(root.path("upiIds"), complaint, IndicatorType.UPI_ID, created);
            saveArray(root.path("emails"), complaint, IndicatorType.EMAIL, created);
            saveArray(root.path("socialHandles"), complaint, IndicatorType.SOCIAL_HANDLE, created);
        } catch (Exception e) {
            log.debug("Could not parse Gemini indicator JSON: {}", e.getMessage());
        }
    }

    private void saveArray(JsonNode arrayNode, Complaint complaint, IndicatorType type, List<CyberIndicator> created) {
        if (!arrayNode.isArray()) return;
        for (JsonNode item : arrayNode) {
            String val = item.asText("").trim();
            if (!val.isBlank()) {
                saveIfNew(complaint, type, val, ExtractionSource.GEMINI, "Extracted by Gemini LLM", created);
            }
        }
    }

    private void saveIfNew(Complaint complaint, IndicatorType type, String value,
                           ExtractionSource source, String context, List<CyberIndicator> created) {
        if (value == null || value.isBlank()) return;
        String trimmed = value.trim();
        if (trimmed.length() > 512) {
            trimmed = trimmed.substring(0, 512);
        }
        if (indicatorRepository.existsByComplaintIdAndIndicatorTypeAndIndicatorValue(complaint.getId(), type, trimmed)) {
            return;
        }
        String normalizedDomain = (type == IndicatorType.URL || type == IndicatorType.DOMAIN)
                ? RegexExtractor.extractDomainFromUrl(trimmed)
                : null;
        if (normalizedDomain != null && normalizedDomain.length() > 255) {
            normalizedDomain = normalizedDomain.substring(0, 255);
        }

        String snippet = context == null ? null : context.substring(0, Math.min(context.length(), 450));

        CyberIndicator indicator = CyberIndicator.builder()
                .complaint(complaint)
                .indicatorType(type)
                .indicatorValue(trimmed)
                .normalizedDomain(normalizedDomain)
                .extractionSource(source)
                .contextSnippet(snippet)
                .build();
        created.add(indicatorRepository.save(indicator));
    }

    private String buildCombinedText(Complaint c) {
        StringBuilder sb = new StringBuilder();
        if (c.getSuspectUrl() != null) sb.append(c.getSuspectUrl()).append(" ");
        if (c.getSuspectMobile() != null) sb.append(c.getSuspectMobile()).append(" ");
        if (c.getCrimeAdditionalInfo() != null) sb.append(c.getCrimeAdditionalInfo());
        return sb.toString().trim();
    }
}
