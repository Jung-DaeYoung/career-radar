# ARCHITECTURE — Career Radar

## 한 줄 요약

**모놀리식 Spring Boot API + React SPA + MySQL.** 마이크로서비스·메시지큐·캐시 서버 없음. 외부 연동 두 곳(채용 데이터 소스, LLM)만 인터페이스로 분리한다.

```mermaid
flowchart LR
    U[Browser<br/>React 19 + Vite + Tailwind] -->|REST / JWT| B[Spring Boot 4.2 API<br/>Java 21]
    B --> DB[(MySQL 8)]
    B -->|JobSourceAdapter| S1[사람인 Open API<br/>1순위]
    B -->|JobSourceAdapter| S2[고용24 / 로켓펀치 Open API<br/>승인 시 추가]
    B -->|JobSourceAdapter| S3[MOCK dev 전용]
    U -.->|사용자가 URL 직접 저장| B
    B -->|LlmClient| L[Gemini API]
```

## 디렉터리 구조 (Phase 1에서 생성)

```
career_radar/
├─ backend/            # Spring Boot (Gradle Wrapper)
├─ frontend/           # Vite + React
├─ docs/
├─ docker-compose.yml  # 선택 실행 (MySQL + backend + frontend)
├─ .env.example
├─ README.md
└─ CLAUDE.md
```

## Backend 패키지 (기능 단위)

```
com.careerradar
├─ common      # ApiResponse, GlobalExceptionHandler, BaseTimeEntity
├─ auth        # 회원가입/로그인, JwtProvider, SecurityConfig
├─ profile     # user_profiles, educations, skills, projects, experiences, certifications, 완성도 계산
├─ job         # job_posts 조회·검색
│  └─ source   # JobSourceAdapter + 플랫폼별 구현, CollectService, crawl_runs
├─ matching    # ScoreCalculator(규칙 기반), LlmClient, MatchService
├─ tracking    # bookmarks, applications, status history
└─ dashboard   # 집계 조회
```

계층은 `Controller → Service → Repository(JPA)` 3단. 별도 도메인 계층/포트-어댑터 구조는 쓰지 않는다.

## 핵심 인터페이스 (두 개뿐)

```java
public interface JobSourceAdapter {
    String code();                              // "SARAMIN", "MOCK", ...
    boolean isConfigured();                     // API 키 존재 여부
    int dailyCallLimit();                       // 0 = 제한 없음
    FetchResult fetch(Instant since, int maxCalls); // 예외 대신 결과에 error/retryable/부분 결과
}

public interface LlmClient {
    <T> T generateJson(String prompt, Class<T> schema); // 구조화 JSON 응답
}
```

- `CollectService`는 등록된 모든 Adapter를 **각각 try/catch**로 실행하고 결과를 `crawl_runs`에 기록 → 한 사이트 실패가 다른 사이트에 영향 없음.
- 재시도: 결과가 0건이고 재시도 가능한 오류일 때만 최대 3회(1s/2s 백오프). 별도 라이브러리 없이 루프.
- 호출 제한: Adapter별 최소 호출 간격을 설정값으로 두고 `Thread.sleep` (단일 인스턴스이므로 충분).
- `MockJobAdapter`는 `collect.mock.enabled=true`(`.env`의 `COLLECT_MOCK_ENABLED`)일 때만 Bean 등록, `source=MOCK`으로 저장되어 화면에 "테스트 데이터" 배지. 꺼지면 검색·상세에서 숨김.
- API 키가 없는 Adapter는 `NOT_CONFIGURED` 상태로 표시하고 실행하지 않는다 (성공처럼 보이지 않게).
- `LlmClient` 구현은 `GeminiLlmClient` 하나. 장애 시 `MatchService`는 규칙 점수만 저장하고 `ai_explanation=null` → 검색/저장 기능은 계속 동작.

## HTTP 클라이언트

- 외부 API 호출: Spring의 `RestClient` (Boot 4는 RestClient 자동설정이 별도 모듈이라 Adapter가 `RestClient.builder()`를 직접 생성). 추가 의존성 없음.
- 고용24는 XML 전용 응답 → 해당 Adapter 추가 시 `jackson-dataformat-xml` 1개 추가.
- 일일 호출 한도(사람인 500회/일, 로켓펀치 공고 100건/일)는 `crawl_runs`의 당일 호출 수 합계로 확인 후 초과 시 중단.
- 원티드·점핏·잡코리아: Adapter 없음. 사용자가 URL·제목·회사·마감일을 직접 저장(`POST /jobs/manual`), 서버는 그 URL을 요청하지 않는다.
- Jsoup: 조사 결과 약관상 허용된 HTML 수집 대상이 없어 **도입하지 않는다**. 사람인 API의 HTML 포함 필드 정리가 필요하면 그때 검토.

## 인증

- Spring Security + JWT (Access Token 1개, 만료 2시간). Refresh Token은 개인용 초기 버전에선 생략, 만료 시 재로그인.
- JWT 발급/검증은 별도 라이브러리 없이 `spring-boot-starter-oauth2-resource-server`의 Nimbus 인코더/디코더(HS256). 토큰 `sub` = userId, 컨트롤러는 `@AuthenticationPrincipal Jwt`로 받는다.
- 비밀번호 BCrypt. JWT 서명키·DB 비밀번호·API 키는 전부 환경변수 (`.env`, git 제외).
- 프론트는 토큰을 `localStorage`에 저장, Axios 인터셉터로 헤더 부착, 401 시 로그인 화면.

## Frontend

- React 19 + Vite + JavaScript, Tailwind CSS, React Router, Axios.
- 상태: `AuthContext` 하나. 서버 데이터는 페이지에서 직접 Axios 호출 (React Query 등 미도입).
- 디렉터리: `src/pages/*`, `src/components/*`, `src/api/client.js`.
- 다크 모드: Tailwind `dark:` 클래스 + `prefers-color-scheme` 기본값, 설정 화면에서 토글.

## 스케줄링

- Phase 3은 수동 수집(`POST /api/collect`)만.
- `CollectScheduler`: `@Scheduled(cron = "${collect.cron}", zone = "Asia/Seoul")` 하나 (기본 매일 7·13·19시, `COLLECT_CRON=-`이면 끔). 실행마다 `trigger_type=SCHEDULED` 기록 + 마감 지난 공고 CLOSED 처리. Quartz 등은 도입하지 않는다.

## 로컬 실행 (Windows, Docker 없이)

1. 로컬 MySQL 8.0에 `career_radar`, `career_radar_test` DB와 `radar` 사용자 생성. 루트의 `.env`(git 제외)를 백엔드가 `spring.config.import`로 읽는다
2. `backend\gradlew.bat bootRun` (환경변수는 `.env` → IDE/PowerShell에서 설정)
3. `cd frontend; npm install; npm run dev` (Vite proxy `/api` → `localhost:8080`)

`docker-compose.yml`은 MySQL만 띄운다(로컬 설치 대체용, 선택 사항).

## 의도적으로 제외한 것

| 제외 | 도입 조건 |
|---|---|
| Redis | 다중 인스턴스 또는 캐시 병목 측정 시 |
| Kafka / MQ | 수집 작업이 분 단위 이상 걸려 비동기 큐가 필요할 때 |
| Elasticsearch | MySQL ngram FULLTEXT가 검색 품질/속도에서 부족할 때 |
| Refresh Token | 다중 사용자 공개 시 |
| TypeScript | 프론트 규모가 커져 타입 오류가 반복될 때 |
