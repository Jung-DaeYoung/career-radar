CREATE TABLE job_sources (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    code            VARCHAR(30)  NOT NULL,
    name            VARCHAR(50)  NOT NULL,
    access_type     VARCHAR(20)  NOT NULL COMMENT 'API|PUBLIC_DATA|LINK_ONLY|MOCK',
    last_success_at DATETIME(6)  NULL,
    CONSTRAINT uk_job_sources_code UNIQUE (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

INSERT INTO job_sources (code, name, access_type) VALUES ('LINK_ONLY', '직접 저장', 'LINK_ONLY');

CREATE TABLE job_posts (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_id             BIGINT        NOT NULL,
    external_id           VARCHAR(100)  NULL COMMENT 'null for user-saved links',
    owner_user_id         BIGINT        NULL COMMENT 'set only for user-saved links; visible to that user only',
    url                   VARCHAR(1000) NOT NULL,
    company_name          VARCHAR(200)  NOT NULL,
    title                 VARCHAR(300)  NOT NULL,
    job_category          VARCHAR(300)  NULL,
    employment_type       VARCHAR(100)  NULL,
    career_requirement    VARCHAR(100)  NULL,
    career_min_years      INT           NULL,
    education_requirement VARCHAR(100)  NULL,
    region                VARCHAR(300)  NULL,
    salary_text           VARCHAR(200)  NULL,
    body                  LONGTEXT      NULL,
    posted_at             DATE          NULL,
    deadline_at           DATE          NULL COMMENT 'null = 상시/채용시/확인 필요',
    collected_at          DATETIME(6)   NOT NULL,
    last_checked_at       DATETIME(6)   NOT NULL,
    status                VARCHAR(20)   NOT NULL COMMENT 'OPEN|CLOSED',
    content_hash          CHAR(40)      NOT NULL,
    dedup_key             CHAR(40)      NOT NULL,
    duplicate_of_id       BIGINT        NULL,
    ai_requirements       JSON          NULL,
    CONSTRAINT uk_job_posts_source_external UNIQUE (source_id, external_id),
    CONSTRAINT fk_job_posts_source FOREIGN KEY (source_id) REFERENCES job_sources (id),
    CONSTRAINT fk_job_posts_owner FOREIGN KEY (owner_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_job_posts_duplicate FOREIGN KEY (duplicate_of_id) REFERENCES job_posts (id) ON DELETE SET NULL,
    INDEX idx_job_posts_dedup (dedup_key),
    INDEX idx_job_posts_status_deadline (status, deadline_at),
    INDEX idx_job_posts_collected (collected_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE job_post_skills (
    job_post_id     BIGINT       NOT NULL,
    name_normalized VARCHAR(100) NOT NULL,
    kind            VARCHAR(20)  NOT NULL COMMENT 'KEYWORD (source-provided) | REQUIRED | PREFERRED (Phase 4)',
    PRIMARY KEY (job_post_id, name_normalized, kind),
    CONSTRAINT fk_job_post_skills_post FOREIGN KEY (job_post_id) REFERENCES job_posts (id) ON DELETE CASCADE,
    INDEX idx_job_post_skills_name (name_normalized)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE crawl_runs (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_id     BIGINT        NOT NULL,
    trigger_type  VARCHAR(20)   NOT NULL COMMENT 'MANUAL|SCHEDULED',
    started_at    DATETIME(6)   NOT NULL,
    finished_at   DATETIME(6)   NULL,
    result        VARCHAR(20)   NOT NULL COMMENT 'SUCCESS|PARTIAL|FAILED|SKIPPED',
    fetched_count INT           NOT NULL DEFAULT 0,
    created_count INT           NOT NULL DEFAULT 0,
    updated_count INT           NOT NULL DEFAULT 0,
    api_calls     INT           NOT NULL DEFAULT 0 COMMENT 'summed per day for the daily quota',
    attempts      INT           NOT NULL DEFAULT 1,
    error_message VARCHAR(1000) NULL,
    CONSTRAINT fk_crawl_runs_source FOREIGN KEY (source_id) REFERENCES job_sources (id),
    INDEX idx_crawl_runs_source_started (source_id, started_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
