# Career Radar

내 취업 프로필에 맞는 채용공고를 공식 데이터 소스에서 모아 점수화하고, AI가 추천 이유와 부족한 역량을 설명해 주는 개인용 취업 관리 도구.

> 현재 단계: **Phase 0 (설계 완료, 코드 없음)**. 개요는 [docs/PROJECT_OVERVIEW.md](docs/PROJECT_OVERVIEW.md).

## 스택

React 19 · Vite · Tailwind / Java 21 · Spring Boot 3 · Spring Security(JWT) · JPA · MySQL 8 / Gemini API

## 로컬 실행 (Phase 1 이후, Windows PowerShell)

```powershell
# 1) MySQL 8 (로컬 설치)
mysql -u root -p -e "CREATE DATABASE career_radar CHARACTER SET utf8mb4; CREATE USER 'radar'@'localhost' IDENTIFIED BY '<password>'; GRANT ALL ON career_radar.* TO 'radar'@'localhost';"

# 2) 환경변수: .env.example 를 .env 로 복사해 값 입력 (git 제외)

# 3) Backend
cd backend; .\gradlew.bat bootRun

# 4) Frontend
cd frontend; npm install; npm run dev   # http://localhost:5173
```

Docker Desktop이 있다면 `docker compose up -d` 로 동일 구성을 실행할 수 있다 (선택).

## 데이터 소스 원칙

공식 API와 허용된 공공 데이터만 사용한다. 크롤링·로그인/CAPTCHA 우회는 하지 않는다. API가 없는 사이트는 원문 링크를 직접 저장한다. 자세한 근거: [docs/JOB_SOURCE_RESEARCH.md](docs/JOB_SOURCE_RESEARCH.md).
