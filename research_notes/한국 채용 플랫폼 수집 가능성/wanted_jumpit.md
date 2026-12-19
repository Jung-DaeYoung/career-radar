# 원티드(Wanted) / 점핏(Jumpit) 채용공고 데이터 접근 정책 조사

조사일: 2026-12-19. 공개 페이지만 열람함(로그인, 공고 목록 크롤링, 우회 없음). 출처가 없는 항목은 '확인 불가'로 표시.

## 원티드 (wanted.co.kr): 9개 항목

### Takeaway
원티드는 공식 Open API(openapi.wanted.jobs)를 운영하고 채용공고(Jobs)와 회사(Companies) 데이터를 제공한다. 그러나 신청서에 사업자등록번호와 회사명이 필수이고, "개인 사용자의 신청"은 제공이 어려운 경우로 명시되어 있다. 따라서 개인 비상업 프로젝트로는 사실상 발급받을 수 없다. 이용약관도 무단 자동수집, 상업적 이용, 제3자 제공을 금지한다.

### Cited Findings
1. **공식 API 제공: 있음.** 개발자 포털에는 "원티드 채용 데이터를 내 서비스에서 바로 활용하세요."라고 적혀 있다. 제공 범위는 Jobs(공고 목록. 정렬, 경력, 회사 규모, 스킬, 직군, 직무 필터), Companies(회사 상세와 그 회사의 공고), Tags(직군, 직무, 스킬 목록), Search(회사 검색), Stat(지원 현황), AI(별도 문의), ATS(채용솔루션 고객만)이다. API V1과 V2 문서 경로(/api-docs/v1/, /api-docs/v2/)가 있다. — [openapi.wanted.jobs](https://openapi.wanted.jobs/)
2. **개인 신청: 불가.** 신청 페이지는 제공이 어려운 경우로 "개인 사용자의 신청", "영업, 통계, 시장 조사 등 채용 연동과 관련 없는 목적", 교육·연구 목적(대학 연구, 교육기관, 부트캠프)을 든다. 또한 "회사 이메일 주소로 신청해 주세요."라고 안내한다. — [openapi.wanted.jobs/apply/](https://openapi.wanted.jobs/apply/)
3. **키 발급 조건과 절차**
   - (1) API 문서에서 연동 범위를 확인한다.
   - (2) 인증 신청: "채용공고 수집 KEY 발급 신청"(/apply/) 또는 "ATS 연동 KEY 발급 신청"(/apply/?type=ats)을 고른다.
   - (3) 신청서 필수 항목은 이름, 이메일, 전화번호, **사업자등록번호**, **회사명**, **서비스 URL**이다. 추천인은 선택 항목이다. 권한(AI/Companies/Jobs/Tags/Search/Stat)은 필요한 것만 체크한다.
   - (4) "접수 후 3일 이내 인증키를 메일로 전달"한다. 다른 곳에는 "3 영업일"로 적혀 있어 표기가 일관되지 않다.
   - (5) 테스트용과 실서비스용 인증 정보가 함께 발급된다.
   - 출처: [openapi.wanted.jobs](https://openapi.wanted.jobs/), [/apply/](https://openapi.wanted.jobs/apply/)
4. **개인·비상업 프로젝트 사용: 불가로 판단.** 근거는 위 2번(개인 신청 제외, 교육·연구 목적 제외)이다. — [openapi.wanted.jobs/apply/](https://openapi.wanted.jobs/apply/)
5. **이용약관과 데이터 이용 범위.** 개인회원 이용약관은 2026-12-10 시행본이다.
   - 제19조②: "서비스를 이용하여 얻은 정보를 회사의 사전 동의 없이 복사, 복제, 번역, 출판, 방송 기타 방법으로 상업적으로 사용하거나 제3자에게 제공할 수 없다"
   - 제19조③(아): "사이트의 정보 및 서비스를 이용한 영리행위" 금지
   - API 자체의 별도 이용약관 페이지는 포털에서 찾지 못함(확인 불가).
   - 출처: [wanted.co.kr/terms](https://www.wanted.co.kr/terms)
6. **robots.txt.**
   - `User-agent: *` 기준으로 다음을 Disallow한다.
     - `/api/`, `/sns-api/`
     - `/login/`, `/invite/`, `/bookmark/`, `/password/`, `/profile/`, `/matched/`, `/my/`
     - `/dashboard/`(일부 예외), `/matchup/`(intro 제외), `/referral/`, `/cv/`(intro 제외)
     - `/ai/career-news`, `/company-list`, `/yo/`, `/typetest/quiz`, `/events/*/register`
     - `/search`(주석: 검색 조합이 무한 URL을 생성해 크롤 예산을 낭비함, WRP-2635)
     - `.pdf`, `.xls`
   - 공고 상세 경로(`/wd/`)는 Disallow 목록에 없다.
   - `Sitemap: https://www.wanted.co.kr/sitemap.xml`
   - 참고: fetch 도구가 원문 전체 인용을 거부해 위 내용은 요약 형태다. 경로 목록은 원문 그대로다.
   - 출처: [wanted.co.kr/robots.txt](https://www.wanted.co.kr/robots.txt)
7. **공개 페이지 자동수집 허용 여부: 약관상 제한.**
   - 제19조⑦: 회사의 허가 없이 봇, 스파이더, 스크래퍼 등 자동화 도구로 "서비스에 게재된 다른 회원의 아이디(ID), 게시물 등을 수집"하는 행위를 금지한다. "Captcha를 외부 솔루션 등을 통해 우회하거나 무력화하는 행위"도 금지한다.
   - 제19조⑥: "자동화된 수단을 활용하는 등 서비스의 기능을 비정상적으로 이용"한 경우 회사가 제한할 수 있다.
   - 내부 API 경로(`/api/`)는 robots.txt에서 Disallow 대상이다.
   - 출처: [wanted.co.kr/terms](https://www.wanted.co.kr/terms), [robots.txt](https://www.wanted.co.kr/robots.txt)
8. **상업적 이용·재배포 제한: 있음.** 제19조②, ③(아)에 해당한다(5번 참고). API 신청 단계에서도 "영업, 통계, 시장 조사" 목적은 제공이 어렵다고 명시한다. — [terms](https://www.wanted.co.kr/terms), [/apply/](https://openapi.wanted.jobs/apply/)
9. **갱신 주기·호출 제한: 확인 불가.** 포털 메인과 신청 페이지에 rate limit이나 갱신 주기에 대한 언급이 없다. /api-docs/v1/은 본문이 렌더링되지 않아(JS 기반으로 추정) 내용을 확인하지 못했다. — [openapi.wanted.jobs](https://openapi.wanted.jobs/), [api-docs/v1](https://openapi.wanted.jobs/api-docs/v1/)
- **RSS: 확인 불가.** 검색으로는 공식 RSS 피드를 찾지 못했다.
- 원티드 개인정보처리방침(2026.07.16본)에 "openAPI 서비스 연동" 관련 보유 기간 항목이 있다. 이는 Open API가 운영 중이라는 간접 근거다. — [wanted.co.kr/privacy](https://www.wanted.co.kr/privacy)

### Inferences
- 개인 Spring 앱에서 원티드 공고를 합법적으로, 안정적으로 수집할 경로는 현재 없다고 보는 것이 안전하다. 공식 API는 사업자만 신청할 수 있고, 크롤링은 약관 제19조⑦과 충돌할 소지가 있다.
- robots.txt가 `/wd/`를 막지 않는 것은 검색엔진 색인을 위한 것이다. 이를 약관상 자동수집 허가로 볼 수는 없다.
- 차선책: 사용자가 원티드 공고 URL을 직접 붙여넣으면 앱은 링크와 메타만 저장하는 방식이 있다. 또는 원티드를 수집 대상에서 제외한다.

### Gaps
- API 호출 한도, 데이터 갱신 주기, API 전용 이용약관(출처 표기 의무 등)은 문서 본문을 열람하지 못해 확인하지 못했다.
- 신청서의 사업자등록번호가 개인사업자도 허용하는지는 확인 불가다.
- robots.txt 원문 전체를 그대로 인용하지는 못했다(도구 제약).

## 점핏 (jumpit.saramin.co.kr): 9개 항목

### Takeaway
점핏 전용의 공개 Open API는 찾지 못했다. 점핏은 사람인이 운영하며, 사람인 개인회원 약관(2026-01-22 시행)이 점핏을 적용 대상 서비스로 명시한다. 사람인 Open API(oapi.saramin.co.kr)는 "사람인에 등록된 채용정보"를 제공한다고만 되어 있고 점핏 공고 포함 여부는 언급이 없다(확인 불가). robots.txt는 공개 공고 경로를 막지 않지만, 약관은 정보의 복제·제3자 제공과 영리행위를 금지한다.

### Cited Findings
1. **공식 API 제공: 점핏 전용 API는 확인 불가(찾지 못함).** 사람인 Open API는 "사람인 API는 채용정보 데이터를 제공받을 수 있는 개발자를 위한 인터페이스입니다."라고 소개한다. 채용공고 API, 공고번호 검색 API, 코드표(근무형태, 학력, 연봉, 지역, 업종, 직종)를 제공한다. 페이지에 점핏 언급은 없다. — [oapi.saramin.co.kr](https://oapi.saramin.co.kr/)
   - 사람인 job-search API 문서는 검색 대상을 "사람인에 등록된 채용정보"로 적고 있다. 응답의 url은 사람인 relay 페이지(utm_source=job-search-api)를 가리킨다. 점핏은 언급되지 않는다. — [oapi.saramin.co.kr/guide/job-search](https://oapi.saramin.co.kr/guide/job-search)
2. **개인 신청 가능 여부: 부분 확인.** 사람인 API는 "API 이용신청 및 승인 과정을 거친 후 사용"할 수 있다고 한다. 개인 신청이 가능한지에 대한 명시는 페이지에서 찾지 못했다(확인 불가). — [oapi.saramin.co.kr](https://oapi.saramin.co.kr/)
3. **키 발급 절차: 확인 불가.** "access-key 발급받기" 가이드 메뉴는 있으나 본문을 가져오지 못했다(/guide/v1/guide, /guide/v1/access-key 모두 404). 요청 시 `access-key` 파라미터가 필수다. — [oapi.saramin.co.kr](https://oapi.saramin.co.kr/), [guide/job-search](https://oapi.saramin.co.kr/guide/job-search)
4. **개인·비상업 사용: 확인 불가.** 사람인 API 페이지에는 명시가 없다. 점핏 데이터는 애초에 API로 받을 수 있는지조차 확인되지 않는다.
5. **이용약관과 데이터 이용 범위.** 점핏 웹의 약관 링크는 사람인 약관(saramin.co.kr/zf_user/help/terms-of-service)으로 연결된다. — [jumpit.saramin.co.kr/terms](https://jumpit.saramin.co.kr/terms)
   - 사람인 개인회원 약관(2026-01-22 시행) 제2조②는 적용 서비스로 "사람인, 연봉계산기, 점핏 등"을 든다.
   - 제19조④: 회사의 사전동의 없이 "복사, 복제, 번역, 출판, 방송 기타의 방법으로 사용하거나 이를 타인에게 제공할 수 없습니다"
   - 제19조⑤: "본 서비스를 구직 이외의 목적으로 사용할 수 없으며". 같은 항 8호는 "사이트의 정보 및 서비스를 이용한 영리 행위"를 금지한다.
   - 제20조③3: "본 서비스에서 제공되는 정보를 유용하였을 때" 이용 제한 사유가 된다.
   - 출처: [saramin.co.kr 개인회원 약관](https://www.saramin.co.kr/zf_user/help/terms-of-service/person)
6. **robots.txt 원문(전문)**
   ```
   # robots.txt for https://jumpit.saramin.co.kr
   User-agent: Mediapartners-Google
   Disallow:
   User-agent: ia_archiver
   Disallow:
   User-agent: AdsBot-Google
   Disallow:
   User-agent: AdsBot-Google-Mobile
   Disallow:
   User-agent: GPTBot
   Disallow: /
   User-agent: *
   Disallow: /resumes
   Disallow: /resume/
   Disallow: /myjumpit
   Disallow: /applications-status/
   Disallow: /celebrate
   Disallow: /scraps
   Disallow: /account
   Disallow: /notifications
   Disallow: /mypassword
   Disallow: /leave
   Disallow: /auth/
   Disallow: /mobile/
   Disallow: /hello
   Allow:    /event/for-develop
   Allow:    /book-concert
   Sitemap: https://jumpit.saramin.co.kr/sitemap.xml
   ```
   공고 경로(`/position/` 등)는 `*`에 대해 Disallow 대상이 아니다. GPTBot은 전면 차단된다. — [jumpit robots.txt](https://jumpit.saramin.co.kr/robots.txt)
7. **공개 페이지 자동수집 허용 여부: 약관에 명시적 크롤링 금지 조항은 없음.**
   - 사람인 약관에는 크롤링, 스크래핑, 로봇을 직접 언급하는 조항이 없다.
   - 가장 가까운 조항은 제19조⑤7호("서비스의 안정적인 운영에 지장을 주거나 줄 우려가 있다고 판단되는 행위")다.
   - 제19조④(복제·제공 금지)와 ⑤(구직 외 목적 사용 금지)는 수집 데이터를 저장하거나 재노출하는 데 제약이 된다.
   - 출처: [사람인 약관](https://www.saramin.co.kr/zf_user/help/terms-of-service/person)
8. **상업적 이용·재배포 제한: 있음.** 제19조④, 제19조⑤8호에 해당한다. — [사람인 약관](https://www.saramin.co.kr/zf_user/help/terms-of-service/person)
9. **갱신 주기·호출 제한: 확인 불가.** 사람인 job-search 문서는 오류코드 4번 "일일 최대 요청 가능 횟수 초과"만 정의한다. 구체적인 수치는 페이지에 없다. 점핏 갱신 주기는 정보가 없다. — [guide/job-search](https://oapi.saramin.co.kr/guide/job-search)
- **RSS: 확인 불가.** 점핏 RSS에 대한 공식 근거를 찾지 못했다.

### Inferences
- 사람인 API의 검색 범위가 "사람인에 등록된 채용정보"로 되어 있으므로, 점핏 전용 공고는 포함되지 않을 가능성이 있다. 다만 공식 확인이 아닌 추정이다. 같은 기업이 두 플랫폼에 동시 게재한 경우에는 사람인 공고로 잡힐 수 있다.
- 점핏 robots.txt는 일반 크롤러에 공고 경로를 열어 두었다. 하지만 약관의 "구직 이외 목적 사용 금지"와 "복제·타인 제공 금지"를 고려해야 한다. 개인 추천 앱이라도 공고 본문을 저장하고 재노출하는 것은 위험하다. 링크, 제목 등 최소 메타만 저장하고, 낮은 빈도로, 사전에 사람인 측에 문의하는 것이 안전하다.
- 실무 권장: 사람인 Open API의 승인을 먼저 시도한다(사람인 데이터 확보). 점핏은 사람인 고객센터나 API 담당에 점핏 공고 포함 여부와 개인 비상업 사용 가능 여부를 직접 문의한다.

### Gaps
- 점핏 전용 API 존재 여부: 공식 문서나 공지를 찾지 못했다.
- 사람인 API에 점핏 공고가 포함되는지: 공식 문서에 언급이 없다.
- 사람인 API의 개인 신청 가능 여부, 발급 절차 상세, 일일 호출 한도 수치, 출처 표기 의무: 가이드 본문과 "서비스 이용자 주의사항" 페이지를 열람하지 못했다.
- 점핏 sitemap.xml 내용은 미확인이다(공고 목록 크롤링 금지 제약으로 열람하지 않음).
