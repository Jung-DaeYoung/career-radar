-- AI explanation cache per user+posting. Scores are computed live (rule-based, cheap); only the LLM output is stored.
CREATE TABLE job_matches (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    job_post_id    BIGINT       NOT NULL,
    input_hash     CHAR(40)     NOT NULL COMMENT 'sha1 of the prompt: same inputs -> reuse, no new call',
    ai_explanation JSON         NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    CONSTRAINT uk_job_matches_user_job UNIQUE (user_id, job_post_id),
    CONSTRAINT fk_job_matches_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_job_matches_job FOREIGN KEY (job_post_id) REFERENCES job_posts (id) ON DELETE CASCADE
);

-- One row per LLM call, for the daily cap and cost tracking. Never stores prompt or response text.
CREATE TABLE llm_calls (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    purpose       VARCHAR(20) NOT NULL COMMENT 'EXTRACT|EXPLAIN',
    called_at     DATETIME(6) NOT NULL,
    success       BOOLEAN     NOT NULL,
    input_tokens  INT         NULL,
    output_tokens INT         NULL,
    latency_ms    INT         NOT NULL,
    INDEX idx_llm_calls_called_at (called_at)
);
