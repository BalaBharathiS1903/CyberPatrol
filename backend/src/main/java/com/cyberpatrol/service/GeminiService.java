package com.cyberpatrol.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiService {

    @Qualifier("geminiWebClient")
    private final WebClient geminiWebClient;

    private final ObjectMapper objectMapper;

    @Value("${cyberpatrol.gemini.api-key:}")
    private String apiKey;

    @Value("${cyberpatrol.gemini.model:gemini-2.0-flash}")
    private String model;

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Calls Gemini generateContent API and returns the raw text response.
     * Returns null if API key is not configured or request fails.
     */
    public String generateText(String prompt) {
        if (!isConfigured()) {
            log.debug("Gemini API key not configured; skipping LLM call.");
            return null;
        }
        try {
            Map<String, Object> body = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", prompt)))
                    ),
                    "generationConfig", Map.of(
                            "temperature", 0.2,
                            "maxOutputTokens", 1024
                    )
            );

            String responseJson = geminiWebClient.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("X-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (responseJson == null) return null;
            JsonNode root = objectMapper.readTree(responseJson);
            JsonNode textNode = root.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text");
            return textNode.isMissingNode() ? null : textNode.asText();
        } catch (Exception e) {
            log.warn("Gemini API call failed: {}", e.getMessage());
            return null;
        }
    }
}
