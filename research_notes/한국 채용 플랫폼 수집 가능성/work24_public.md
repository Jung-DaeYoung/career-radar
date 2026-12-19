# 고용24(Work24) 및 공공 채용 데이터 접근성 (조사일: 2026-12-19)

## 1) 공식 API 제공 여부 / 워크넷→고용24 이전 후 현재 엔드포인트

### Takeaway
제공함. 옛 워크넷 Open API는 고용24 OPEN-API로 합쳐졌다. 채용정보 API의 현재 엔드포인트는 `https://www.work24.go.kr/cm/openApi/call/wk/callOpenApiSvcInfo210L01.do`이며, 목록과 상세 조회를 하나의 URL에서 `callTp=L/D`로 나눈다.

### Cited Findings
- 고용24 OPEN-API 목록의 "고용" 분류에 채용정보, 채용행사, 공채속보, 공채기업정보, 임금체불 명단공개 사업주 여부가 있다. 그 밖에 공통코드(채용·훈련), 청년일자리강소기업, 직업정보, 직무정보 API도 제공한다 — [고용24 OPEN-API 소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)
- 채용정보 API의 Request URL은 `https://www.work24.go.kr/cm/openApi/call/wk/callOpenApiSvcInfo210L01.do`이다. 필수 파라미터는 `authKey`, `callTp`(L=목록, D=상세), `returnType`(XML), `startPage`(기본 1, 최대 1000), `display`(기본 10, 최대 100)이다 — [고용24 서비스 소개 및 신청(채용정보)](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)
- 선택 검색 파라미터로 `region`, `occupation`, `keyword`, `salTp`, `minPay`, `maxPay`, `education`, `career`, `minCareerM`, `maxCareerM`, `empTp`, `coTp`, `busino`, `regDate`, `minWantedAuthDt`, `maxWantedAuthDt`, `sortOrderBy` 등이 있다. 한 번의 요청에 직종코드를 많이 넣으면 제한될 수 있다는 안내도 있다 — [같은 페이지](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)
- 다른 API도 같은 URL 패턴을 쓴다. 예를 들어 심리검사결과 API는 `.../cm/openApi/call/wk/callOpenApiSvcInfo214D01.do`이다 — [고용24 서비스 소개(심리검사)](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000065%5E000000000000000000000000000067)
- 공공데이터포털에도 "한국고용정보원_워크넷 채용정보 채용목록 및 상세정보"가 '외부 연계' 방식으로 등록되어 있다는 검색 결과가 있다. 즉 실제 호출은 고용24로 넘어간다. 집계 페이지(wikidocs.net/475747)는 403 응답이어서 직접 확인하지 못했다 — 검색 스니펫만 확인([wikidocs](https://wikidocs.net/475747))

### Inferences
- 개인 프로젝트에서 쓸 수 있는 공식 경로는 사실상 고용24 OPEN-API 하나다. data.go.kr 항목은 고용24로 연결만 해 주는 것으로 보인다.

### Gaps
- data.go.kr의 워크넷 채용정보 항목 상세 URL과 ID는 확인 불가(집계 사이트 403, data.go.kr 검색 결과에 해당 상세 페이지 없음).

## 2) 개인 신청 가능 여부 / 4) 개인 프로젝트 사용 가능 여부

### Takeaway
공식 페이지에 "OPEN-API는 고용24 기업회원 전용 서비스"라고 적혀 있다. 개인회원은 신청할 수 없는 것으로 읽힌다. 개인 비상업 프로젝트를 허용하는지 금지하는지 명시한 공식 문구는 없다.

### Cited Findings
- "OPEN-API는 고용 24 기업회원 전용 서비스입니다. 비회원인 경우 회원가입 후 이용 가능합니다." — [고용24 OPEN-API 소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)
- 제3자 블로그(govapi.kr, 2026-05-07 수정)는 사업자등록번호가 필요하고 개인은 신청할 수 없다고 설명한다. 학교·회사·팀 명의로 신청하라고 권한다 — [govapi.kr](https://govapi.kr/employ24-api-guide/) (비공식)
- GitHub 개인 프로젝트 "work24-job-notice"는 개인 구직 목적으로 고용24 공채속보·공채기업정보·채용행사·공통코드 API를 쓴다. 다만 어떤 회원 유형으로 키를 받았는지는 적혀 있지 않다 — [GitHub](https://github.com/kimem9859-arch/work24-job-notice)

### Inferences
- 개인이 키를 받으려면 기업회원 가입 요건(사업자번호 등)을 충족해야 할 가능성이 크다. 기업회원 가입에 사업자등록번호가 필수인지는 직접 확인하지 못했다.

### Gaps
- 개인(비사업자)이 기업회원으로 가입할 수 있는지: 확인 불가(로그인 없이 공개된 페이지에 명시 없음). 고객센터 1577-7114에 문의해야 한다.
- 개인 비상업 프로젝트를 허용하는지에 대한 공식 문구: 확인 불가.

## 3) 인증키 발급 조건·절차·승인 시간

### Takeaway
절차는 회원가입(기업회원), 로그인, "OPEN-API 서비스 소개 및 신청" 메뉴에서 신청, 담당자 심사, 키 발급 순이다. 승인은 담당자가 직접 하는 수동 심사다. 공식 페이지에는 소요 시간이 없다. 비공식 블로그는 최대 약 5영업일이라고 한다.

### Cited Findings
- 순서: ① 고용24 회원가입 ② 로그인 후 "OPEN-API 서비스 소개 및 신청" 메뉴에서 인증키 신청 ③ "신청 후 서비스 승인을 위해 담당자 심사가 진행되며 심사가 완료되면 인증키가 발급" ④ 개발명세서 형식에 맞춰 이용 — [고용24 OPEN-API 소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)
- "인증키는 서비스 이용허가를 받은 회원을 식별할 수 있는 고유키로 고용24 홈페이지에 회원가입 후 신청 가능" — [고용24 OPEN-API 소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)
- 신청서에 사용 목적과 활용 방안을 적는다. 승인까지 최대 약 5영업일이 걸린다 — [govapi.kr](https://govapi.kr/employ24-api-guide/) (비공식)

### Inferences
- 자동 승인이 아니라 수동 심사다(공식). 키는 API별로 신청하는 구조로 보인다(페이지 이름이 "서비스 소개 및 신청"이고 API마다 나뉘어 있음). 다만 키 하나로 여러 API를 쓸 수 있는지는 확인하지 못했다.

### Gaps
- 공식 승인 소요 시간: 확인 불가.
- 신청서 필수 항목의 실제 화면: 로그인이 필요해서 확인 불가.

## 5) 이용약관·데이터 이용 범위(공공누리) / 8) 상업적 이용·재배포 제한

### Takeaway
공식 OPEN-API 페이지에 적힌 제한은 두 가지다. 키를 다른 기관에 양도할 수 없고, 한국고용정보원이 활용을 제한할 수 있다. 공공누리 유형과 상업적 이용·재배포에 관한 명시 조항은 공개 페이지에서 찾지 못했다.

### Cited Findings
- "발급된 인증키는 타 기관에 양도할 수 없습니다." / "활용제한 사유가 발생한 경우, 한국고용정보원에서는 OPEN-API 활용을 제한할 수 있습니다." / 각 API 개발명세서 형식을 따라야 한다 — [고용24 OPEN-API 소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)
- 페이지는 이용약관으로 링크만 걸어 두었고 본문은 보여 주지 않는다. 공공누리 표기도 없다 — [같은 페이지](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)
- 제3자 글도 상업적 이용 조건은 다루지 않는다 — [govapi.kr](https://govapi.kr/employ24-api-guide/)

### Inferences
- 개인 비상업 앱이 채용 목록을 보여 주고 원문 링크(`wantedInfoUrl`)로 보내는 정도라면 위험이 낮아 보인다. 원문 전체를 재배포하거나 판매하는 것은 별도 확인 없이는 피해야 한다. 출처는 "고용노동부·한국고용정보원(고용24)"으로 표시하는 것을 권장한다(위 GitHub 프로젝트가 이렇게 표기함).

### Gaps
- 공공누리 유형: 확인 불가.
- 상업적 이용·재배포 제한 조항: 확인 불가(이용약관 본문을 열람하지 못함).

## 6) robots.txt / 7) 자동 수집 정책

### Takeaway
robots.txt는 전체 허용(`Allow: /`)을 기본으로 둔다. 다만 공통·검색 경로 몇 개를 막고, 통합검색 결과 페이지(`selectUnifySearchPost.do`)도 막는다. 스크래핑에 관한 별도 공식 정책은 찾지 못했다. 공식 API를 쓰는 것이 정석이다.

### Cited Findings
- robots.txt 원문(2026-12-19 조회) — [work24 robots.txt](https://www.work24.go.kr/robots.txt)
```
Allow: /
Sitemap: https://www.work24.go.kr/cm/static/sitemap.xml

User-Agent: *
disallow: /cm/common/
disallow: /sa/
disallow: /ei/
disallow: /cm/f/c/0100/selectUnifySearchPost.do

User-Agent: bingbot
disallow: /cm/c/b/1100/selectBbttList.do
```
- `Allow: /`가 User-Agent 블록보다 앞에 있다. 표준 해석에서는 그룹 밖 지시어로 간주될 수 있다(형식상 비표준) — 위 원문에서 판단함

### Inferences
- 채용 상세 페이지(`/wk/...`)는 robots.txt로 막혀 있지 않다. 그러나 robots 허용이 약관상 허용을 뜻하지는 않는다. API 키가 있는데 굳이 스크래핑할 이유도 없다.

### Gaps
- 자동 수집(크롤링) 금지 조항이 이용약관에 있는지: 확인 불가.

## 9) 갱신 주기·호출 한도·응답 형식·주요 응답 필드

### Takeaway
응답은 XML(UTF-8)만 제공한다(`returnType` XML 고정, JSON 없음). 주요 필드는 회사, 제목, 지역, 급여, 경력, 학력, 마감일, URL을 모두 담고 있다. 일일 호출 한도는 공식 페이지에 없다. 비공식 블로그는 기본 1,000건/일이라고 한다. 데이터 갱신 주기는 공식 근거를 찾지 못했다.

### Cited Findings
- "오픈(OPEN) API는 HTTP 기반(표준 프로토콜)으로 제공되며, 결과 데이터는 XML 방식(UTF-8 인코딩)으로 전송됩니다." — [고용24 OPEN-API 소개](https://m.work24.go.kr/cm/e/a/0110/selectOpenApiIntro.do)
- 채용정보 응답의 `<wanted>` 항목 필드: `wantedAuthNo`(구인인증번호, 상세 조회 키), `company`, `busino`, `indTpNm`, `title`, `salTpNm`, `sal`, `minSal`, `maxSal`, `region`, `zipCd`, `strtnmCd`, `basicAddr`, `detailAddr`, `holidayTpNm`, `minEdubg`, `maxEdubg`, `career`, `regDt`, `closeDt`, `infoSvc`, `wantedInfoUrl`, `wantedMobileInfoUrl`, `smodifyDtm`, `empTpCd`, `jobsCd`. 최상위 필드는 `total`, `startPage`, `display`다 — [고용24 채용정보 API 페이지](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)
- 페이징 상한은 startPage 최대 1000, display 최대 100이다. 즉 한 검색 조건으로 받을 수 있는 건수는 이론상 최대 10만 건이다 — [같은 페이지](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)
- 기본 호출 한도는 1,000회/일이다. 늘리려면 사유를 적어 추가 신청하고 심사를 받는다 — [govapi.kr](https://govapi.kr/employ24-api-guide/) (비공식, 공식 확인 안 됨)
- 같은 블로그는 "인증키를 요청 헤더에 넣는다"고 설명한다. 그러나 공식 명세는 `authKey`를 쿼리 파라미터로 받는다. 서로 충돌하므로 공식 명세를 따라야 한다 — [govapi.kr](https://govapi.kr/employ24-api-guide/) 및 [공식 명세](https://www.work24.go.kr/cm/e/a/0110/selectOpenApiSvcInfo.do?fullApiSvcId=000000000000000000000000000000)

### Inferences
- Spring에서는 XML을 파싱해야 한다(Jackson XML이나 JAXB). `smodifyDtm`이나 `regDate` 파라미터로 증분 수집을 할 수 있어 보인다.

### Gaps
- 공식 일일 호출 한도: 확인 불가.
- 데이터 갱신 주기: 확인 불가(실시간 연계로 추정되지만 공식 근거 없음).

## 기타 공공 소스 (간략)

### Takeaway
보조 소스로는 ALIO 공공기관 채용정보(CSV 파일데이터, 재정경제부)와 서울시 일자리포털 채용 정보(CSV, 공공누리 제1유형)가 있다. 둘 다 이번에 확인한 범위에서는 실시간 Open API가 아니라 파일데이터다. 나라일터 Open API는 찾지 못했다.

### Cited Findings
- 재정경제부_공공기관 채용정보: CSV 파일데이터, "수시(자동 갱신)", "이용허락범위 제한 없음", 최종수정 2025-08-25. 370개 공공기관의 채용공고, 모집분야, 인원, 자격, 전형일정을 담는다. 페이지에 Open API 언급은 없다 — [data.go.kr 15050508](https://www.data.go.kr/data/15050508/fileData.do)
- 서울특별시_일자리포털 채용 정보: CSV, 수시(자동 갱신), 공공누리 제1유형(출처표시), 최종수정 2025-12-04. 필드는 기업명칭, 구인제목, 학력·경력 조건, 고용형태, 근무예정지, 급여조건, 마감일, 등록일 등이다. API 링크는 없다 — [data.go.kr 15119418](https://www.data.go.kr/catalog/15119418/fileData.json)
- 서울교육일자리포털 채용공고 API: REST/JSON, 실시간. 파라미터는 `serviceKey`, `pageNo`, `numOfRows`, `areaCode`, `jobCode`, `updatedAfter` 등이고 주소는 `apis.data.go.kr/7011321/SeoulEducationJobPortal`이다 — [data.go.kr 15178506](https://www.data.go.kr/data/15178506/openapi.do) (검색 스니펫 기준, 상세 페이지는 직접 열람하지 않음)
- 서울 열린데이터광장의 서울시 사회복지시설 구인정보(한국사회보장정보원): 일간 갱신, 이용허락 제한 없음. 원천은 data.go.kr 15001848 Open API다 — [data.seoul.go.kr OA-23027](https://data.seoul.go.kr/dataList/OA-23027/S/1/datasetView.do)
- data.go.kr Open API는 포털 인증키(serviceKey)를 쓴다. 키가 없거나 활용신청을 하지 않았거나 호출량을 넘으면 표준 오류코드가 반환된다(예: 코드 20, 30, 31) — 검색 결과 스니펫([data.go.kr](https://www.data.go.kr/data/15152832/openapi.do))

### Inferences
- data.go.kr 키 발급은 일반적으로 개인 회원가입 후 "활용신청"으로 진행되며, 개발계정은 자동승인되는 경우가 많다. 다만 이번 조사에서 해당 페이지를 직접 확인하지는 않았다. 일반 지식으로만 아는 내용이니 확인 후에 쓸 것.
- 개인 프로젝트라면 우선순위를 이렇게 권한다. (a) 고용24 키 확보를 시도한다(기업회원 요건 확인). (b) 바로 쓸 수 있는 소스로 ALIO와 서울시 CSV를 주기적으로 내려받는다.

### Gaps
- 나라일터(인사혁신처) Open API 존재 여부: 확인 불가(검색 결과 없음).
- 서울 열린데이터광장의 "GetJobInfo" 류 일자리 API: 확인 불가.
- 잡알리오(job.alio.go.kr) 자체 Open API: 확인 불가.
