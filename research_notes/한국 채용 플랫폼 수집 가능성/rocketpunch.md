# 로켓펀치 (RocketPunch, rocketpunch.com) 채용공고 데이터 접근 정책

조사일: 2026-12-19. 공개 페이지만 확인했습니다. 로그인, 목록 크롤링, 보호 우회는 하지 않았습니다.
접근 제약: www.rocketpunch.com 본 사이트(/, /terms, /ko/terms, /de/terms, /sitemap.xml, /rss)는 자동 요청에 **HTTP 403 + Cloudflare "Just a moment..." 챌린지**를 반환해 본문을 읽지 못했습니다. robots.txt만 받아왔습니다. 문서 사이트(docs.rocketpunch.com)와 개발자 포털(developers.rocketpunch.com)은 읽을 수 있었습니다.

## 9개 항목 요약표

| # | 항목 | 결과 | 출처 |
|---|---|---|---|
| 1 | 공식 API 제공 여부 | **있음.** "로켓펀치 Open API (Beta)". REST, Base URL `https://openapi.rocketpunch.com`, 채용공고 검색·목록·상세 엔드포인트 | [developers.rocketpunch.com](https://developers.rocketpunch.com/), [Open API 시작하기](https://docs.rocketpunch.com/openapi/index.md) |
| 2 | 개인 신청 가능 여부 | **부분 확인.** "로켓펀치 계정"으로 로그인해 앱을 등록합니다. 개인 계정 허용 여부나 기업 계정 필요 여부는 문서에 없습니다(확인 불가). 다만 채용공고 조회는 관리자 승인이 별도로 필요합니다 | [빠른 시작](https://docs.rocketpunch.com/openapi/start-quickstart.md), [채용공고 검색·목록](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md) |
| 3 | 키 발급 조건·절차 | 로그인 → 앱 등록(App Key 전용 / OAuth, 생성 후 변경 불가) → 키 즉시 발급 → **채용공고 조회는 별도 승인 요청 후 로켓펀치 관리자 승인**("Job listings are unavailable until approval") → `X-RP-API-Key` 헤더로 호출 | [developers.rocketpunch.com](https://developers.rocketpunch.com/), [jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md) |
| 4 | 개인/비상업 프로젝트 사용 가능 여부 | **확인 불가.** 명시적 허용·금지 조항을 찾지 못했습니다. 포털이 예시로 드는 용도는 "커리어 서비스에서 채용공고 표시"입니다 | [developers.rocketpunch.com](https://developers.rocketpunch.com/) |
| 5 | 이용약관·데이터 사용 범위 | **확인 불가.** 서비스 약관(/terms)은 Cloudflare 403으로 막혔습니다. 문서 인덱스에는 API 약관 페이지가 없습니다. 포털에는 "채용정보 외부 제공은 직업안정법상 직업정보제공사업 신고 대상일 수 있음", "승인이 법적 신고를 대체하지 않음", "위반·보안 위험 의심 시 사전 통지 없이 제한·정지 가능"이라고 적혀 있습니다 | [developers.rocketpunch.com](https://developers.rocketpunch.com/), [llms.txt](https://docs.rocketpunch.com/llms.txt) |
| 6 | robots.txt | 아래 인용 참고. `*`에 `Allow: /`과 `Content-Signal: search=yes,ai-train=no,use=reference`를 지정합니다. 로그인·인증 경로와 `/search`를 Disallow합니다. AI 봇 다수는 전면 차단합니다 | [robots.txt](https://www.rocketpunch.com/robots.txt) |
| 7 | 공개 페이지 자동 수집 허용 여부 | **약관상 확인 불가**(약관 403). robots.txt는 공고 상세 경로를 막지 않지만, 실제로는 Cloudflare 챌린지가 자동 요청을 차단합니다. 따라서 **실질적으로 스크래핑은 불가하며 우회는 금지 대상으로 봐야 합니다** | [robots.txt](https://www.rocketpunch.com/robots.txt), 직접 요청 결과(403) |
| 8 | 상업적 이용·재배포 제한 | **확인 불가**(명시 조항 미발견). 외부 제공 시 직업안정법 신고 가능성에 대한 경고만 있습니다 | [developers.rocketpunch.com](https://developers.rocketpunch.com/) |
| 9 | 갱신 주기·Rate limit | Rate limit은 **확인됨**(아래). 데이터 갱신·캐시 주기는 **확인 불가** | [jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md) |

## 로켓펀치는 2026년에도 채용 서비스를 운영 중인가

### Takeaway
종료 공지는 찾지 못했습니다. 2026년에 Open API(Beta) 문서와 기업용 콘솔 기능이 갱신된 정황이 있어 운영 중으로 보입니다. 다만 본 사이트는 Cloudflare 때문에 직접 확인하지 못했습니다.

### Cited Findings
- "로켓펀치 서비스 종료" 검색 결과에 로켓펀치 종료 뉴스는 없었습니다. 검색된 종료 소식은 이름이 비슷한 인도 스타트업 Rocket.new(2026-12-31 종료)였고 로켓펀치와 무관합니다 — [YourStory](https://yourstory.com/2026/11/ai-app-builder-rocketnew-to-shut-down-december-31)
- 로켓펀치 회사 페이지에 2026-04-16자 "기업용 콘솔 RBAC 보안 강화" 게시물이 있습니다(검색 스니펫 기준, 페이지 직접 열람은 403) — [rocketpunch.com/ja/companies/rocketpunch](https://www.rocketpunch.com/ja/companies/rocketpunch)
- 개발자 포털이 "Open API (Beta)"로 운영 중이고 채용공고·이벤트·게시글 API를 제공합니다 — [developers.rocketpunch.com](https://developers.rocketpunch.com/)
- 운영사는 (주)더블에이스이고 iOS 앱이 "커리어&비즈니스 네트워크"로 등록돼 있습니다 — [App Store](https://apps.apple.com/kr/app/id1481479633)

### Inferences
- API가 Beta이므로 스펙(경로 `/v1` 또는 `/api/v1`, 한도)이 바뀔 수 있습니다. 구현 전에 최신 레퍼런스를 재확인해야 합니다.

### Gaps
- 공식 공지사항 페이지 열람 불가(Cloudflare 403).

## 공식 API 상세 (항목 1~4, 9)

### Takeaway
App Key 방식의 공개 데이터 조회 API가 있습니다. 하지만 채용공고 조회는 관리자 승인이 필요하고, 기본 한도가 **하루 100건**으로 매우 작습니다. 개인 추천 앱의 소규모 수집 소스로는 쓸 수 있지만, 대량 수집 소스로는 부적합합니다.

### Cited Findings
- 엔드포인트: `GET /api/v1/jobs`(검색·목록, keyword/category/language 필터), `GET /api/v1/jobs/{jobId}`(상세). 코드 테이블은 `/v1/codes/job-industries`, `/v1/codes/seniorities`. 문서 간 `/v1`과 `/api/v1` 표기가 섞여 있고, 포털은 `https://openapi.rocketpunch.com/v1/jobs`로 표기합니다 — [get-job-details](https://docs.rocketpunch.com/en/openapi/api-reference/jobs/get-job-details.md), [search-and-list-jobs](https://docs.rocketpunch.com/en/openapi/api-reference/jobs/search-and-list-jobs.md), [developers.rocketpunch.com](https://developers.rocketpunch.com/)
- 인증: "공개 데이터 조회 API 는 `X-RP-API-Key` 헤더를 사용한다." OAuth는 `Authorization: Bearer <jwt>`. 쿠키·쿼리스트링 토큰·세션은 사용하지 않습니다 — [채용공고 검색·목록](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md), [빠른 시작](https://docs.rocketpunch.com/openapi/start-quickstart.md)
- 발급: "로켓펀치 계정으로 로그인한 뒤 앱을 등록합니다." 포털 주소는 https://developers.rocketpunch.com/apps/new. Secret은 발급·재발급 시 한 번만 표시됩니다 — [빠른 시작](https://docs.rocketpunch.com/openapi/start-quickstart.md)
- **승인 관련 문서 상충**: 빠른 시작 페이지는 "별도 승인 절차 없이 바로 시작할 수 있습니다"라고 합니다. 반면 jobs 레퍼런스는 "앱 등록 또는 앱 상세에서 채용공고 조회 사용을 요청하고 로켓펀치 관리자의 승인을 받아야 한다"고 하고, 포털도 "Job listings are unavailable until approval"이라고 합니다. 키 발급은 즉시, 채용공고 조회는 승인 후로 해석됩니다 — [빠른 시작](https://docs.rocketpunch.com/openapi/start-quickstart.md); 상충: [jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md), [developers.rocketpunch.com](https://developers.rocketpunch.com/)
- Rate limit(전역): "App Key 기준 전역 분당 60회 / 일 5,000회. 초과 시 `429` + `Retry-After`." — [jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md)
- 공고 한도(앱별 기본값): "분당 10개 / 시간당 30개 / 일 100개". "목록 10개는 10개, 상세는 1개로 차감", "같은 공고를 다시 조회해도 차감". 빈 목록·오류·HEAD는 차감하지 않습니다. 남은 한도를 넘는 요청은 전체를 429로 거절합니다. 키를 회전해도 한도는 초기화되지 않습니다. 기간은 한국시간 달력 구간 기준입니다 — [jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md)
- 페이지 크기: 공개 채용공고 목록은 기본·최대 10건이고, 범위를 벗어나면 400을 반환합니다. 응답 헤더 `X-RP-RateLimit-Remaining`, `X-RP-RateLimit-Scope-Limit`, `X-RP-RateLimit-Scope-Remaining`을 제공합니다. 429 에러코드는 `C0010`입니다 — [jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md), [빠른 시작](https://docs.rocketpunch.com/openapi/start-quickstart.md)
- 데이터 범위: "모집중인 채용공고를 검색·페이지네이션 조회한다." 응답 필드는 `jobId, title, subtitle, jobCategory, seniorities, employmentTypes, workType, company, endAt, webUrl`입니다. `endAt`이 null이면 상시채용입니다 — [jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md), [get-job-details](https://docs.rocketpunch.com/en/openapi/api-reference/jobs/get-job-details.md)
- 비용: 빠른 시작 페이지에는 요금 언급이 없습니다. 요금제 문서는 기업용 콘솔 플랜에 관한 것입니다 — [빠른 시작](https://docs.rocketpunch.com/openapi/start-quickstart.md), [요금제 알아보기](https://docs.rocketpunch.com/console/plan-overview.md)

### Inferences
- 하루 100건이면 상세 조회 위주로는 하루 100개 공고, 목록 위주로는 10페이지 분량입니다. 일일 증분 수집(신규 공고만)에 맞춰 설계해야 하며, 동일 공고 재조회도 차감되므로 로컬 DB에 캐시하는 것이 필수입니다.
- 한도를 "기본"값이라고 표현하므로, 승인 과정에서 조정될 여지가 있어 보입니다(미확인).

### Gaps
- 개인(비사업자) 계정으로 승인받을 수 있는지, 승인 기준과 소요기간: 확인 불가.
- 데이터 갱신 주기와 캐시 정책: 확인 불가.

## 이용약관·자동 수집·상업적 이용 (항목 5, 7, 8)

### Takeaway
로켓펀치 서비스 약관과 API 약관 원문은 확보하지 못했습니다(Cloudflare 403, 검색으로도 원문 미발견). 크롤링·재배포 조항은 "확인 불가"입니다. 대신 포털에 직업안정법 관련 경고가 명시돼 있습니다.

### Cited Findings
- `/terms`, `/ko/terms`, `/de/terms` 모두 자동 요청 시 403과 Cloudflare 챌린지 페이지를 반환합니다 — 직접 요청 결과(2026-12-19), URL: https://www.rocketpunch.com/terms
- 포털 경고: 채용정보를 외부에 제공하면 직업안정법상 직업정보제공사업 신고 대상이 될 수 있으므로 관할 고용노동관서에 확인하라고 권고합니다. 승인이 신고·등록을 대체하지 않으며, 위반이나 보안 위험이 의심되면 사전 통지 없이 이용을 제한·정지할 수 있다고 합니다 — [developers.rocketpunch.com](https://developers.rocketpunch.com/)
- 앱이 정지되면 API 호출, 수정, 키 재발급, 삭제가 제한됩니다. 문의처는 support@rocketpunch.com입니다 — [developers.rocketpunch.com](https://developers.rocketpunch.com/)
- docs 인덱스에는 약관·정책·변경이력 페이지가 없습니다 — [llms.txt](https://docs.rocketpunch.com/llms.txt)

### Inferences
- robots.txt가 공고 페이지를 허용하더라도 Cloudflare 봇 차단이 걸려 있으므로, 사이트 측 의사는 "자동 수집은 공식 API로"라고 봐야 합니다. 스크래핑 경로는 배제하는 것이 안전합니다.
- 개인용 웹앱이라도 다른 사람에게 공고를 보여주는 형태라면 직업안정법 이슈가 생길 수 있습니다. 본인만 쓰는 비공개 앱으로 한정하는 편이 안전합니다(법률 판단은 아님).

### Gaps
- 약관상 크롤링 금지, 저작권·DB권 귀속, 상업적 이용·재배포 조항: 원문 미확보로 확인 불가. 브라우저에서 수동으로 약관을 열람해 확인해야 합니다.

## robots.txt 원문 (항목 6)

### Takeaway
일반 크롤러는 허용(`Allow: /`)하지만 AI 학습은 거부(`ai-train=no`)합니다. 로그인·인증·검색 경로는 Disallow이고 공고 상세 경로는 막혀 있지 않습니다. 다만 Cloudflare 챌린지가 별도로 존재합니다.

### Cited Findings
2026-12-19에 https://www.rocketpunch.com/robots.txt 에서 가져온 원문을 발췌합니다(주석 제외).
```
User-agent: *
Content-Signal: search=yes,ai-train=no,use=reference
Allow: /

User-agent: GPTBot / ClaudeBot / anthropic-ai / CCBot / Google-Extended / Amazonbot / Bytespider / GoogleOther / Baiduspider / meta-externalagent ... (약 30개)
Disallow: /

User-agent: *
Disallow: /login
Disallow: /logout
Disallow: /auth
Disallow: /oauth
Disallow: /identity-verify
Disallow: /migration
Disallow: /disagree-marketing
Disallow: /*/login   (이하 locale 접두 버전 동일)
Disallow: /search
Disallow: /*/search
Sitemap: https://www.rocketpunch.com/sitemap.xml
```
— [robots.txt](https://www.rocketpunch.com/robots.txt). 위 AI 봇 목록은 축약 표기이며, 각 봇은 원문에서 개별 `User-agent`/`Disallow: /` 쌍으로 적혀 있습니다.
- 위 sitemap.xml은 자동 요청 시 403(Cloudflare)을 반환했습니다 — 직접 요청 결과

### Inferences
- Content-Signal의 `use=reference`는 Cloudflare Content Signals 정책 표기로, 참조 용도만 허용한다는 뜻입니다. 데이터 재가공·재배포에는 우호적이지 않은 신호로 읽힙니다.

### Gaps
- 없음.

## RSS·공개 데이터 내보내기

### Takeaway
RSS나 공개 데이터 덤프는 확인되지 않았습니다. 유일한 공식 경로는 Open API입니다.

### Cited Findings
- `/rss`는 403(Cloudflare)을 반환해 존재 여부를 판단할 수 없습니다 — 직접 요청 결과
- docs 인덱스(약 140페이지)에 RSS나 export 관련 페이지가 없습니다 — [llms.txt](https://docs.rocketpunch.com/llms.txt)

### Inferences
- Career Radar의 로켓펀치 연동은 "Open API App Key + 승인 신청 + 일 100건 증분 수집 + 로컬 캐시"가 현실적인 유일한 선택지입니다.

### Gaps
- RSS 존재 여부 확정 불가(Cloudflare 차단).
