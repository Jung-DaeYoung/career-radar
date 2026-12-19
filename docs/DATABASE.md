# DATABASE — Career Radar

MySQL 8.x, InnoDB, `utf8mb4`. 스키마 관리: **Flyway** (`src/main/resources/db/migration`). JPA `ddl-auto=validate`.

## 원칙

- **사용자 소유 데이터**는 모두 `user_id` FK를 가지며, 모든 조회는 `user_id = 인증 사용자`로 제한한다 (Repository 메서드 시그니처에 `userId` 강제).
- **공용 데이터**(`job_sources`, `job_posts`, `job_post_skills`, `crawl_runs`)는 사용자와 무관.
- 예외: API가 없는 사이트(원티드·점핏·잡코리아)의 공고는 사용자가 URL과 최소 정보를 직접 저장한다. 이 행은 `job_posts.owner_user_id`가 채워지고 `source=LINK_ONLY`이며 **본인에게만 보인다**. 서버는 그 URL을 요청하지 않는다 (JOB_SOURCE_RESEARCH 참고).
- 사용자 삭제 시 소유 데이터는 `ON DELETE CASCADE`로 함께 삭제 → 계정 삭제 = 개인정보 완전 삭제.
- 초기 버전은 단순함을 위해 리스트형 항목(학력·프로젝트 등)을 별도 테이블로 두되, 다중 값 필드(예: 희망 지역 목록)는 `JSON` 컬럼으로 저장한다. 검색 대상이 되면 그때 테이블로 분리.

## ERD

```mermaid
erDiagram
    users ||--|| user_profiles : has
    users ||--o{ educations : has
    users ||--o{ profile_skills : has
    users ||--o{ projects : has
    users ||--o{ experiences : has
    users ||--o{ certifications : has
    users ||--o{ job_matches : receives
    users ||--o{ bookmarks : saves
    users ||--o{ applications : tracks
    applications ||--o{ application_status_history : logs
    job_sources ||--o{ job_posts : provides
    job_sources ||--o{ crawl_runs : records
    job_posts ||--o{ job_post_skills : requires
    job_posts ||--o{ job_matches : scored_in
    job_posts ||--o{ bookmarks : bookmarked
    job_posts ||--o{ applications : applied

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar name
        varchar role
        boolean ai_consent
        datetime ai_consent_at
        datetime created_at
    }
    user_profiles {
        bigint user_id PK,FK
        varchar phone "nullable"
        varchar region
        json desired_jobs
        json desired_industries
        json desired_regions
        int desired_salary_min "만원"
        json employment_types
        json company_sizes
        json preferred_company_types
        varchar career_level "NEW|EXPERIENCED|ANY"
        datetime updated_at
    }
    educations {
        bigint id PK
        bigint user_id FK
        varchar school
        varchar major
        int grade "1-6"
        date graduation_date
        varchar status "ENROLLED|LEAVE|EXPECTED|GRADUATED"
        decimal gpa
        decimal gpa_scale
    }
    profile_skills {
        bigint id PK
        bigint user_id FK
        varchar name_normalized
        varchar display_name
        varchar category "LANGUAGE|FRAMEWORK|DATABASE|CLOUD|TOOL|ETC"
        int proficiency "1-5"
        varchar experience_note
    }
    projects {
        bigint id PK
        bigint user_id FK
        varchar name
        text description
        date start_date
        date end_date
        json tech_stack
        varchar role
        text features
        text problem_solving
        text achievements
        varchar github_url
        varchar deploy_url
    }
    experiences {
        bigint id PK
        bigint user_id FK
        varchar type "WORK|INTERN|ACTIVITY|CONTEST|PART_TIME|ETC"
        varchar title
        varchar organization
        date start_date
        date end_date
        text description
    }
    certifications {
        bigint id PK
        bigint user_id FK
        varchar type "CERT|LANGUAGE"
        varchar name
        varchar score "어학 점수"
        date acquired_date
    }
    job_sources {
        bigint id PK
        varchar code UK "SARAMIN|WORK24|ROCKETPUNCH|LINK_ONLY|MOCK"
        varchar name
        varchar access_type "API|PUBLIC_DATA|LINK_ONLY|MOCK"
        datetime last_success_at "다음 증분 수집 기준" 
    }
    job_posts {
        bigint id PK
        bigint source_id FK
        varchar external_id
        varchar url
        varchar company_name
        varchar title
        varchar job_category
        varchar employment_type
        varchar career_requirement
        int career_min_years
        varchar education_requirement
        varchar region
        varchar salary_text
        longtext body
        date posted_at
        date deadline_at "null=상시"
        datetime collected_at
        datetime last_checked_at
        varchar status "OPEN|CLOSED"
        char content_hash "변경 감지"
        varchar dedup_key "회사+제목 정규화 해시"
        bigint duplicate_of_id FK "nullable, 동일 공고 다른 출처"
        json ai_requirements "LLM 추출 결과 캐시"
        bigint owner_user_id FK "nullable, 사용자 수동 저장 링크"
    }
    job_post_skills {
        bigint job_post_id PK,FK
        varchar name_normalized PK
        varchar kind PK "KEYWORD|REQUIRED|PREFERRED"
    }
    crawl_runs {
        bigint id PK
        bigint source_id FK
        varchar trigger_type "MANUAL|SCHEDULED"
        datetime started_at
        datetime finished_at
        varchar result "SUCCESS|PARTIAL|FAILED|SKIPPED"
        int fetched_count
        int created_count
        int updated_count
        int api_calls "일일 한도 계산"
        int attempts
        varchar error_message
    }
    job_matches {
        bigint id PK
        bigint user_id FK
        bigint job_post_id FK
        char input_hash "근거 프롬프트 sha1 — 입력이 같으면 재사용"
        json ai_explanation
        datetime created_at
    }
    llm_calls {
        bigint id PK
        varchar purpose "EXTRACT|EXPLAIN"
        datetime called_at
        boolean success
        int input_tokens
        int output_tokens
        int latency_ms
    }
    bookmarks {
        bigint user_id PK,FK
        bigint job_post_id PK,FK
        datetime created_at
    }
    applications {
        bigint id PK
        bigint user_id FK
        bigint job_post_id FK
        varchar status
        date applied_at
        datetime interview_at
        text memo
        text next_action
        datetime updated_at
    }
    application_status_history {
        bigint id PK
        bigint application_id FK
        varchar from_status
        varchar to_status
        datetime changed_at
    }
```

## 테이블 역할 요약

| 테이블 | 역할 | 소유 |
|---|---|---|
| users | 계정, 이름, BCrypt 해시, AI 외부 전송 동의 여부 | 사용자 |
| user_profiles | 기본 정보 + 희망 조건 (1:1, 첫 저장 시 생성). 이름은 users에 있음 | 사용자 |
| educations / profile_skills / projects / experiences / certifications | 프로필 리스트 항목. 어학은 `certifications.type=LANGUAGE`로 통합. `profile_skills`는 `UNIQUE(user_id, name_normalized)` | 사용자 |
| job_sources | 플랫폼 메타. 연결 상태(NOT_CONFIGURED/OK/ERROR)는 저장하지 않고 Adapter 설정과 최근 crawl_run으로 계산 | 공용 |
| job_posts | 통합 공고 (`owner_user_id` 있으면 사용자 수동 저장 링크) | 공용 / 사용자 |
| job_post_skills | 공고 기술. `KEYWORD`=소스 제공 키워드(사람인 `keyword`), `REQUIRED/PREFERRED`=Phase 4 LLM 추출 | 공용 |
| crawl_runs | 수집 실행 기록 (성공/실패/건수/재시도) | 공용 |
| job_matches | AI 추천 근거 캐시 (점수는 저장하지 않고 요청마다 규칙으로 계산) | 사용자 |
| llm_calls | LLM 호출 기록 (일일 상한·비용 추적, 본문 미저장) | 공용 |
| bookmarks | 관심 공고 | 사용자 |
| applications | 지원 현황 (공고당 1건) | 사용자 |
| application_status_history | 상태 변경 이력 | 사용자 |

> `interest companies`(관심 기업)는 초기엔 관심 공고의 회사명 집계로 대체한다. 기업 단위 관리가 필요해지면 `companies` 테이블 추가.
> 이력서 파일(Phase 6)은 `resume_files` 테이블 + 로컬 디스크 저장으로 추가 예정.

## 제약 및 인덱스

| 대상 | 제약/인덱스 | 목적 |
|---|---|---|
| users | `UNIQUE(email)` | 로그인 |
| job_posts | `UNIQUE(source_id, external_id)` | 출처별 공고 유일성 → upsert 기준 |
| job_posts | `INDEX(dedup_key)` | 중복 후보 탐색 |
| job_posts | `INDEX(status, deadline_at)` | 마감 임박/활성 공고 |
| job_posts | `INDEX(collected_at)` | 신규 수집 공고 |
| job_posts | `INDEX(owner_user_id)`, FK `ON DELETE CASCADE` | 수동 저장 링크 접근 제어·삭제 |
| job_post_skills | `INDEX(name_normalized)` | 기술 스택 검색 |
| job_matches | `UNIQUE(user_id, job_post_id)` | 공고당 근거 1건 |
| llm_calls | `INDEX(called_at)` | 오늘 호출 수 |
| applications | `UNIQUE(user_id, job_post_id)`, `INDEX(user_id, status)` | 지원 현황 |
| crawl_runs | `INDEX(source_id, started_at DESC)` | 마지막 수집 시간 |
| 사용자 소유 FK | `ON DELETE CASCADE` | 계정 삭제 |

## 중복 공고 처리

1. 같은 출처 재수집: `(source_id, external_id)` upsert. `content_hash` 바뀌면 업데이트, `last_checked_at` 갱신.
2. 다른 출처의 동일 공고: `dedup_key = sha1(정규화(회사명) + 정규화(제목))`가 같고 **마감일도 같을 때만** `duplicate_of_id`로 연결한다. 행을 병합/삭제하지 않으므로 출처 추적이 유지되고 잘못된 연결은 되돌릴 수 있다.
3. 검색 결과는 `duplicate_of_id IS NULL`인 대표 공고만 표시하고, 상세 화면에서 다른 출처 링크를 함께 보여준다.

## 공고 상태 갱신

- 소스가 마감으로 표시(사람인 `active=0`)하거나 `deadline_at < today` → `CLOSED`. 수집 실행마다 만료 공고를 일괄 `CLOSED` 처리.
- 증분 수집이므로 "응답에 없음"은 마감으로 보지 않는다.
- 마감일이 없으면(상시·채용시·수시) `deadline_at = NULL`, 화면에 "상시·확인 필요".
- 검색은 우선 `LIKE` (개인 규모). 느려지면 `title, company_name`에 ngram FULLTEXT 추가.

## 개인정보

- `phone`은 선택. 로그에 프로필 필드 출력 금지 (DTO `toString` 제외).
- 계정 삭제는 즉시 hard delete (CASCADE).
