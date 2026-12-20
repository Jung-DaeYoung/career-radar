# API_SPECIFICATION — Career Radar (초안)

Base: `/api`. JSON. 인증 필요 엔드포인트는 `Authorization: Bearer <JWT>`.
사용자 소유 리소스는 **경로에 userId를 받지 않는다** — 항상 토큰의 사용자로 처리. 타인 리소스 ID 요청 시 `404`.

## 공통 응답

```json
{ "success": true, "data": { }, "error": null }
{ "success": false, "data": null, "error": { "code": "PROFILE_NOT_FOUND", "message": "..." } }
```

목록: `data = { "items": [], "page": 0, "size": 20, "total": 132 }`

| HTTP | 용도 |
|---|---|
| 400 | 검증 실패 (`VALIDATION_ERROR`, 필드별 메시지) |
| 401 | 인증 없음/만료 |
| 404 | 없음 또는 접근 권한 없음 |
| 409 | 중복 (이메일, 북마크) |
| 502 | 외부 API 실패 (수집/LLM) |

## Auth

| Method | Path | 설명 |
|---|---|---|
| POST | /auth/signup | `{email, password, name}` |
| POST | /auth/login | `{email, password}` → `{accessToken, expiresIn}` |
| GET | /auth/me | 현재 사용자 |
| DELETE | /auth/me | 계정 + 모든 사용자 데이터 삭제 (비밀번호 재확인) |

로그아웃은 클라이언트 토큰 삭제 (서버 상태 없음).

## Profile

| Method | Path | 설명 |
|---|---|---|
| GET / PUT | /profile | `{name, email, profile:{...}}` — PUT은 이름 포함 전체 교체 |
| GET | /profile/completeness | `{percent, missing: [{key, label}]}` — 7개 섹션 균등 (기술은 3개 이상) |
| GET / POST | /profile/educations | 목록 / 추가 |
| PUT / DELETE | /profile/educations/{id} | 수정 / 삭제 |
| 〃 | /profile/skills, /profile/projects, /profile/experiences, /profile/certifications | 동일 패턴. PUT은 전체 교체. 다른 사용자 항목 id는 404. 기술명 중복(대소문자·공백 무시)은 409 |

## Jobs

| Method | Path | 설명 |
|---|---|---|
| GET | /jobs | 검색 (아래 파라미터) |
| GET | /jobs/{id} | 상세 + 다른 출처 링크 + (있으면) 내 매칭 결과 |
| POST | /jobs/manual | API 없는 사이트 공고 수동 저장 `{url, companyName, title, deadlineAt, region, employmentType, careerRequirement}` — 서버는 URL을 가져오지 않음, 본인만 조회 (메모는 Phase 5 지원 현황에서) |
| PUT / DELETE | /jobs/manual/{id} | 본인 수동 저장 공고 수정/삭제 |

`/jobs` 결과 = 공용 수집 공고 + 본인 수동 저장 공고, 중복 공고는 대표 1건만. 검색 파라미터: `q`(회사/제목), `skills`(콤마, 키워드 일치), `region`, `career`(NEW/EXPERIENCED), `employmentType`, `deadlineBefore`·`deadlineAfter`(YYYY-MM-DD, 양 끝 포함), `source`, `status`(OPEN 기본 / CLOSED / ALL), `sort`(`collected` 기본 / `deadline`), `page`, `size`(≤100). 점수 기준 정렬·필터는 `/matches`에서.

## Collection

| Method | Path | 설명 |
|---|---|---|
| GET | /sources | `[{code, name, accessType, status(NOT_CONFIGURED/NEVER_RUN/OK/ERROR), dailyCallLimit, lastSuccessAt, lastRun}]` |
| POST | /collect | 수동 수집 `{sources?: ["SARAMIN"]}` — 동기 실행, 설정된 소스만, 소스별 crawl_run 반환. 일일 한도 초과 시 `SKIPPED` |
| GET | /crawl-runs | 수집 기록 (`source`, `page`) |

수집 관련 엔드포인트는 개인용 초기 버전에선 로그인 사용자 누구나, 다중 사용자 공개 시 `ROLE_ADMIN` 제한.

## Matching

| Method | Path | 설명 |
|---|---|---|
| GET | /matches | 추천 목록 (`page`, `size`≤100, `minScore`) — 진행 중 공고 전체를 요청 시 규칙으로 채점(저장 안 함), 점수 내림차순 |
| GET | /matches/{jobPostId} | 상세: breakdown(항목별 points/max, 정보 없으면 points=null), matched/missing, requiredCheck+notes, 인용 검증된 requirements, `explanationStatus`(READY/NONE/CONSENT_REQUIRED/NOT_CONFIGURED), explanation |
| POST | /matches/{jobPostId}/explain | 근거 생성 (요청 시에만). 403 `AI_CONSENT_REQUIRED`, 503 `LLM_NOT_CONFIGURED`, 429 `AI_DAILY_LIMIT`, 502 `LLM_FAILED`. 입력이 같으면 저장된 근거 재사용 |

## Tracking

| Method | Path | 설명 |
|---|---|---|
| GET | /applications | 목록 (`status` 필터), 공고 요약 포함, 최근 수정순 |
| GET | /applications/by-job/{jobPostId} | 이 공고의 내 기록, 없으면 `data: null` (공고 상세 화면용) |
| POST | /applications | `{jobPostId, status?, appliedAt, interviewAt, memo, nextAction}`. status 없으면 `INTERESTED`(= 관심 등록). 볼 수 없는 공고 404, 이미 있으면(같은 공고의 다른 출처 포함) 409 `ALREADY_TRACKED` |
| PATCH | /applications/{id} | 폼 전체를 보냄: 모든 필드를 교체하고, status만 없으면 현재 값 유지. status가 바뀌면 history 자동 기록 |
| DELETE | /applications/{id} | 삭제 (= 관심 해제), history도 함께 삭제 |
| GET | /applications/{id}/history | 상태 변경 이력 (생성 시 `fromStatus: null` 1행 포함) |

`status`: `INTERESTED, PREPARING, APPLIED, DOCUMENT_PASSED, INTERVIEWING, ACCEPTED, REJECTED`
관심 공고는 별도 bookmarks API 없이 `status=INTERESTED`로 표현한다. 남의 기록은 모두 404.

## Dashboard

| Method | Path | 설명 |
|---|---|---|
| GET | /dashboard | 한 번에 반환: `topMatches[10]`, `avgScore`(공고 없으면 null), `matchCount`, `newJobs`(최근 7일 수집, 중복 묶음당 1건), `closingSoon`(7일 이내 마감 진행 중 공고 10건), `applicationStats`(7개 상태 모두, 0 포함), `interestCompanies`(지원 기록 회사 상위 5) |

프로필 완성도는 `GET /profile/completeness`를 따로 호출한다. 최근 AI 분석 목록은 추천 화면에서 볼 수 있어 뺐다.

## Settings

| Method | Path | 설명 |
|---|---|---|
| GET / PUT | /settings | `{aiConsent}` → `{aiConsent, aiConfigured}`. 동의 철회 시 저장된 AI 근거 전부 삭제 (테마는 클라이언트 `localStorage`) |
