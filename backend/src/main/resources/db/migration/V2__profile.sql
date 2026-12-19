CREATE TABLE user_profiles (
    user_id                 BIGINT       PRIMARY KEY,
    phone                   VARCHAR(30)  NULL,
    region                  VARCHAR(100) NULL,
    desired_jobs            JSON         NOT NULL,
    desired_industries      JSON         NOT NULL,
    desired_regions         JSON         NOT NULL,
    desired_salary_min      INT          NULL COMMENT '만원',
    employment_types        JSON         NOT NULL,
    company_sizes           JSON         NOT NULL,
    preferred_company_types JSON         NOT NULL,
    career_level            VARCHAR(20)  NULL,
    updated_at              DATETIME(6)  NOT NULL,
    CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE educations (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    school          VARCHAR(100) NOT NULL,
    major           VARCHAR(100) NULL,
    grade           INT          NULL,
    graduation_date DATE         NULL,
    status          VARCHAR(20)  NOT NULL,
    gpa             DECIMAL(3,2) NULL,
    gpa_scale       DECIMAL(3,2) NULL,
    CONSTRAINT fk_educations_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE profile_skills (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    name_normalized VARCHAR(100) NOT NULL,
    display_name    VARCHAR(100) NOT NULL,
    category        VARCHAR(20)  NOT NULL,
    proficiency     INT          NOT NULL,
    experience_note VARCHAR(500) NULL,
    CONSTRAINT uk_profile_skills_user_name UNIQUE (user_id, name_normalized),
    CONSTRAINT fk_profile_skills_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE projects (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    name            VARCHAR(100) NOT NULL,
    description     TEXT         NULL,
    start_date      DATE         NULL,
    end_date        DATE         NULL,
    tech_stack      JSON         NOT NULL,
    role            VARCHAR(100) NULL,
    features        TEXT         NULL,
    problem_solving TEXT         NULL,
    achievements    TEXT         NULL,
    github_url      VARCHAR(500) NULL,
    deploy_url      VARCHAR(500) NULL,
    CONSTRAINT fk_projects_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE experiences (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    type         VARCHAR(20)  NOT NULL,
    title        VARCHAR(100) NOT NULL,
    organization VARCHAR(100) NULL,
    start_date   DATE         NULL,
    end_date     DATE         NULL,
    description  TEXT         NULL,
    CONSTRAINT fk_experiences_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE certifications (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    type          VARCHAR(20)  NOT NULL,
    name          VARCHAR(100) NOT NULL,
    score         VARCHAR(30)  NULL,
    acquired_date DATE         NULL,
    CONSTRAINT fk_certifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
