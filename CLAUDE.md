# CLAUDE.md

This file provides guidance to Claude Code when working in this repository.

## Project

Career Radar: personal job-search tool. Collects job posts from **official/allowed sources only**, scores them against the user's profile with rule-based logic, and uses an LLM only to extract requirements and explain recommendations.
Full brief: `career-radar-claude-code-prompt.md`. Design docs: `docs/`. Current phase: see `docs/DEVELOPMENT_ROADMAP.md`.

## Stack

- `backend/` Java 21, Spring Boot 4.2 (Jackson 3: `tools.jackson.*`), Spring Security + JWT (oauth2-resource-server, HS256), Data JPA, Flyway, MySQL 8, Gradle Wrapper
- `frontend/` React 19, Vite, JavaScript, Tailwind, React Router, Axios
- Dev DB: **local MySQL 8.0** (Docker not installed; `docker-compose.yml` is optional)

## Commands (Windows PowerShell)

```powershell
cd backend;  .\gradlew.bat bootRun     # API on :8080
cd backend;  .\gradlew.bat test
cd frontend; npm install; npm run dev  # :5173, proxies /api -> :8080
```

Env vars (never commit; see `.env.example`): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `SARAMIN_API_KEY`, `WORK24_API_KEY`, `ROCKETPUNCH_API_KEY`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `AI_DAILY_LIMIT`, `COLLECT_MOCK_ENABLED`, `COLLECT_CRON`, `SARAMIN_KEYWORDS`. Note: an OS-level env var (e.g. `GEMINI_API_KEY` set in Windows) also reaches the app, even if `.env` lacks it.

## Architecture rules

- Monolith, package-by-feature: `auth / profile / job / job.source / matching / tracking / dashboard / common`. Controller → Service → JPA Repository.
- Only two interfaces for external systems: `JobSourceAdapter` (one impl per platform) and `LlmClient` (`GeminiLlmClient`). No other abstractions without a second implementation.
- User-owned queries always filter by the authenticated `userId`; never accept userId from the request. Other users' resources → 404.
- Score = deterministic rule-based (`matching.weights` in `application.yml`). LLM never sets scores; LLM output must be backed by quotes from the post, else "확인 필요".
- Each adapter runs in its own try/catch and writes a `crawl_runs` row. Unconfigured sources show `NOT_CONFIGURED`, never fake success. Mock data only in `dev` profile with `source=MOCK`.
- Schema changes only via new Flyway migration; never edit an applied one.
- Not in scope until justified: Redis, Kafka, Elasticsearch, microservices, React Query, chart libraries.

## Working rules

1. Check `git status` before any git operation. Don't delete existing data/config.
2. Don't report a feature done without running its tests; report real output.
3. Never claim data was collected unless a real `crawl_runs` SUCCESS exists.
4. No unauthorized crawling, no bypassing login/CAPTCHA/rate limits. Check `docs/JOB_SOURCE_RESEARCH.md` before adding a source.
5. Never hardcode or invent API keys. Tell the user before using anything that costs money.
6. Never log profile fields, tokens, or LLM request bodies.
7. Prefer Windows-runnable commands; don't require WSL2/BIOS changes.
8. No deployment or external system changes unless asked.

## Phase report format

완료한 작업 / 기술적 결정 / 테스트 결과 / 남은 작업 / 사용자 작업 / 다음 단계
