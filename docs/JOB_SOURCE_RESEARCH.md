# 공식 API 세 곳만 합법 수집을 허락한다

개인(비상업) Java/Spring 취업 추천 앱이 6개 플랫폼 중 **합법적·공식적으로 채용공고를 받을 수 있는 경로는 사람인 Open API, 고용24 OPEN-API, 로켓펀치 Open API(Beta) 세 곳**입니다. 이 중 개인이 바로 신청할 수 있는 형태가 확인된 곳은 사람인뿐입니다. 사람인 신청 폼에는 학교명/전공명 칸이 있고 **하루 500회, 호출당 최대 110건**을 줍니다. 고용24는 "기업회원 전용"이라 개인 자격 문제가 남습니다. 로켓펀치는 키는 바로 나오지만 채용공고 조회는 관리자 승인이 필요하고 **하루 100건**으로 한도가 작습니다. 원티드는 사업자등록번호가 필수이고 "개인 사용자의 신청"을 제외 대상으로 명시하므로 사실상 불가합니다. 잡코리아는 "공공기관 또는 학교" 대상이라 개인 승인 가능성이 낮습니다. 점핏은 전용 API가 없습니다. robots.txt는 6곳 모두 공고 상세 경로를 막지 않습니다. 하지만 사람인·잡코리아·원티드 약관은 **사전동의 없는 정보 복제·제3자 제공과 영리 행위를 금지**하고, 로켓펀치는 Cloudflare 챌린지로 자동 요청을 막습니다. 그래서 웹 크롤링은 어느 곳에도 권장할 수 없습니다. 실무 결론은 이렇습니다. 사람인 API를 주 소스로 두고, 고용24와 로켓펀치는 승인이 나는 대로 붙입니다. 나머지 플랫폼은 원문 링크를 사용자가 직접 저장하는 방식으로 처리하고, ALIO·서울시 공공 CSV로 공백을 메웁니다.

## 9개 항목 비교: API는 셋, 개인 즉시 신청은 하나

아래 두 표는 6개 플랫폼을 9개 항목으로 비교합니다. 공식 문서에서 찾지 못한 항목은 '확인 불가'로 표기했습니다. 조사일은 2026-12-19이며, 로그인이나 보호장치 우회 없이 공개 페이지만 열람했습니다.

**표 1. 사람인 · 잡코리아 · 원티드**

| 항목 | 사람인 | 잡코리아 | 원티드 |
|---|---|---|---|
| 1. 공식 API | 있음. `/job-search`, `/job-search-id`와 코드표 제공 ([oapi.saramin](https://oapi.saramin.co.kr/)) | 있음. 채용정보 API, 신입사원 API, 공채달력 iframe ([jobkorea/api](https://www.jobkorea.co.kr/service/api)) | 있음. Jobs, Companies, Tags, Search, Stat ([openapi.wanted.jobs](https://openapi.wanted.jobs/)) |
| 2. 개인 신청 | 가능한 형태. 폼에 "회사명/학교명", "부서명/전공명" 칸이 있고 개인·법인 구분이 없음 ([join](https://oapi.saramin.co.kr/join)) | 우선 대상 아님. "공공기관 또는 학교" 대상이고 개인은 내부 검토 ([api](https://www.jobkorea.co.kr/service/api)) | 불가. "개인 사용자의 신청"을 제공이 어려운 경우로 명시 ([apply](https://openapi.wanted.jobs/apply/)) |
| 3. 키 발급 조건·절차 | 이용신청 → 승인 메일 → 앱 등록 → access-key. 사용 URL과 50자 이상 사용 목적 필요. 심사 기간은 확인 불가 ([guide/1](https://oapi.saramin.co.kr/guide/1)) | 신청서(이용기관, 서버 정보, 오픈일, 목적) → 검토 → IP 등록 → 고유 URL 발급. 사이트 1개 기준 ([api](https://www.jobkorea.co.kr/service/api)) | 사업자등록번호, 회사명, 서비스 URL 필수. 3(영업)일 안에 메일로 발급 ([apply](https://openapi.wanted.jobs/apply/)) |
| 4. 개인 프로젝트 사용 | 금지 조항 없음. 금지 대상은 유료화·재판매 ([caution](https://oapi.saramin.co.kr/caution)) | 내부 검토 대상. 운영 중인 사이트가 없으면 "제공이 어려움" ([api](https://www.jobkorea.co.kr/service/api)) | 불가. 교육·연구 목적도 제외 ([apply](https://openapi.wanted.jobs/apply/)) |
| 5. 약관·데이터 범위 | API는 제한적 이용권이며 키 공유와 정보제공자 오인 행위 금지. 사이트 약관 제19조④는 사전동의 없는 복제·타인 제공 금지, ⑤는 구직 외 목적 사용 금지 ([caution](https://oapi.saramin.co.kr/caution), [약관](https://www.saramin.co.kr/zf_user/help/terms-of-service)) | 제공 필드는 기업명, 제목, 직무·산업, 지역, 자격요건, 급여, 상세요강 URL. 알바몬 게시 약관 제18조④는 복제·타인 제공 금지. 잡코리아 단독 약관은 확인 불가 ([api](https://www.jobkorea.co.kr/service/api), [약관](https://www.albamon.com/service-center/terms/member)) | 약관 제19조②는 사전 동의 없는 상업적 사용·제3자 제공 금지. API 전용 약관은 확인 불가 ([terms](https://www.wanted.co.kr/terms)) |
| 6. robots.txt | GPTBot·Bytespider 전면 차단. `*`는 `/zf_user/recruit/view/`, `/zf_user/company/` 등 일부만 Disallow. Crawl-delay 없음 ([robots](https://www.saramin.co.kr/robots.txt)) | AI 크롤러와 Scrapy·CCBot·Diffbot 전면 차단. `*`는 `/login/`, `/user/`, `/corp/` 등만 Disallow ([robots](https://www.jobkorea.co.kr/robots.txt)) | `*`에 `/api/`, `/search`, `/my/` 등 Disallow. 공고 상세 `/wd/`는 허용 ([robots](https://www.wanted.co.kr/robots.txt)) |
| 7. 자동 수집 허용 | 약관에 크롤링 명시 조항은 없음. 다만 복제·제공 금지와 운영 방해 금지(⑤-7) 조항과 충돌 ([약관](https://www.saramin.co.kr/zf_user/help/terms-of-service)) | 스크레이퍼 UA 차단, 약관상 복제 금지 ([robots](https://www.jobkorea.co.kr/robots.txt)) | 불가. 제19조⑦이 허가 없는 봇·스크래퍼 수집과 Captcha 우회 금지 ([terms](https://www.wanted.co.kr/terms)) |
| 8. 상업 이용·재배포 | API 재판매, 이용료 부과, 대가 수취 금지. 사이트 정보 영리 이용 금지 ([caution](https://oapi.saramin.co.kr/caution)) | 약관상 영리 행위와 제3자 제공 금지. API 조건은 확인 불가 ([약관](https://www.albamon.com/service-center/terms/member)) | 금지(제19조②, ③아) ([terms](https://www.wanted.co.kr/terms)) |
| 9. 갱신·호출 한도 | **1일 500회**, count 최대 110. 갱신 주기와 초당 한도는 확인 불가 ([guide/info](https://oapi.saramin.co.kr/guide/info), [job-search](https://oapi.saramin.co.kr/guide/job-search)) | **2시간마다 갱신**. 조건이 없으면 최대 100건(같은 페이지 상품표는 500건). 일일 호출 한도는 확인 불가 ([api](https://www.jobkorea.co.kr/service/api)) | 확인 불가. 문서가 JS로 렌더링되어 본문 미열람 ([api-docs/v1](https://openapi.wanted.jobs/api-docs/v1/)) |

**표 2. 점핏 · 로켓펀치 · 고용24(구 워크넷)**

| 항목 | 점핏 | 로켓펀치 | 고용24 |
|---|---|---|---|
| 1. 공식 API | 전용 API 확인 불가. 사람인 API가 점핏 공고를 포함하는지도 확인 불가(문서상 범위는 "사람인에 등록된 채용정보") ([job-search](https://oapi.saramin.co.kr/guide/job-search)) | 있음. Open API(Beta), `GET /api/v1/jobs`와 `/jobs/{jobId}` ([developers](https://developers.rocketpunch.com/)) | 있음. `callOpenApiSvcInfo210L01.do`, `callTp=L/D` ([명세](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)) |
| 2. 개인 신청 | 해당 없음(API 없음) | 로켓펀치 계정으로 앱 등록. 개인 계정 허용 여부는 확인 불가 ([quickstart](https://docs.rocketpunch.com/openapi/start-quickstart.md)) | 공식 문구는 "기업회원 전용 서비스". 비공식 자료는 사업자번호가 필요하다고 함 ([소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do), [govapi.kr](https://govapi.kr/employ24-api-guide/)) |
| 3. 키 발급 조건·절차 | 해당 없음 | 앱 등록 시 키 즉시 발급. 채용공고 조회는 별도 요청 후 관리자 승인 필요. `X-RP-API-Key` 헤더 사용 ([jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md)) | 회원가입 → 로그인 → 신청 → 담당자 심사 → 키 발급. 비공식 자료는 최대 약 5영업일 ([소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)) |
| 4. 개인 프로젝트 사용 | 확인 불가 | 확인 불가 | 확인 불가(허용·금지 문구 모두 없음) |
| 5. 약관·데이터 범위 | 사람인 약관이 점핏에 적용됨(제2조②). 제19조④·⑤ 동일하게 적용 ([약관](https://www.saramin.co.kr/zf_user/help/terms-of-service/person)) | 약관은 Cloudflare 403으로 확인 불가. 포털은 외부 제공 시 직업안정법 신고 대상일 수 있다고 경고 ([developers](https://developers.rocketpunch.com/)) | 키 양도 불가, 한국고용정보원이 활용 제한 가능. 공공누리 유형은 확인 불가 ([소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)) |
| 6. robots.txt | GPTBot 차단. `*`는 `/resumes`, `/myjumpit`, `/auth/` 등만 Disallow. 공고 경로는 허용 ([robots](https://jumpit.saramin.co.kr/robots.txt)) | `Allow: /`, `Content-Signal: search=yes,ai-train=no,use=reference`. AI 봇 약 30개 차단 ([robots](https://www.rocketpunch.com/robots.txt)) | 비표준 위치의 `Allow: /`. `/cm/common/`, `/sa/`, `/ei/`, 통합검색만 Disallow ([robots](https://www.work24.go.kr/robots.txt)) |
| 7. 자동 수집 허용 | 명시적 금지 조항은 없음. 복제·구직 외 목적 금지 조항은 적용 ([약관](https://www.saramin.co.kr/zf_user/help/terms-of-service/person)) | 실질적으로 불가. Cloudflare 챌린지가 자동 요청에 403 반환 ([robots](https://www.rocketpunch.com/robots.txt)) | 확인 불가(약관 본문 미열람) |
| 8. 상업 이용·재배포 | 금지(제19조④, ⑤-8) ([약관](https://www.saramin.co.kr/zf_user/help/terms-of-service/person)) | 확인 불가 | 확인 불가 |
| 9. 갱신·호출 한도 | 확인 불가 | 전역 **분당 60회 / 일 5,000회**. 공고는 **분당 10 / 시간당 30 / 일 100건**. 같은 공고 재조회도 차감. 갱신 주기는 확인 불가 ([jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md)) | 공식 일일 한도는 확인 불가(비공식 1,000회/일). display 최대 100, startPage 최대 1000. XML만 제공 ([명세](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000), [govapi.kr](https://govapi.kr/employ24-api-guide/)) |

표에서 드러나는 패턴은 분명합니다. **robots.txt는 판단 기준이 되지 못합니다.** 여섯 곳 모두 공고 상세 경로를 일반 크롤러에 열어 두었지만, 이는 검색엔진 색인을 위한 설정입니다. 약관의 복제 금지와는 별개입니다. 원티드는 약관 제19조⑦에서 봇·스크래퍼 수집을 명시적으로 금지하고 ([terms](https://www.wanted.co.kr/terms)), 잡코리아는 Scrapy UA를 이름까지 적어 차단합니다 ([robots](https://www.jobkorea.co.kr/robots.txt)). 운영자들의 의사는 "자동 수집은 공식 채널로만"이라는 쪽에 일관됩니다.

## 사람인 API가 사실상 유일한 즉시 가동 소스다

사람인은 개인 앱에 필요한 조건을 모두 갖춘 유일한 곳입니다. 개인이 신청할 수 있는 폼, 명시된 한도, 증분 수집용 파라미터가 다 있습니다. **하루 500회 × 호출당 110건**이면 이론상 하루 약 5만 5천 건을 조회할 수 있습니다 ([guide/info](https://oapi.saramin.co.kr/guide/info), [job-search](https://oapi.saramin.co.kr/guide/job-search)). `updated_min`/`published_min` 파라미터로 변경분만 받을 수 있으므로, 개인 추천 앱이라면 1~수 시간 간격 증분 수집으로 충분합니다. 응답에는 `active`(진행·마감), `expiration-date`, `close-type`, `experience-level`, `salary`, `job-code`, 원문 `url`이 포함되어 추천 로직에 필요한 필드가 다 들어 있습니다 ([job-search](https://oapi.saramin.co.kr/guide/job-search)). 다만 와일드카드와 AND/OR 검색은 지원하지 않으므로 키워드 매칭은 앱 쪽에서 처리해야 합니다.

남는 불확실성은 세 가지입니다. 승인 기준과 심사 기간이 공개되어 있지 않고, 2026년 현재 개인 신청이 실제로 승인되는지는 직접 신청해 봐야 압니다. 데이터 저장·캐싱 기간에 관한 조항도 없습니다. 출처 표시 의무는 명시되어 있지 않지만 "정보 제공자 오인 금지" 조항이 있습니다 ([caution](https://oapi.saramin.co.kr/caution)). 따라서 화면에 "출처: 사람인"을 표기하고 상세는 원문 `url`로 연결하는 것이 안전합니다.

**고용24는 데이터 품질이 가장 좋지만 자격 문제가 걸립니다.** 응답에는 회사, 사업자번호, 급여 범위(`minSal`/`maxSal`), 경력, 학력, 마감일, `wantedInfoUrl`, 수정일시(`smodifyDtm`)가 담겨 있습니다. 한 검색 조건당 최대 10만 건까지 페이징할 수 있습니다 ([명세](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)). 하지만 공식 페이지는 OPEN-API를 "기업회원 전용 서비스"라고 못박습니다 ([소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)). 개인 구직 목적으로 고용24 API를 쓰는 GitHub 프로젝트가 있긴 하지만, 어떤 회원 유형으로 키를 받았는지는 밝히지 않았습니다 ([GitHub](https://github.com/kimem9859-arch/work24-job-notice)). 비사업자가 기업회원으로 가입할 수 있는지는 확인 불가이므로 고객센터(1577-7114)에 문의해야 합니다. 응답은 XML만 제공하므로 Spring에서는 Jackson XML이나 JAXB로 파싱합니다.

**로켓펀치는 보조 소스로만 의미가 있습니다.** 키는 앱 등록 즉시 나옵니다. 하지만 공고 조회 한도가 **일 100건**이고, 같은 공고를 다시 조회해도 차감되며, 키를 회전해도 한도가 초기화되지 않습니다 ([jobs 레퍼런스](https://docs.rocketpunch.com/openapi/api-reference/jobs/채용공고-검색·목록.md)). 목록 한 페이지가 최대 10건이므로 하루 10페이지 분량입니다. 신규 공고만 받는 일일 증분 수집과 로컬 DB 캐시가 필수입니다. 문서끼리 상충하는 부분도 있습니다. 빠른 시작 페이지는 "별도 승인 절차 없이 바로 시작"이라고 하지만 jobs 레퍼런스와 포털은 관리자 승인을 요구합니다 ([quickstart](https://docs.rocketpunch.com/openapi/start-quickstart.md), [developers](https://developers.rocketpunch.com/)). 또 Beta 단계라 경로 표기(`/v1`과 `/api/v1`)가 섞여 있어 구현 직전에 다시 확인해야 합니다.

## 사용자가 밟아야 할 인증키 발급 절차

아래 표는 공식 문서를 기준으로 정리한 단계별 절차입니다. 비공식 출처에만 있는 내용은 따로 표시했습니다.

| 순서 | 사람인 (1순위) | 고용24 (2순위) | 로켓펀치 (3순위) |
|---|---|---|---|
| 0. 준비 | 앱 배포 URL 또는 GitHub 저장소 URL, 50자 이상의 구체적 사용 목적(예: "개인 구직용 비상업 추천 앱, 원문 링크 제공, 재배포 없음") | 기업회원 가입 요건 확인. 비사업자 가능 여부를 1577-7114에 문의 | 로켓펀치 계정 |
| 1 | [oapi.saramin.co.kr/join](https://oapi.saramin.co.kr/join)에서 이메일 인증 후 이름, 학교명/전공명(또는 회사명), 전화번호, API 사용 URL, 사용 목적 입력 | [work24.go.kr](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)에서 회원가입(기업회원) 후 로그인 | [developers.rocketpunch.com/apps/new](https://docs.rocketpunch.com/openapi/start-quickstart.md)에서 로그인하고 앱 등록(App Key 방식 선택. 생성 후 변경 불가) |
| 2 | 승인 메일을 기다림. 승인 후에만 로그인 가능 ([guide/1](https://oapi.saramin.co.kr/guide/1)) | "OPEN-API 서비스 소개 및 신청" 메뉴에서 채용정보 API 신청(사용 목적·활용 방안 기재) | 앱 등록이나 앱 상세 화면에서 "채용공고 조회 사용" 요청 |
| 3 | [Application] > [앱 등록] | 담당자 심사 후 인증키 발급(비공식 자료는 최대 약 5영업일) | 관리자 승인을 기다림(승인 전에는 공고 조회 불가) |
| 4 | [Application] > [내 앱리스트]에서 access-key 확인 | 개발명세서대로 `authKey`를 **쿼리 파라미터**로 전달(헤더 방식이라는 블로그 설명은 공식 명세와 다름) ([명세](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)) | `X-RP-API-Key` 헤더로 호출. Secret은 한 번만 표시되므로 즉시 보관 |
| 5 | `access-key` 파라미터와 `Accept: application/json`으로 호출. 하루 500회 쿼터 카운터를 둠 | XML 파싱. `regDate`/`smodifyDtm` 기준으로 증분 수집 | 429 응답과 `Retry-After`를 처리하고 `X-RP-RateLimit-Remaining` 헤더를 감시 |

모든 키는 `application.yml`에 직접 쓰지 말고 환경변수로 주입해야 합니다. 사람인은 키 공유를 금지하고 ([caution](https://oapi.saramin.co.kr/caution)), 고용24는 키 양도를 금지합니다 ([소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)). 공개 저장소에 키가 노출되면 계정 해지 사유가 됩니다. 잡코리아는 승인 가능성이 낮더라도 api@jobkorea.co.kr로 문의해 둘 만합니다. 원티드는 사업자등록번호 없이는 신청 자체가 막혀 있습니다 ([apply](https://openapi.wanted.jobs/apply/)).

## 크롤링 대신 링크 저장, 공공 CSV로 빈칸을 채운다

원티드, 점핏, 잡코리아(미승인 시)는 **사용자가 직접 원문 URL을 저장하는 방식**으로 대체해야 합니다. 사용자가 공고 URL을 붙여넣으면 앱은 URL, 사용자가 입력한 제목·회사명·마감일, 메모만 저장하고 본문은 저장하지 않습니다. 이 방식은 앱이 서버에서 자동 요청을 보내지 않으므로 원티드 약관 제19조⑦의 봇 수집 금지에 걸리지 않습니다 ([terms](https://www.wanted.co.kr/terms)). 공고 본문을 복제하지도 않으므로 사람인 계열 약관 제19조④의 복제 금지도 피합니다 ([약관](https://www.saramin.co.kr/zf_user/help/terms-of-service/person)). 서버가 URL을 받아 페이지를 대신 가져와 파싱하는 기능은 넣지 말아야 합니다. 사용자가 시킨 것이라도 그 순간 자동 수집이 됩니다. 점핏은 사람인 측에 두 가지를 문의할 가치가 있습니다. 사람인 API에 점핏 공고가 포함되는지, 그리고 개인 비상업 사용이 가능한지입니다.

공공 소스는 키 없이 또는 쉽게 쓸 수 있다는 점이 장점입니다. 다만 대부분 실시간 API가 아니라 **파일데이터(CSV)**입니다. ALIO 기반 재정경제부 공공기관 채용정보는 **370개 공공기관**의 공고·모집분야·인원·자격·전형일정을 담고 있습니다. "이용허락범위 제한 없음"이고, 갱신은 수시(자동 갱신), 최종수정일은 2025-08-25입니다 ([data.go.kr 15050508](https://www.data.go.kr/data/15050508/fileData.do)). 서울시 일자리포털 채용 정보는 **공공누리 제1유형(출처표시)** CSV입니다. 기업명, 구인제목, 학력·경력, 고용형태, 근무지, 급여, 마감일을 제공하며 최종수정일은 2025-12-04입니다 ([data.go.kr 15119418](https://www.data.go.kr/catalog/15119418/fileData.json)). 두 데이터 모두 최종수정일이 오래되었으므로, 실제 최신 공고가 들어오는지 먼저 확인해야 합니다. 실시간 API로는 서울교육일자리포털 채용공고 API(REST/JSON, `updatedAfter` 지원)가 있습니다 ([data.go.kr 15178506](https://www.data.go.kr/data/15178506/openapi.do)). 일간 갱신되는 서울시 사회복지시설 구인정보도 있습니다 ([data.seoul.go.kr OA-23027](https://data.seoul.go.kr/dataList/OA-23027/S/1/datasetView.do)). 다만 둘 다 교육·복지 분야에 한정됩니다. 나라일터와 잡알리오 자체 Open API는 확인 불가입니다.

정리하면 수집 우선순위는 다음과 같습니다. 사람인 API(주 소스)를 먼저 붙이고, 고용24 API(승인 시)를 그다음에 둡니다. 이어서 ALIO·서울시 CSV(주기적 다운로드)를 넣고, 로켓펀치 API(일 100건 보조)를 그 뒤에 둡니다. 원티드·점핏·잡코리아는 사용자 링크 저장으로 처리합니다. 이 순서는 데이터 규모와 승인 확실성, 약관 위험을 함께 고려한 결과입니다.

## Conclusion

이 조사로 바뀐 핵심 인식은 두 가지입니다. 첫째, **"공개 페이지라서, robots.txt가 막지 않아서 수집해도 된다"는 판단은 한국 채용 플랫폼에서 성립하지 않습니다.** 막는 장치는 robots.txt가 아니라 약관의 복제·제3자 제공 금지 조항과 Cloudflare 같은 기술적 차단에 있습니다. 둘째, 개인 개발자에게 가장 큰 장벽은 기술이 아니라 **신청 자격**입니다. 원티드는 사업자번호, 고용24는 기업회원, 잡코리아는 공공기관·학교를 요구합니다. 그래서 설계는 "어떤 사이트를 긁을까"가 아니라 "어떤 키가 승인되느냐에 따라 어댑터를 켜고 끈다"는 구조여야 합니다. `JobSourceAdapter` 구현체를 사람인 하나로 시작하고, 승인이 나는 순서대로 고용24와 로켓펀치 구현체를 추가하는 것이 맞습니다.

법적 위험을 낮추는 마지막 원칙도 있습니다. 앱을 본인 전용 비공개 서비스로 유지하는 것입니다. 로켓펀치 포털은 채용정보를 외부에 제공하면 **직업안정법상 직업정보제공사업 신고 대상**이 될 수 있고, API 승인이 그 신고를 대체하지 않는다고 경고합니다 ([developers](https://developers.rocketpunch.com/)). 이 경고는 로켓펀치뿐 아니라 어느 소스에서 받은 공고든 타인에게 보여 주는 순간 적용될 수 있습니다. 따라서 다중 사용자 공개 서비스로 확장할 계획이라면 관할 고용노동관서 확인이 선행되어야 합니다.

## 2026-12-20 재확인: 로켓펀치 (구현 기준)

사람인 Open API 키 발급이 어려워 로켓펀치를 첫 실제 소스로 구현했다(`RocketpunchJobAdapter`). 구현 직전에 공식 문서를 다시 읽어 확인한 내용:

- Base `https://openapi.rocketpunch.com`, 목록 `GET /v1/jobs`, 상세 `GET /v1/jobs/{jobId}`. 앞에서 적은 `/v1`·`/api/v1` 혼재는 현재 문서에 없음. OpenAPI 버전은 `1.0 beta`
- 인증: `X-RP-API-Key: rp_app_...` 헤더 하나. secret(`rp_sec_`)은 OAuth용이라 수집에는 필요 없음
- **채용공고 조회는 관리자 승인 필요**(빠른 시작 문서는 "승인 불필요"라고 해서 문서끼리 다름). 승인 전에는 `403 A0003`
- 한도는 **반환된 공고 수** 기준: 기본 분당 10, 시간당 30, 일 100건(승인된 앱별로 다를 수 있음). 목록 10건 = 10, 상세 1건 = 1, 다시 조회해도 차감. 초과 시 `429 C0010` + `Retry-After`. 한국 시간 달력 구간
- 목록은 모집 중 공고만, `pageSize` 1~10, `sort=DATE_DESC` 최신순. **증분 수집 파라미터 없음**
- 목록에는 본문·기술·지역·급여·학력이 없음. 상세에 `description`/`duty`/`minimumQualification`/`preferredQualification`, `endAt`(UTC, null=상시), `createdAt`, `status`(published/finish), `hiring`
- 이용약관(저장·출처 표시)은 확인하지 못함. 화면에 출처 "로켓펀치"를 표시하고 원문 `webUrl`로 연결

구현 방식: 실행마다 최신 1페이지(10건)를 읽고 새 공고만 상세 조회(최대 20건/실행). 목록 직후 분당 한도 때문에 61초 기다린 뒤 상세를 부른다. 자동 수집 3회 = 하루 최대 60건.
