-- One row per user+posting: INTERESTED is the bookmark, the later statuses track the application.
CREATE TABLE applications (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    job_post_id  BIGINT       NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    applied_at   DATE         NULL,
    interview_at DATETIME(6)  NULL,
    memo         TEXT         NULL,
    next_action  VARCHAR(500) NULL,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    CONSTRAINT uk_applications_user_job UNIQUE (user_id, job_post_id),
    INDEX idx_applications_user_status (user_id, status),
    CONSTRAINT fk_applications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_job FOREIGN KEY (job_post_id) REFERENCES job_posts (id) ON DELETE CASCADE
);

-- Every status change, including the first one (from_status NULL).
CREATE TABLE application_status_history (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT      NOT NULL,
    from_status    VARCHAR(20) NULL,
    to_status      VARCHAR(20) NOT NULL,
    changed_at     DATETIME(6) NOT NULL,
    INDEX idx_history_application (application_id, changed_at),
    CONSTRAINT fk_history_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE
);
