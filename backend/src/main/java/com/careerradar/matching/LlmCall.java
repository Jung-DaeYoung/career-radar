package com.careerradar.matching;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "llm_calls")
public class LlmCall {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String purpose;
    private LocalDateTime calledAt;
    private boolean success;
    private Integer inputTokens;
    private Integer outputTokens;
    private int latencyMs;

    protected LlmCall() {}

    LlmCall(String purpose, boolean success, Integer inputTokens, Integer outputTokens, int latencyMs) {
        this.purpose = purpose;
        this.calledAt = LocalDateTime.now();
        this.success = success;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.latencyMs = latencyMs;
    }
}
