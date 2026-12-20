# Career Radar

내 취업 프로필에 맞는 채용공고를 공식 데이터 소스에서 모아 점수화하고, AI가 추천 이유와 부족한 역량을 설명해 주는 개인용 취업 관리 도구.

> 현재 단계: **Phase 1 (기반 구축: 회원가입·로그인·레이아웃)**. 개요는 [docs/PROJECT_OVERVIEW.md](docs/PROJECT_OVERVIEW.md).

## 스택

React 19 · Vite · Tailwind / Java 21 · Spring Boot 4.2 · Spring Security(JWT) · JPA · MySQL 8 / Gemini API

## 로컬 실행 (Phase 1 이후, Windows PowerShell)

```powershell
# 1) 환경변수: .env.example 를 .env 로 복사해 값 입력 (git 제외, 백엔드가 자동으로 읽음)

# 2) MySQL 8 (로컬 설치) — DB 2개(본 DB, 테스트 DB)와 사용자 생성
mysql -u root -p -e "CREATE DATABASE career_radar CHARACTER SET utf8mb4; CREATE DATABASE career_radar_test CHARACTER SET utf8mb4; CREATE USER 'radar'@'localhost' IDENTIFIED BY '<.env의 DB_PASSWORD>'; GRANT ALL ON career_radar.* TO 'radar'@'localhost'; GRANT ALL ON career_radar_test.* TO 'radar'@'localhost';"

# 3) Backend
cd backend; .\gradlew.bat bootRun

# 4) Frontend
cd frontend; npm install; npm run dev   # http://localhost:5173
```

3)·4) 대신 루트의 `start.cmd`를 실행하면 백엔드·프론트엔드를 최소화 창으로 띄우고 브라우저를 연다(바탕화면 바로가기 대상으로 사용).

Docker Desktop이 있다면 2) 대신 `docker compose up -d` 로 MySQL을 띄울 수 있다 (선택).

테스트: `cd backend; .\gradlew.bat test` (career_radar_test DB 사용)

## 데이터 소스 원칙

공식 API와 허용된 공공 데이터만 사용한다. 크롤링·로그인/CAPTCHA 우회는 하지 않는다. API가 없는 사이트는 원문 링크를 직접 저장한다. 자세한 근거: [docs/JOB_SOURCE_RESEARCH.md](docs/JOB_SOURCE_RESEARCH.md).
