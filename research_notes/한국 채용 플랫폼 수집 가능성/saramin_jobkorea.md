# 사람인(Saramin)·잡코리아(JobKorea) 채용공고 데이터 수집 정책

조사 시점: 2026-12-19. 공개 페이지만 열람했습니다. 로그인, 목록 크롤링, 보호장치 우회는 하지 않았습니다. robots.txt 원문은 curl로 직접 받았습니다.

## 1) 사람인 — 공식 Open API(oapi.saramin.co.kr)와 9개 항목

### Takeaway
사람인 채용정보 API는 2026-12 기준으로 문서가 운영되고 있고 신청 페이지도 열려 있습니다. 이용신청 후 승인을 받아야 access-key가 나옵니다. 호출은 하루 최대 500회입니다. API를 재판매하거나 이용료를 받는 행위는 금지됩니다. 출처 표시나 로고 의무는 문서에 명시되어 있지 않습니다. 개인·비상업 프로젝트에 가장 현실적인 공식 경로입니다.

### Cited Findings
- **(1) 공식 API 제공 여부: 제공함.** 문서에 "사람인 API는 채용정보 데이터를 제공받을 수 있는 개발자를 위한 인터페이스입니다", "이용을 원하신다면 API 이용신청 및 승인 과정을 거친 후 사용하실 수 있습니다"라고 되어 있습니다. 엔드포인트는 채용공고 검색(/job-search)과 공고 ID 검색(/job-search-id)이고, 코드표(근무형태·학력·연봉, 지역, 업종, 직무)와 변경 공지 페이지도 있습니다. — [사람인 API 메인](https://oapi.saramin.co.kr/)
- **(2) 개인 신청 가능 여부:** 신청 폼 항목은 이메일(인증), 이름, **회사명/학교명**, 부서명/전공명, 전화번호, **API 사용 URL**, **사용 목적(50자 이상)**, 비밀번호입니다. 개인과 법인을 구분하는 항목은 없습니다. 학교명/전공명 칸이 있어 학생이나 개인도 신청할 수 있는 형태입니다. — [사람인 API 이용신청](https://oapi.saramin.co.kr/join)
- **(3) 키 발급 절차** — [access-key 발급 가이드](https://oapi.saramin.co.kr/guide/1), [API 사용안내](https://oapi.saramin.co.kr/guide/info)
  1. /join에서 이용신청서를 제출합니다("키를 발급 받기 전에 이용신청 후 승인을 받으셔야 진행 하실 수 있습니다").
  2. 승인 메일을 받습니다("이용신청 승인 후 로그인이 가능합니다").
  3. 로그인한 뒤 [Application] > [앱 등록]에서 앱을 등록합니다.
  4. [Application] > [내 앱리스트]에서 앱 이름을 누르면 access-key가 보입니다.
  5. 요청할 때 `access-key` 파라미터를 함께 보냅니다(필수). 응답 형식은 Accept 헤더로 `application/json` 또는 `application/xml`을 고릅니다. — [채용공고 검색 API](https://oapi.saramin.co.kr/guide/job-search)
  - 승인 기준과 심사 소요기간은 문서에 없습니다.
- **(4) 개인·비상업 프로젝트 사용:** 비상업 사용을 막는 조항은 찾지 못했습니다. 금지 대상은 유료화와 재판매입니다. — [서비스 이용자 주의사항](https://oapi.saramin.co.kr/caution)
- **(5) 이용약관과 데이터 범위**
  - API: 사람인이 제공하는 채용정보 범위 안에서만 쓸 수 있는 제한적 이용권입니다. 다음 행위가 금지됩니다.
    - API 소스코드 복제·수정·2차 저작물 작성
    - API 재판매 또는 이용료 부과
    - API로 얻은 이익(트래픽 증대 등)에 대한 과금
    - 이용자에게서 유·무상 대가를 받는 행위
    - 정보 제공자나 제휴관계를 오인하게 하는 행위
    - 허위·도용 정보로 가입하는 행위
    - ID나 access-key를 타인과 공유하는 행위
  - 위반하면 계정이 해지될 수 있습니다. — [주의사항](https://oapi.saramin.co.kr/caution), [이용신청 약관](https://oapi.saramin.co.kr/join)
  - 신청자 정보 보유기간: "이용신청 승인 후 1년, 제휴 시 서비스 이용 종료 까지". — [이용신청](https://oapi.saramin.co.kr/join)
  - 사이트 개인회원 이용약관(2026-01-22 시행) 제19조:
    - ④ "서비스를 이용하여 얻은 정보를 회사의 사전동의 없이 복사, 복제, 번역, 출판, 방송 기타의 방법으로 사용하거나 이를 타인에게 제공할 수 없습니다"
    - ⑤ "구직 이외의 목적으로 사용할 수 없으며"
    - ⑤-7 "서비스의 안정적인 운영에 지장을 주거나 줄 우려가 있다고 판단되는 행위"
    - ⑤-8 "사이트의 정보 및 서비스를 이용한 영리 행위"
    - 크롤링이나 스크래핑을 직접 언급하는 문구는 없습니다. — [사람인 개인회원 이용약관](https://www.saramin.co.kr/zf_user/help/terms-of-service)
- **(6) robots.txt 원문 발췌** — [https://www.saramin.co.kr/robots.txt](https://www.saramin.co.kr/robots.txt)
  ```
  User-agent: GPTBot
  Disallow: /
  User-agent: Bytespider
  Disallow: /
  User-agent: *
  Disallow: /zf_user/jobs/recent-contents/company
  Disallow: /zf_user/recruit/recruit-posting/
  Disallow: /recruit/recruit_view.php
  Disallow: /zf_user/recruit/view/
  Allow   : /zf_user/jobs/view/popup
  Allow   : /zf_user/jobs/relay/recruit-view
  Disallow: /zf_user/jobs/view/etc
  Disallow: /zf_user/jobs/view*innerCampaign=headhuntingView
  Disallow: /zf_user/persons/
  Disallow: /zf_user/company/
  Allow:    /zf_user/company-info/
  Disallow: /helpdesk/
  Sitemap: https://www.saramin.co.kr/sitemap.xml
  Sitemap: https://www.saramin.co.kr/sitemapindex.xml
  ```
  - 전체 86줄입니다. Crawl-delay 지시는 없습니다.
- **(7) 공개 웹페이지 자동수집:** robots.txt는 일부 경로만 막고, 일반 공고 상세 경로(`/zf_user/jobs/view`)와 목록 경로는 명시적으로 막지 않습니다. 다만 약관 제19조 ④·⑤가 사전동의 없는 정보 복제·제공, 구직 외 목적 사용, 운영 방해 행위를 금지합니다. — [robots.txt](https://www.saramin.co.kr/robots.txt), [이용약관](https://www.saramin.co.kr/zf_user/help/terms-of-service)
- **(8) 상업적 이용과 재배포:** API는 재판매, 이용료 부과, 대가 수취가 금지됩니다([주의사항](https://oapi.saramin.co.kr/caution)). 사이트 정보는 사전동의 없이 복제하거나 타인에게 제공할 수 없고, 영리 행위도 금지됩니다([이용약관](https://www.saramin.co.kr/zf_user/help/terms-of-service)).
- **(9) 호출 제한과 갱신**
  - 하루 최대 500회입니다("채용정보 API는 1일 최대 500회 호출 가능합니다"). 초과하면 에러코드 4("일일 최대 요청 가능 횟수 초과")가 반환됩니다. — [API 사용안내](https://oapi.saramin.co.kr/guide/info), [job-search](https://oapi.saramin.co.kr/guide/job-search)
  - 호출 1회당 `count`는 기본 10, 최대 110입니다. `start`는 0부터 시작합니다. — [job-search](https://oapi.saramin.co.kr/guide/job-search)
  - 초당·분당 제한과 데이터 갱신 주기는 문서에 없습니다.
- **응답 필드(job-search)** — [job-search 가이드](https://oapi.saramin.co.kr/guide/job-search)
  - 목록 정보: `jobs.count/start/total`
  - 공고 기본: `id`, `url`(`utm_source=job-search-api` 추적 파라미터 포함), `active`(1 진행중, 0 마감)
  - 기업: `company.name`, `company.detail.href`
  - 직무 상세(`position`): `title`, `location`(code/name), `job-type`, `industry`, `job-mid-code`, `job-code`, `experience-level`(code/min/max/name), `required-education-level`
  - 기타: `keyword`, `salary`(code/name)
  - 마감: `expiration-timestamp`, `expiration-date`, `close-type`(1 접수마감일, 2 채용시, 3 상시, 4 수시)
  - 날짜: `posting-timestamp`, `posting-date`, `modification-timestamp`, `opening-timestamp`
  - 옵션: `read-cnt`, `apply-cnt`, `industry-keyword-code`, `job-code-keyword-code`
  - 검색 파라미터: `keywords`, `loc_cd`, `ind_cd`, `job_cd`, `job_type`, `edu_lv`, `published_min/max`, `updated_min/max`, `deadline`, `sort`, `sr=directhire` 등
  - 와일드카드와 AND/OR 검색은 지원하지 않습니다.

### Inferences
- 하루 500회 × 최대 110건이면 이론상 하루 약 55,000건을 조회할 수 있습니다. 개인 추천 앱이라면 `updated_min` 기준 증분 수집(예: 1~수 시간 간격)으로 충분할 것으로 보입니다.
- 신청 폼이 "API 사용 URL"을 요구합니다. 따라서 배포 URL이나 GitHub 저장소 URL과 구체적인 사용 목적(50자 이상)을 준비하는 것이 좋겠습니다.
- 출처 표시 의무 조항은 없습니다. 다만 "정보 제공자 오인 금지" 조항이 있으므로 "출처: 사람인"을 표기하고 원문 `url`로 링크하는 것이 안전합니다.
- 웹 크롤링은 robots.txt만 보면 일부 가능해 보입니다. 하지만 약관의 복제·제공 금지 조항과 충돌할 여지가 크므로 공식 API 사용을 권장합니다.

### Gaps
- 승인 기준, 거절 사례, 심사 소요기간: 확인 불가(공식 문서에 없고, 개인 신청 후기도 검색되지 않았습니다).
- 2026년 현재 신규 신청이 실제로 승인되는지: 확인 불가. 신청 페이지는 열려 있지만 승인 여부는 직접 신청해 봐야 알 수 있습니다.
- 데이터 갱신 주기와 초당 요청 제한: 확인 불가.
- 로고나 출처 표시 의무: 문서상 없음, 별도 가이드도 확인 불가.
- API 데이터를 저장·캐싱할 수 있는 기간: 확인 불가(조항 없음).

## 2) 잡코리아 — 채용정보 API(제휴형)와 9개 항목

### Takeaway
잡코리아 API는 "공공기관 또는 학교"를 주 대상으로 하는 신청·승인형 서비스입니다. 개인과 일반 기업은 내부 검토 후 제공 여부가 결정되고, 운영 중인 사이트와 명확한 사용 목적이 필요합니다. 개인 프로젝트로 승인받을 가능성은 낮아 보이지만, 공식적으로 불가하다고 명시되어 있지는 않습니다.

### Cited Findings
- **(1) 공식 API 제공 여부:** 채용정보 API, 신입사원 API, 공채달력(iframe)을 제공합니다. — [잡코리아 API 안내](https://www.jobkorea.co.kr/service/api)
- **(2) 개인 신청 가능 여부:**
  - 안내 문구: "공공기관 또는 학교를 대상으로 제공하는 서비스입니다."
  - 개인이나 일반 기업은 내부 검토 후 제공 여부가 결정됩니다.
  - 사이트가 오픈되지 않았거나 사용 목적이 불분명하면 제공이 어렵습니다.
  - 출처: [잡코리아 API 안내](https://www.jobkorea.co.kr/service/api)
- **(3) 발급 절차** — [잡코리아 API 안내](https://www.jobkorea.co.kr/service/api)
  1. "신청하기"로 신청서를 제출합니다. 필수 기재 항목은 "실제 사용하는 이용기관 및 관리 업체, 서버 정보, 오픈 일, 사용목적 등"입니다.
  2. 내부 검토와 승인을 거칩니다.
  3. 요청 IP를 등록합니다.
  4. 고유 호출 링크(API 주소)와 가이드를 받습니다.
  - 사이트 1개 기준으로 적용됩니다. 문의처는 api@jobkorea.co.kr입니다.
  - 키 방식이 아니라 IP 등록 + 고유 URL 방식입니다.
- **(4) 개인·비상업 사용:** 우선 대상이 아니며, 내부 검토 대상입니다. — [API 안내](https://www.jobkorea.co.kr/service/api)
- **(5) 약관과 데이터 범위**
  - API 제공 데이터: "채용기업명, 채용정보 제목, 직무·산업, 근무지역, 자격요건, 급여정보, 상세요강 URL 등". 태그, 이미지, Flash는 포함되지 않으므로 상세요강은 잡코리아 URL로 열람해야 합니다. 웹사이트 외에 모바일 앱, 스마트TV 앱, 키오스크에서도 쓸 수 있습니다. — [API 안내](https://www.jobkorea.co.kr/service/api)
  - API 전용 이용약관 페이지: 확인 불가.
  - 사이트 회원약관: 알바몬에 게시된 개인회원 이용약관(2026-01-29 시행)의 제2조 ①이 "사이트"에 www.jobkorea.co.kr과 m.jobkorea.co.kr을 포함합니다. — [개인회원 이용약관(albamon.com 게시)](https://www.albamon.com/service-center/terms/member)
    - 제18조 ④ "복사, 복제, 번역, 출판, 방송 기타의 방법으로 사용하거나 이를 타인에게 제공할 수 없다"(회사 사전동의 없이)
    - 제18조 ⑤ "건전한 취업 및 경력관리 이외의 목적으로 사용해서는 안되며"
    - 제18조 ⑤-7 운영 지장 행위 금지
    - 제18조 ⑤-8 "사이트의 정보 및 서비스를 이용한 영리 행위" 금지
    - 단, 제4조 ②에 따라 개별 사이트 약관이 있으면 그 약관이 우선합니다. 잡코리아 단독 약관 원문은 이번에 확보하지 못했습니다(시도한 URL /service/policyagree는 404).
- **(6) robots.txt 원문 발췌** (헤더 "# Version: 3.0 / Desktop", "# Last updated: 2026-08-21", 전체 177줄) — [https://www.jobkorea.co.kr/robots.txt](https://www.jobkorea.co.kr/robots.txt)
  ```
  User-agent: GPTBot
  User-agent: ClaudeBot
  ... (AI 학습 크롤러 다수)
  Disallow: /

  User-agent: *
  Allow: /User/Qstn/AnswerWrite
  Allow: /User/Qstn/Index
  Disallow: /login/
  Disallow: /user/
  Disallow: /User/
  Disallow: /my/
  Disallow: /account/
  Disallow: /RecrtMng/
  Disallow: /corp/
  Disallow: /Corp/
  Disallow: /text_co/
  Disallow: /Salary/mylist
  Disallow: /Recruit/JobList/SpaceClick

  Sitemap: https://www.jobkorea.co.kr/sitemap.xml
  ```
  - CCBot, Diffbot, Scrapy, DataForSeoBot 등 알려진 스크레이퍼는 전면 차단됩니다.
  - 파일 안 주석에 "Internal search is NOT blocked here"라고 적혀 있고, 인덱스 제어는 애플리케이션 레벨에서 한다고 설명합니다.
- **(7) 공개 웹페이지 자동수집:** `User-agent: *` 규칙은 공고 상세나 검색 경로를 명시적으로 막지 않습니다. 반면 Scrapy 등 스크레이퍼 UA는 전면 차단합니다. 약관 제18조는 사전동의 없는 정보 복제·제공을 금지합니다. — [robots.txt](https://www.jobkorea.co.kr/robots.txt), [약관](https://www.albamon.com/service-center/terms/member)
- **(8) 상업적 이용과 재배포:** API 안내에는 관련 조항이 없습니다. 사이트 약관은 영리 행위와 사전동의 없는 제3자 제공을 금지합니다. — [약관](https://www.albamon.com/service-center/terms/member)
- **(9) 갱신 주기와 제한:**
  - 갱신: "2시간마다" 업데이트됩니다.
  - 공고 수: 조건을 주지 않으면 최대 100개입니다. 같은 페이지의 상품표에는 "최대 공고 수 500개"라고 되어 있어 페이지 안에서 수치가 다릅니다.
  - 신입사원 API는 개수 제한이 없지만 조건 설정은 할 수 없습니다.
  - 일일 호출 제한: 확인 불가.
  - 출처: [API 안내](https://www.jobkorea.co.kr/service/api)

### Inferences
- 개인 비상업 앱은 "우선 대상 아님"에 해당하고, IP 등록과 운영 중인 사이트가 필요합니다. 따라서 MVP 단계에서는 사람인 API를 주 소스로 쓰고, 잡코리아는 api@jobkorea.co.kr로 문의만 해 두는 방식이 현실적입니다.
- 잡코리아 robots.txt는 Scrapy 등 크롤러를 명시적으로 차단합니다. 운영자가 자동수집에 비우호적이라는 신호로 볼 수 있으므로, 직접 크롤링은 피하는 것이 좋겠습니다.

### Gaps
- 잡코리아 단독 회원약관 원문과 API 전용 약관: 확인 불가.
- 일일 호출 제한, 상업적 이용·재배포·출처 표시 조건: 확인 불가(API 안내 페이지에 없음).
- 개인 신청이 실제로 승인된 사례: 확인 불가.
- 응답 필드의 정확한 스키마(필드명): 확인 불가. 가이드는 승인 후에 제공됩니다.

## 3) 종합 비교 (career_radar 설계용)

### Takeaway
개인·비상업 Java/Spring 앱이라면 사람인 Open API(하루 500회, 승인 필요)가 사실상 유일한 공식 경로입니다. 잡코리아는 공공기관·학교 우선의 제휴형이라 개인 승인을 기대하기 어렵습니다. 두 사이트 모두 약관이 사전동의 없는 정보 복제·제공과 영리 행위를 금지하므로, 웹 크롤링은 권장하지 않습니다.

### Cited Findings
- 사람인: 이용신청 → 승인 → 앱 등록 → access-key. 하루 500회, count 최대 110, 재판매·유료화 금지. — [guide/info](https://oapi.saramin.co.kr/guide/info), [caution](https://oapi.saramin.co.kr/caution), [job-search](https://oapi.saramin.co.kr/guide/job-search)
- 잡코리아: 공공기관·학교 대상, 개인은 내부 검토. IP 등록 후 고유 URL 발급, 2시간마다 갱신. — [service/api](https://www.jobkorea.co.kr/service/api)
- 두 사이트 약관 모두 "사전동의 없이 복사·복제…타인 제공 불가"와 "영리 행위 금지" 조항을 두고 있습니다. — [사람인 약관](https://www.saramin.co.kr/zf_user/help/terms-of-service), [잡코리아/알바몬 약관](https://www.albamon.com/service-center/terms/member)

### Inferences
- 설계 권장안:
  - `JobSourceClient` 구현체는 사람인 하나로 시작합니다.
  - 스케줄러는 `updated_min` 기반 증분 수집으로 돌리고, 하루 500회 쿼터 카운터를 둡니다.
  - 공고 상세는 저장하지 않고 원문 `url`로 링크합니다. 화면에 "출처: 사람인"을 표기합니다.
  - 마감된 공고(`active=0`)는 정리합니다.
- 잡코리아는 승인을 받으면 어댑터를 추가합니다.

### Gaps
- 두 플랫폼 모두 API 데이터를 DB에 장기 저장해도 되는지 명시적 조항이 없습니다(확인 불가). 사람인 승인 과정에서 확인하는 것을 권장합니다.
