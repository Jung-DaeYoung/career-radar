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
| POST | /jobs/manual | API 없는 사이트 공고 수동 저장 `{url, companyName, title, deadlineAt, memo}` — 서버는 URL을 가져오지 않음, 본인만 조회 |
| PUT / DELETE | /jobs/manual/{id} | 본인 수동 저장 공고 수정/삭제 |

`/jobs` 결과 = 공용 수집 공고 + 본인 수동 저장 공고. 검색 파라미터: `q`(회사/제목), `job`, `skills`(콤마), `region`, `career`(NEW/EXPERIENCED), `employmentType`, `deadlineBefore`, `minScore`, `source`, `status`(기본 OPEN), `sort`(`deadline|collected|score`), `page`, `size`.

## Collection

| Method | Path | 설명 |
|---|---|---|
| GET | /sources | 소스별 상태, 설정 여부, 마지막 성공 시각 |
| POST | /collect | 수동 수집 `{sources?: ["SARAMIN"]}` — 동기 실행, 소스별 결과 반환 |
| GET | /crawl-runs | 수집 기록 (`source`, `page`) |

수집 관련 엔드포인트는 개인용 초기 버전에선 로그인 사용자 누구나, 다중 사용자 공개 시 `ROLE_ADMIN` 제한.

## Matching

| Method | Path | 설명 |
|---|---|---|
| POST | /matches/refresh | 현재 프로필로 점수 재계산 + 상위 N 근거 생성 |
| GET | /matches | 추천 목록 (`page`, `minScore`) — 순위·점수·요약 |
| GET | /matches/{jobPostId} | 상세: breakdown, matched/missing, required_check, 근거, 원문 링크 |
| POST | /matches/{jobPostId}/explain | 근거 lazy 생성 (동의 필요, 없으면 403 `AI_CONSENT_REQUIRED`) |

## Tracking

| Method | Path | 설명 |
|---|---|---|
| GET | /bookmarks | 관심 공고 |
| PUT / DELETE | /bookmarks/{jobPostId} | 추가 / 해제 (멱등) |
| GET | /applications | `status` 필터 |
| POST | /applications | `{jobPostId, status, appliedAt, interviewAt, memo, nextAction}` |
| PATCH | /applications/{id} | 수정. status 변경 시 history 자동 기록 |
| DELETE | /applications/{id} | 삭제 |
| GET | /applications/{id}/history | 상태 변경 이력 |

`status`: `INTERESTED, PREPARING, APPLIED, DOCUMENT_PASSED, INTERVIEWING, ACCEPTED, REJECTED`

## Dashboard

| Method | Path | 설명 |
|---|---|---|
| GET | /dashboard | 한 번에 반환: `topMatches[10]`, `newJobs`, `avgScore`, `closingSoon`, `interestCompanies`, `bookmarkCount`, `applicationStats`, `profileCompleteness`, `recentAnalyses` |

## Settings

| Method | Path | 설명 |
|---|---|---|
| GET / PUT | /settings | `{aiConsent}` (테마는 클라이언트 `localStorage`) |
