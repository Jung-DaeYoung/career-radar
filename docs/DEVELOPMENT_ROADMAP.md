# DEVELOPMENT_ROADMAP — Career Radar

각 Phase는 **완료 기준을 실제로 확인한 뒤** 다음으로 넘어간다. Phase 종료 시 CLAUDE.md의 보고 형식으로 보고.

## Phase 0 — 사전 조사·설계 ✅
문서 일체. 코드 없음.

## Phase 1 — 기반 구축
- `backend/`: Spring Initializr (Web, Security, Data JPA, Validation, MySQL, Flyway), Gradle Wrapper, Java 21, **Spring Boot 4.2.1** (Initializr가 3.x를 더 이상 제공하지 않아 사용자 승인 후 변경)
- `frontend/`: `npm create vite@latest` (React, JS) + Tailwind + React Router + Axios
- `ApiResponse`, `GlobalExceptionHandler`, Flyway V1(users), JWT 회원가입/로그인/`/auth/me`/계정 삭제
- 기본 레이아웃(사이드바, 다크 모드 토글), 로그인/회원가입 화면
- `docker-compose.yml`, `.env.example`

**완료 기준**: 로컬 MySQL에서 `gradlew test` 통과(인증 통합 테스트: 가입→로그인→보호 API 200, 토큰 없이 401), 브라우저에서 가입·로그인·로그아웃 동작.
검수: `security-review`, `code-review`.

## Phase 2 — 사용자 프로필
- Flyway V2: 프로필 관련 6개 테이블
- CRUD API + 화면 (기본 정보/희망 조건, 학력, 기술, 프로젝트, 경험, 자격증·어학), 완성도 계산

**완료 기준**: 사용자 A의 항목을 사용자 B 토큰으로 조회/수정 시 404 테스트, 모든 섹션 화면에서 추가·수정·삭제 확인.

## Phase 3 — 채용정보 수집
- Flyway V3: job_sources, job_posts, job_post_skills, crawl_runs
- `JobSourceAdapter` + **첫 공식 소스 1개**(JOB_SOURCE_RESEARCH 결론의 1순위) + `MockJobAdapter`(dev 전용)
- upsert/중복 연결/마감 처리, 수동 수집 API, 수집 상태 화면, 공고 검색·상세 화면
- API 없는 사이트용 수동 링크 저장 (`POST /jobs/manual`)

**완료 기준**: 실제 API 키로 1회 이상 실제 공고 수집 성공이 `crawl_runs`에 기록됨, 같은 수집 2회 실행 시 중복 행 0, 소스 하나를 강제로 실패시켜도 다른 소스 수집 성공.
**선행 조건(사용자)**: 사람인 Open API 인증키 (12-20 로켓펀치로 바꿨다가 같은 날 사람인으로 되돌림. 로켓펀치 수집기는 보조 소스로 남기며, 키가 없으면 실행되지 않음).

## Phase 4 — AI 추천
- `ScoreCalculator`(단위 테스트로 가중치별 점수 검증), 기술명 정규화
- `GeminiLlmClient`: 요구조건 추출 + 근거 생성, evidence 검증
- job_matches, 추천 화면, AI 동의 설정

**완료 기준**: 동일 입력 → 동일 점수 테스트, LLM 비활성 상태에서도 추천 목록 표시, 실제 공고 1건 근거 생성 확인.
**선행 조건(사용자)**: Gemini API 키 발급, 비용 확인.

## Phase 5 — 취업 관리
- bookmarks, applications(+history), 지원 현황 칸반, 마감 임박, 대시보드 집계

**완료 기준**: 상태 변경 시 history 기록 테스트, 대시보드 모든 위젯 실데이터/빈 상태 표시 확인.

## Phase 6 — 고도화 (필요 시 하나씩)
PDF 이력서 파싱 → 프로필 초안, ~~`@Scheduled` 자동 수집~~ ✅(+ 모바일 탭 정리), 신규 공고 알림, 이력서 개선/면접 질문/로드맵(LLM).

---

## 기술적 위험 & 대응

| 위험 | 영향 | 대응 |
|---|---|---|
| 공식 API 승인 지연·거절 (사람인·고용24·로켓펀치 모두 심사제) | Phase 3 차단 | Phase 0 직후 세 곳 동시 신청, 승인 전엔 Mock으로 개발, 화면엔 `NOT_CONFIGURED` 정직 표시. 전부 거절 시 공공 CSV(ALIO·서울시) 파일 Adapter |
| 낮은 일일 한도 (사람인 500회, 로켓펀치 100건) | 수집량 | 수정일 기준 증분 수집, 로컬 DB 재사용, 당일 호출 수 카운트 |
| 다중 사용자 공개 시 직업안정법 직업정보제공사업 신고 대상 가능성 | 법적 위험 | 초기엔 본인 전용 비공개 유지. 공개 전 관할 고용노동관서 확인 |
| 소스마다 다른 필드 형식 (지역·경력·연봉 코드) | 검색 품질 | Adapter 내부에서 공통 DTO로 변환, 원본 값은 `*_text`로 보존 |
| IT 기술 스택 정보 부족 (공공 데이터는 본문 위주) | 기술 매칭 정확도 | LLM 요구조건 추출(공고당 1회) + 정규화 사전 |
| 기술명 표기 편차 (Spring Boot/스프링부트) | 매칭 누락 | alias 맵, 미등록 기술 로깅 후 주기적 추가 |
| 서로 다른 공고 오병합 | 데이터 신뢰 | 병합하지 않고 링크(`duplicate_of_id`)만, 마감일까지 같을 때만 |
| LLM 환각 | 잘못된 추천 근거 | evidence substring 검증, 점수는 규칙 기반, "확인 필요" 표기 |
| LLM 비용·장애 | 비용/기능 중단 | 공고 단위 캐시, 상위 N만, 일일 상한, 장애 시 규칙 점수만 |
| 약관 변경으로 소스 사용 불가 | 데이터 공백 | 소스 enabled 토글, LINK_ONLY로 전환 |
| Docker 미설치 환경 | 실행 편차 | 로컬 MySQL 기준 문서화, Compose는 선택 |

## 가장 어려운 부분

1. **공고 ↔ 프로필 의미 매칭**: 공고 본문은 비정형이고 소스마다 품질이 다르다. 요구조건 구조화의 정확도가 추천 품질 전체를 좌우한다.
2. **합법적으로 확보 가능한 데이터의 범위**: 민간 대형 플랫폼 대부분은 자동 수집을 허용하지 않으므로, 공공·공식 API만으로 "IT 신입 공고"를 충분히 모을 수 있는지가 서비스 가치의 상한이다.
