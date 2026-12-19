package com.careerradar.matching;

/** The only seam for language models. Implementations never log prompt or response text. */
public interface LlmClient {

    boolean isConfigured();

    /** Returns the model's JSON text. Throws {@link LlmException} on any failure. */
    Reply generateJson(String prompt);

    /** attempts = HTTP requests actually sent (retries included), so the daily cap counts every one. */
    record Reply(String json, Integer inputTokens, Integer outputTokens, int attempts) {}

    class LlmException extends RuntimeException {
        private final int attempts;
        public LlmException(String message, int attempts) { super(message); this.attempts = attempts; }
        public int attempts() { return attempts; }
    }
}
