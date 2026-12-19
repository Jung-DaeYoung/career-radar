# AI_MATCHING — Career Radar

## 역할 분리

| 담당 | 하는 일 | 하지 않는 일 |
|---|---|---|
| **백엔드 규칙 로직** | 점수 계산, 필수 조건 판정, 순위 | 자연어 해석 |
| **LLM** | ① 공고 본문 → 요구조건 JSON 추출 ② 추천 근거·보완 사항 문장 생성 | 점수 결정, 공고에 없는 정보 생성 |

점수는 결정적(deterministic)이어야 한다. 같은 프로필 + 같은 공고 = 같은 점수.

## 파이프라인

```mermaid
flowchart TD
    A[공고 수집] --> B{ai_requirements 캐시 있음?<br/>content_hash 동일?}
    B -- 아니오 --> C[LLM: 요구조건 추출 JSON]
    C --> D[job_posts.ai_requirements 저장]
    B -- 예 --> E
    D --> E[규칙 기반 점수 계산<br/>요청마다, 저장 안 함]
    E --> F[사용자가 상세에서 '근거 만들기' 클릭]
    F --> G{AI 동의 + LLM 정상?}
    G -- 예 --> H[LLM: 추천 근거 생성]
    G -- 아니오 --> I[근거 없이 저장]
    H --> J[job_matches 저장]
    I --> J
```

## 1단계 — 요구조건 추출 (공고당 1회, 사용자 무관)

입력: 공고 제목, 직무, 경력/학력 조건, 본문 (개인정보 없음).
출력 스키마:

```json
{
  "requiredSkills": ["java", "spring boot"],
  "preferredSkills": ["aws"],
  "careerMinYears": 0,
  "education": "BACHELOR | ANY | UNKNOWN",
  "duties": ["백엔드 API 개발"],
  "qualifications": ["..."],
  "preferences": ["..."],
  "evidence": { "java": "본문 인용 구절" }
}
```

> 구현(Phase 4): 모든 항목이 `{text|name, quote}` 형태이고 `careerMinYears`도 `careerQuote`가 있어야 채택. `education`은 프로필에 학위 수준이 없어 추출하지 않는다.

- 프롬프트 규칙: "본문에 명시된 내용만 추출. 없으면 빈 배열 또는 UNKNOWN. 각 기술에 근거 인용 포함."
- 검증: `evidence` 인용이 실제 본문에 substring으로 존재하지 않는 항목은 버린다 → 환각 차단.
- 결과는 `job_posts.ai_requirements`와 `job_post_skills`에 저장. `content_hash`가 바뀔 때만 재추출.
- 소스 API가 키워드/직무 코드를 제공하면(예: 사람인 `keyword`, 고용24 직종코드) 그것을 먼저 사용하고 LLM은 보충용.
- **사람인 API는 공고 본문을 제공하지 않는다**(조사 결과 응답 필드: 제목·직무·키워드·경력·학력·지역·연봉·마감). 본문이 없는 공고는 LLM 추출을 생략하고 제공 필드만으로 점수를 매기며, 필수 조건은 "확인 필요 — 원문 확인" 링크로 표시한다. 원문 페이지를 긁어 본문을 채우지 않는다.

## 2단계 — 규칙 기반 점수 (LLM 호출 없음)

가중치는 `application.yml`에서 변경:

```yaml
matching:
  weights: { skill: 30, duty: 25, project: 20, experience: 10, condition: 10, preferred: 5 }
  top-n-explain: 20
```

| 항목 | 계산 |
|---|---|
| 기술 스택 (30) | 필수 기술 중 보유 비율 × 숙련도 가중 (숙련도 1–5 → 0.6–1.0) |
| 직무 일치 (25) | 희망 직무 ↔ 공고 직무/duties 키워드 일치 |
| 프로젝트 (20) | 프로젝트 tech_stack ∩ 공고 기술 수, 최근 2년 가중 |
| 관련 경험 (10) | 인턴/경력 유형·기간이 직무 키워드와 일치 |
| 희망 조건 (10) | 지역·고용형태·신입/경력 일치 항목 비율 (연봉은 공고 표기가 비정형이라 제외) |
| 우대사항 (5) | 우대 기술 보유 비율 |

- **필수 조건 판정** (`required_check`): 경력 연수(WORK 경력 합계)·학력 → `MET / NOT_MET / UNKNOWN`. 학력은 프로필에 학위 수준이 없어 '무관'이 아니면 `UNKNOWN`(직접 확인). `NOT_MET`은 점수와 별개로 표시하며 숨기지 않는다.
- 공고 정보가 없는 항목은 분모에서 제외하고 "확인 필요"로 표시 (0점 처리로 불이익 주지 않음).
- **기술명 정규화**: `skill_aliases` 정적 맵 (`springboot`, `스프링부트` → `spring boot`). 코드 내 `Map` 상수로 시작, 커지면 테이블로.

## 3단계 — 추천 근거 생성 (상위 N개만)

LLM에 보내는 것 (최소화):
- 프로필: 기술명+숙련도, 프로젝트명+기술+역할 요약, 희망 직무/지역 — **이름·연락처·이메일·학교명 제외**
- 공고: `ai_requirements` + 제목·회사명
- 이미 계산된 점수 breakdown, matched/missing 목록

출력 스키마:

```json
{
  "summary": "2~3문장 추천 이유",
  "matchedProjects": [{ "project": "...", "reason": "..." }],
  "gaps": ["부족한 역량"],
  "toImprove": ["지원 전 보완할 사항"],
  "unknowns": ["확인 필요 항목"]
}
```

- 프롬프트 규칙: "주어진 데이터만 사용. 합격 가능성 언급 금지. 점수를 바꾸지 말 것."
- 화면 하단 고정 문구: "추천 결과는 참고 자료이며 합격 가능성을 보장하지 않습니다."

## AI 비용 최소화

1. 요구조건 추출은 **공고당 1회** 공유 캐시 (사용자 수와 무관), 본문이 있는 공고만.
2. 점수 계산은 LLM 없음. 근거 생성은 **사용자가 상세에서 요청할 때만** (상위 N개 자동 생성 없음).
3. 근거 프롬프트의 sha1을 `job_matches.input_hash`로 저장 — 프로필·공고·점수 중 하나라도 바뀌면 다시 생성, 아니면 재사용.
4. 기본 모델 `gemini-3.1-flash-lite` (2026-12 기준 안정판 중 최저가: 입력 $0.25 / 출력 $1.50 per 1M 토큰, 무료 등급 있음 — 무료 등급 입력은 Google 제품 개선에 쓰일 수 있음). `GEMINI_MODEL`로 변경. `responseMimeType=application/json`, `temperature=0`.
5. 본문은 HTML 제거 후 길이 제한(예: 6,000자).
6. 일일 LLM 호출 상한 설정값 (`ai.daily-limit`), 초과 시 규칙 점수만 제공.

모델명·단가는 변동되므로 Phase 4 착수 시 Gemini 공식 가격표로 확인한다 (비용 발생 전 사용자 고지).

## 개인정보 / 동의

- `users.ai_consent=false`면 3단계를 실행하지 않는다 (1단계는 개인정보가 없으므로 동의 불필요).
- 설정 화면에서 동의/철회. 철회 시 기존 `ai_explanation` 삭제 옵션 제공.
- 요청/응답 본문은 로그에 남기지 않는다 (토큰 수·지연시간만 로깅).

## 장애 처리

- LLM 타임아웃 10초, 실패 시 1회 재시도 후 `ai_explanation=null`.
- 1단계 실패 공고는 소스 제공 키워드 또는 본문 키워드 사전 매칭으로 폴백.
- 검색·북마크·지원관리는 LLM과 무관하게 동작.
