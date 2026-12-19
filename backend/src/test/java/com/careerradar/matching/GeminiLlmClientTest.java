package com.careerradar.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Request/response shape of generateContent; no real API call. */
class GeminiLlmClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final GeminiLlmClient client = new GeminiLlmClient(builder, "https://gemini.test", "test-key", "test-model");

    @Test
    void sendsKeyInHeaderAndReadsText() {
        server.expect(requestTo("https://gemini.test/v1beta/models/test-model:generateContent"))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"a\\":"},{"text":"1}"}]},"finishReason":"STOP"}],
                         "usageMetadata":{"promptTokenCount":12,"candidatesTokenCount":3,"totalTokenCount":15}}""",
                        MediaType.APPLICATION_JSON));

        LlmClient.Reply r = client.generateJson("prompt");

        assertThat(r.json()).isEqualTo("{\"a\":1}");
        assertThat(r.inputTokens()).isEqualTo(12);
        assertThat(r.outputTokens()).isEqualTo(3);
        assertThat(client.isConfigured()).isTrue();
    }

    @Test
    void retriesOnceThenFailsWithoutLeakingTheKey() {
        server.expect(times(2), requestTo("https://gemini.test/v1beta/models/test-model:generateContent")).andRespond(withServerError());
        assertThatThrownBy(() -> client.generateJson("p"))
                .isInstanceOf(LlmClient.LlmException.class)
                .hasMessageNotContaining("test-key");
        server.verify();
    }

    @Test
    void clientErrorsAreNotRetried() {
        server.expect(times(1), requestTo("https://gemini.test/v1beta/models/test-model:generateContent"))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators.withStatus(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS));
        assertThatThrownBy(() -> client.generateJson("p")).isInstanceOf(LlmClient.LlmException.class).hasMessageContaining("429");
        server.verify();
    }

    @Test
    void blankKeyIsNotConfigured() {
        assertThat(new GeminiLlmClient(RestClient.builder(), "https://x", " ", "m").isConfigured()).isFalse();
    }
}
