package com.careerradar.matching;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** Gemini generateContent (v1beta REST). Model and key come from config; nothing is called without a key. */
@Component
public class GeminiLlmClient implements LlmClient {

    private final RestClient http;
    private final String apiKey;
    private final String model;

    @Autowired
    GeminiLlmClient(@Value("${ai.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
                    @Value("${ai.gemini.api-key:}") String apiKey,
                    @Value("${ai.gemini.model:gemini-3.1-flash-lite}") String model) {
        this(RestClient.builder().requestFactory(timeouts()), baseUrl, apiKey, model);
    }

    GeminiLlmClient(RestClient.Builder builder, String baseUrl, String apiKey, String model) {
        this.http = builder.baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.strip();
        this.model = model;
    }

    @Override
    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    @Override
    public Reply generateJson(String prompt) {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("responseMimeType", "application/json", "temperature", 0));
        String error = null;
        for (int attempt = 1; attempt <= 2; attempt++) { // one retry, only for timeouts and 5xx
            try {
                JsonNode root = http.post().uri("/v1beta/models/{model}:generateContent", model)
                        .header("x-goog-api-key", apiKey)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);
                StringBuilder text = new StringBuilder();
                for (JsonNode part : root.path("candidates").path(0).path("content").path("parts")) {
                    text.append(part.path("text").asString(""));
                }
                if (text.isEmpty()) {
                    throw new LlmException("빈 응답 (finishReason=" + root.path("candidates").path(0).path("finishReason").asString("?") + ")", attempt);
                }
                JsonNode usage = root.path("usageMetadata");
                return new Reply(text.toString(), intOrNull(usage.path("promptTokenCount")), intOrNull(usage.path("candidatesTokenCount")), attempt);
            } catch (HttpClientErrorException e) {
                // 4xx (bad key, quota, bad request) will not get better by retrying
                throw new LlmException("Gemini 호출 실패: HTTP " + e.getStatusCode().value(), attempt);
            } catch (RestClientException e) {
                // the key travels in a header, never in the URL, so the message is safe to keep
                error = "Gemini 호출 실패: " + e.getClass().getSimpleName();
            }
        }
        throw new LlmException(error, 2);
    }

    private static JdkClientHttpRequestFactory timeouts() {
        JdkClientHttpRequestFactory rf = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        rf.setReadTimeout(Duration.ofSeconds(10)); // docs/AI_MATCHING.md: 10 s, then one retry
        return rf;
    }

    private static Integer intOrNull(JsonNode n) {
        return n.isNumber() ? n.asInt() : null;
    }
}
