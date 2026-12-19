export const EDU_STATUS = { ENROLLED: '재학', LEAVE: '휴학', EXPECTED: '졸업 예정', GRADUATED: '졸업' }
export const SKILL_CATEGORY = { LANGUAGE: '언어', FRAMEWORK: '프레임워크', DATABASE: '데이터베이스', CLOUD: '클라우드', TOOL: '개발 도구', ETC: '기타' }
export const PROFICIENCY = { 1: '1 · 학습 중', 2: '2 · 기초', 3: '3 · 프로젝트 사용', 4: '4 · 능숙', 5: '5 · 전문' }
export const EXP_TYPE = { WORK: '경력', INTERN: '인턴', ACTIVITY: '대외활동', CONTEST: '공모전', PART_TIME: '아르바이트', ETC: '기타' }
export const CERT_TYPE = { CERT: '자격증', LANGUAGE: '어학' }
export const CAREER_LEVEL = { NEW: '신입', EXPERIENCED: '경력', ANY: '무관' }

const period = (s, e) => [s, e].filter(Boolean).join(' ~ ')

export const profileFields = [
  { name: 'name', label: '이름', type: 'text', required: true },
  { name: 'phone', label: '연락처 (선택)', type: 'text', hint: '추천에는 사용하지 않습니다.' },
  { name: 'region', label: '거주 지역', type: 'text' },
  { name: 'careerLevel', label: '신입/경력', type: 'select', options: CAREER_LEVEL },
  { name: 'desiredJobs', label: '희망 직무', type: 'tags', hint: '쉼표로 구분 (예: 백엔드 개발자, 데이터 엔지니어)', wide: true },
  { name: 'desiredIndustries', label: '희망 산업', type: 'tags', hint: '쉼표로 구분' },
  { name: 'desiredRegions', label: '희망 근무 지역', type: 'tags', hint: '쉼표로 구분' },
  { name: 'desiredSalaryMin', label: '희망 연봉 (만원 이상)', type: 'number', min: 0 },
  { name: 'employmentTypes', label: '고용 형태', type: 'checks', options: ['정규직', '계약직', '인턴', '프리랜서'], wide: true },
  { name: 'companySizes', label: '기업 규모', type: 'checks', options: ['대기업', '중견기업', '중소기업', '스타트업'], wide: true },
  { name: 'preferredCompanyTypes', label: '선호 기업 유형', type: 'checks', options: ['공공기관', '외국계', 'IT 서비스', 'SI', '금융', '게임'], wide: true },
]

export const sections = [
  {
    key: 'educations', title: '학력', path: '/profile/educations',
    fields: [
      { name: 'school', label: '학교', type: 'text', required: true },
      { name: 'major', label: '전공', type: 'text' },
      { name: 'status', label: '재학 상태', type: 'select', options: EDU_STATUS, required: true },
      { name: 'grade', label: '학년', type: 'number', min: 1, max: 6 },
      { name: 'graduationDate', label: '졸업(예정)일', type: 'date' },
      { name: 'gpa', label: '학점', type: 'number', step: 0.01, min: 0 },
      { name: 'gpaScale', label: '만점', type: 'number', step: 0.01, min: 1, hint: '예: 4.5' },
    ],
    summary: (e) => [e.school, e.major, EDU_STATUS[e.status], e.gpa && `${e.gpa}/${e.gpaScale ?? '?'}`].filter(Boolean).join(' · '),
  },
  {
    key: 'skills', title: '기술 역량', path: '/profile/skills',
    fields: [
      { name: 'name', label: '기술명', type: 'text', required: true },
      { name: 'category', label: '분류', type: 'select', options: SKILL_CATEGORY, required: true },
      { name: 'proficiency', label: '숙련도', type: 'select', options: PROFICIENCY, required: true },
      { name: 'experienceNote', label: '실제 사용 경험', type: 'textarea', wide: true },
    ],
    summary: (s) => `${s.name} · ${SKILL_CATEGORY[s.category]} · 숙련도 ${s.proficiency}/5`,
  },
  {
    key: 'projects', title: '프로젝트', path: '/profile/projects',
    fields: [
      { name: 'name', label: '프로젝트명', type: 'text', required: true },
      { name: 'role', label: '담당 역할', type: 'text' },
      { name: 'startDate', label: '시작일', type: 'date' },
      { name: 'endDate', label: '종료일', type: 'date' },
      { name: 'techStack', label: '사용 기술', type: 'tags', hint: '쉼표로 구분', wide: true },
      { name: 'description', label: '프로젝트 설명', type: 'textarea', wide: true },
      { name: 'features', label: '주요 구현 기능', type: 'textarea', wide: true },
      { name: 'problemSolving', label: '기술적 문제 해결 경험', type: 'textarea', wide: true },
      { name: 'achievements', label: '성과', type: 'textarea', wide: true },
      { name: 'githubUrl', label: 'GitHub URL', type: 'url' },
      { name: 'deployUrl', label: '배포 URL', type: 'url' },
    ],
    summary: (p) => [p.name, period(p.startDate, p.endDate), p.techStack?.join(', ')].filter(Boolean).join(' · '),
  },
  {
    key: 'experiences', title: '경력·활동', path: '/profile/experiences',
    fields: [
      { name: 'type', label: '유형', type: 'select', options: EXP_TYPE, required: true },
      { name: 'title', label: '활동명', type: 'text', required: true },
      { name: 'organization', label: '기관/회사', type: 'text' },
      { name: 'startDate', label: '시작일', type: 'date' },
      { name: 'endDate', label: '종료일', type: 'date' },
      { name: 'description', label: '내용', type: 'textarea', wide: true },
    ],
    summary: (x) => [EXP_TYPE[x.type], x.title, x.organization, period(x.startDate, x.endDate)].filter(Boolean).join(' · '),
  },
  {
    key: 'certifications', title: '자격증·어학', path: '/profile/certifications',
    fields: [
      { name: 'type', label: '유형', type: 'select', options: CERT_TYPE, required: true },
      { name: 'name', label: '이름', type: 'text', required: true, hint: '예: 정보처리기사, TOEIC' },
      { name: 'score', label: '점수/등급', type: 'text' },
      { name: 'acquiredDate', label: '취득일', type: 'date' },
    ],
    summary: (c) => [CERT_TYPE[c.type], c.name, c.score, c.acquiredDate].filter(Boolean).join(' · '),
  },
]
