package com.careerradar.matching;

import com.careerradar.auth.User;
import com.careerradar.common.ApiException;
import com.careerradar.job.AiRequirements;
import com.careerradar.job.AiRequirements.Item;
import com.careerradar.job.JobKeys;
import com.careerradar.job.JobPost;
import com.careerradar.job.JobService;
import com.careerradar.job.JobSource;
import com.careerradar.matching.JobMatch.Explanation;
import com.careerradar.matching.JobMatch.ProjectReason;
import com.careerradar.matching.ScoreCalculator.Check;
import com.careerradar.matching.ScoreCalculator.Part;
import com.careerradar.matching.ScoreCalculator.Result;
import com.careerradar.profile.Experience;
import com.careerradar.profile.ProfileSkill;
import com.careerradar.profile.Project;
import com.careerradar.profile.UserProfile;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Scores are computed live from the rules (no LLM, no storage). The LLM is used only on request, for one posting:
 * (1) extract requirements from the posting body, quote-verified, cached on the posting;
 * (2) explain the match, cached per user while the prompt (= all inputs) is unchanged.
 */
@Service
public class MatchService {

    private static final Logger log = LoggerFactory.getLogger(MatchService.class);
    private static final int BODY_LIMIT = 6000;

    public enum ExplanationStatus { READY, NONE, CONSENT_REQUIRED, NOT_CONFIGURED }

    public record Summary(Long jobId, String title, String companyName, String region, LocalDate deadlineAt,
                          String sourceCode, String sourceName, int score, Check requiredCheck,
                          List<String> matchedSkills, List<String> missingSkills) {}
    public record Page(List<Summary> items, int page, int size, long total) {}
    public record Detail(Long jobId, int score, List<Part> breakdown, List<String> matchedSkills,
                         List<String> missingSkills, Check requiredCheck, List<String> requiredNotes,
                         boolean hasBody, AiRequirements requirements, ExplanationStatus explanationStatus,
                         Explanation explanation, LocalDateTime explainedAt) {}

    private record ProfileData(UserProfile profile, List<ProfileSkill> skills, List<Project> projects,
                               List<Experience> experiences, ScoreCalculator.Profile calc) {}

    private final EntityManager em;
    private final JobService jobs;
    private final JobMatchRepository matches;
    private final LlmCallRepository calls;
    private final LlmClient llm;
    private final JsonMapper json;
    private final ScoreCalculator calculator;
    private final TransactionTemplate tx;
    private final int dailyLimit;
    private final boolean mockVisible;

    MatchService(EntityManager em, JobService jobs, JobMatchRepository matches, LlmCallRepository calls, LlmClient llm,
                 JsonMapper json, ScoreCalculator calculator, TransactionTemplate tx,
                 @Value("${ai.daily-limit:100}") int dailyLimit,
                 @Value("${collect.mock.enabled:false}") boolean mockVisible) {
        this.em = em;
        this.jobs = jobs;
        this.matches = matches;
        this.calls = calls;
        this.llm = llm;
        this.json = json;
        this.calculator = calculator;
        this.tx = tx;
        this.dailyLimit = dailyLimit;
        this.mockVisible = mockVisible;
    }

    /**
     * Every open posting the user can see, one per duplicate group, best score first.
     * ponytail: scores all open postings in memory per request; fine for thousands, cache per profile version beyond that.
     */
    @Transactional(readOnly = true)
    public Page list(Long userId, int minScore, int page, int size) {
        ProfileData pd = loadProfile(userId);
        List<JobPost> rows = em.createQuery("select distinct p from JobPost p join fetch p.source src left join fetch p.skills"
                        + " where p.status = :open and (p.ownerUserId is null or p.ownerUserId = :me)"
                        + (mockVisible ? "" : " and src.code <> '" + JobSource.MOCK + "'"), JobPost.class)
                .setParameter("open", JobPost.Status.OPEN).setParameter("me", userId).getResultList();
        Map<Long, JobPost> perGroup = new HashMap<>();
        for (JobPost p : rows) {
            perGroup.merge(p.getDuplicateOfId() != null ? p.getDuplicateOfId() : p.getId(), p,
                    (a, b) -> a.getId() < b.getId() ? a : b);
        }
        LocalDate today = LocalDate.now();
        List<Summary> all = perGroup.values().stream().map(p -> {
                    Result r = calculator.score(pd.calc(), toCalcJob(p), today);
                    return new Summary(p.getId(), p.getTitle(), p.getCompanyName(), p.getRegion(), p.getDeadlineAt(),
                            p.getSource().getCode(), p.getSource().getName(), r.score(), r.requiredCheck(),
                            r.matchedSkills(), r.missingSkills());
                })
                .filter(s -> s.score() >= minScore)
                .sorted(Comparator.comparingInt(Summary::score).reversed()
                        .thenComparing(Summary::deadlineAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Summary::jobId))
                .toList();
        int from = Math.min(all.size(), page * size);
        return new Page(all.subList(from, Math.min(all.size(), from + size)), page, size, all.size());
    }

    @Transactional(readOnly = true)
    public Detail detail(Long userId, Long jobId) {
        JobPost p = jobs.visible(userId, jobId);
        ProfileData pd = loadProfile(userId);
        Result r = calculator.score(pd.calc(), toCalcJob(p), LocalDate.now());
        User user = em.find(User.class, userId);

        ExplanationStatus status;
        JobMatch cached = null;
        if (!user.isAiConsent()) status = ExplanationStatus.CONSENT_REQUIRED;
        else if (!llm.isConfigured()) status = ExplanationStatus.NOT_CONFIGURED;
        else {
            cached = matches.findByUserIdAndJobPostId(userId, jobId)
                    .filter(m -> m.getInputHash().equals(JobKeys.sha1(explainPrompt(pd, p, r))))
                    .orElse(null);
            status = cached != null ? ExplanationStatus.READY : ExplanationStatus.NONE;
        }
        AiRequirements req = p.getAiRequirements() != null && p.getContentHash().equals(p.getAiRequirements().contentHash())
                ? p.getAiRequirements() : null;
        return new Detail(p.getId(), r.score(), r.breakdown(), r.matchedSkills(), r.missingSkills(), r.requiredCheck(),
                r.requiredNotes(), p.getBody() != null && !p.getBody().isBlank(), req, status,
                cached == null ? null : cached.getAiExplanation(), cached == null ? null : cached.getCreatedAt());
    }

    /** Not transactional: the LLM calls (up to ~20 s) must not hold a DB connection. */
    public Detail explain(Long userId, Long jobId) {
        tx.executeWithoutResult(s -> {
            jobs.visible(userId, jobId);
            if (!em.find(User.class, userId).isAiConsent()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "AI_CONSENT_REQUIRED", "설정에서 AI 분석에 동의해야 추천 근거를 만들 수 있습니다.");
            }
        });
        if (!llm.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "LLM_NOT_CONFIGURED", "AI 기능이 설정되지 않았습니다. 서버의 GEMINI_API_KEY를 확인하세요.");
        }

        // 1. requirements, once per posting body (no personal data involved)
        String[] bodyAndHash = tx.execute(s -> {
            JobPost p = em.find(JobPost.class, jobId);
            boolean fresh = p.getAiRequirements() != null && p.getContentHash().equals(p.getAiRequirements().contentHash());
            return p.getBody() == null || p.getBody().isBlank() || fresh ? null
                    : new String[] {p.getTitle(), p.getBody(), p.getContentHash()};
        });
        if (bodyAndHash != null) {
            AiRequirements extracted = extract(bodyAndHash[0], bodyAndHash[1], bodyAndHash[2]);
            tx.executeWithoutResult(s -> {
                JobPost p = em.find(JobPost.class, jobId);
                if (p.getContentHash().equals(extracted.contentHash())) p.setAiRequirements(extracted);
            });
        }

        // 2. explanation, reused while every input is the same
        String prompt = tx.execute(s -> {
            JobPost p = em.find(JobPost.class, jobId);
            ProfileData pd = loadProfile(userId);
            return explainPrompt(pd, p, calculator.score(pd.calc(), toCalcJob(p), LocalDate.now()));
        });
        String hash = JobKeys.sha1(prompt);
        boolean cached = matches.findByUserIdAndJobPostId(userId, jobId).map(m -> m.getInputHash().equals(hash)).orElse(false);
        if (!cached) {
            Explanation e = parseExplanation(call("EXPLAIN", prompt), projectNames(userId));
            try {
                save(userId, jobId, hash, e);
            } catch (DataIntegrityViolationException race) {
                save(userId, jobId, hash, e); // a parallel request inserted first: update its row instead
            }
        }
        return tx.execute(s -> detail(userId, jobId)); // self-call: the @Transactional proxy is bypassed
    }

    private void save(Long userId, Long jobId, String hash, Explanation e) {
        tx.executeWithoutResult(s -> {
            // consent may have been withdrawn (and explanations deleted) while the LLM was answering
            if (!em.find(User.class, userId).isAiConsent()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "AI_CONSENT_REQUIRED", "AI 분석 동의가 철회되어 결과를 저장하지 않았습니다.");
            }
            JobMatch m = matches.findByUserIdAndJobPostId(userId, jobId).orElseGet(() -> new JobMatch(userId, jobId));
            m.set(hash, e);
            matches.saveAndFlush(m);
        });
    }

    @Transactional
    public void deleteExplanations(Long userId) {
        matches.deleteAllForUser(userId);
    }

    public boolean llmConfigured() {
        return llm.isConfigured();
    }

    // ---------------------------------------------------------------- LLM steps

    private AiRequirements extract(String title, String body, String contentHash) {
        String text = body.replaceAll("<[^>]+>", " ").replaceAll("[ \\t]+", " ").strip();
        if (text.length() > BODY_LIMIT) text = text.substring(0, BODY_LIMIT);
        String prompt = """
                아래 채용 공고 본문에서 요구조건을 추출해 JSON 하나로만 답하라.
                규칙:
                - 본문에 명시된 내용만 추출한다. 추측하거나 일반 상식으로 채우지 않는다. 없으면 빈 배열 또는 null.
                - 모든 항목의 quote에는 본문에서 그대로 복사한 연속된 구절(5~80자)을 넣는다. 고쳐 쓰지 않는다.
                - requiredSkills/preferredSkills의 name은 기술 이름만 소문자로 (예: "java", "spring boot", "mysql").
                - careerMinYears는 본문에 최소 경력 연수가 명시된 경우만 숫자, 신입 가능이면 0, 없으면 null. careerQuote에 근거 구절.
                형식:
                {"requiredSkills":[{"name":"","quote":""}],"preferredSkills":[{"name":"","quote":""}],
                 "careerMinYears":null,"careerQuote":null,
                 "duties":[{"text":"","quote":""}],"qualifications":[{"text":"","quote":""}],"preferences":[{"text":"","quote":""}]}

                공고 제목: %s
                본문:
                %s
                """.formatted(title, text);
        JsonNode root = parse(call("EXTRACT", prompt));
        String haystack = squash(text);
        Integer years = null;
        String careerQuote = root.path("careerQuote").asString("");
        if (root.path("careerMinYears").isNumber() && quoted(careerQuote, haystack)) {
            int y = root.path("careerMinYears").asInt();
            // the number itself must be in the quote ("3년"), or "신입" for 0
            boolean backed = y == 0 ? careerQuote.contains("신입") || careerQuote.contains("무관") : careerQuote.matches(".*(?<!\\d)" + y + "(?!\\d).*");
            if (y >= 0 && y <= 30 && backed) years = y;
        }
        return new AiRequirements(contentHash,
                verified(root.path("requiredSkills"), "name", haystack, true),
                verified(root.path("preferredSkills"), "name", haystack, true),
                years,
                verified(root.path("duties"), "text", haystack, false),
                verified(root.path("qualifications"), "text", haystack, false),
                verified(root.path("preferences"), "text", haystack, false));
    }

    /** Keeps only items whose quote really is in the body: the guard against invented requirements. */
    private static List<Item> verified(JsonNode arr, String field, String haystack, boolean skill) {
        Map<String, Item> out = new LinkedHashMap<>();
        for (JsonNode n : arr) {
            String text = n.path(field).asString("").strip();
            String quote = n.path("quote").asString("").strip();
            if (text.isEmpty() || !quoted(quote, haystack)) continue;
            if (skill) {
                // the skill must be named in its own quote, not just paired with any real sentence
                if (!SkillNames.mentionedIn(quote, text)) continue;
                text = SkillNames.normalize(text);
                if (text.length() > 100) continue; // job_post_skills.name_normalized
            } else if (text.length() > 120) {
                continue;
            }
            out.putIfAbsent(text, new Item(text, quote));
            if (out.size() == 20) break;
        }
        return List.copyOf(out.values());
    }

    private static boolean quoted(String quote, String haystack) {
        String q = squash(quote);
        return q.length() >= 5 && haystack.contains(q);
    }

    private static String squash(String s) {
        return s.replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }

    /** Only what the explanation needs: no name, contact, email or school. */
    private String explainPrompt(ProfileData pd, JobPost p, Result r) {
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("skills", pd.skills().stream().map(s -> Map.of("name", s.getNameNormalized(),
                "proficiency", s.getProficiency() == null ? "?" : s.getProficiency())).toList());
        profile.put("projects", pd.projects().stream().map(pr -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", pr.getName());
            m.put("techStack", pr.getTechStack());
            m.put("role", pr.getRole() == null ? "" : pr.getRole());
            return m;
        }).toList());
        profile.put("experiences", pd.experiences().stream().map(e -> Map.of("type", e.getType().name(),
                "title", e.getTitle() == null ? "" : e.getTitle())).toList());
        if (pd.profile() != null) {
            profile.put("desiredJobs", pd.profile().getDesiredJobs());
            profile.put("desiredRegions", pd.profile().getDesiredRegions());
        }
        Map<String, Object> job = new LinkedHashMap<>();
        job.put("title", p.getTitle());
        job.put("company", p.getCompanyName());
        job.put("careerRequirement", p.getCareerRequirement() == null ? "" : p.getCareerRequirement());
        job.put("keywords", p.getSkills().stream().filter(s -> "KEYWORD".equals(s.kind())).map(JobPost.Skill::name).sorted().toList());
        AiRequirements req = p.getAiRequirements();
        if (req != null && p.getContentHash().equals(req.contentHash())) job.put("requirements", req);
        Map<String, Object> score = new LinkedHashMap<>();
        score.put("total", r.score());
        score.put("breakdown", r.breakdown());
        score.put("matchedSkills", r.matchedSkills());
        score.put("missingSkills", r.missingSkills());
        score.put("requiredCheck", r.requiredCheck());
        score.put("requiredNotes", r.requiredNotes());
        return """
                너는 취업 준비생을 돕는 조언자다. 아래 데이터만 사용해 이 공고가 왜 추천되는지 한국어로 설명하라. JSON 하나로만 답하라.
                규칙:
                - 주어진 데이터에 없는 사실(회사 정보, 연봉, 분위기 등)을 만들지 않는다. 모르면 unknowns에 "확인 필요"로 적는다.
                - 점수는 이미 계산되었다. 점수를 바꾸거나 새로 매기지 않는다.
                - 합격 가능성이나 확률을 언급하지 않는다.
                - matchedProjects의 project에는 profile.projects의 name을 그대로 쓴다.
                형식: {"summary":"2~3문장","matchedProjects":[{"project":"","reason":""}],"gaps":[""],"toImprove":[""],"unknowns":[""]}

                데이터:
                """ + json.writeValueAsString(Map.of("profile", profile, "job", job, "score", score));
    }

    private static Explanation parseExplanation(String raw, Set<String> projectNames) {
        JsonNode root;
        try {
            root = JsonMapper.builder().build().readTree(raw);
        } catch (RuntimeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "LLM_FAILED", "AI 응답을 해석하지 못했습니다. 잠시 후 다시 시도하세요.");
        }
        String summary = cut(root.path("summary").asString("").strip(), 600);
        if (summary.isEmpty()) throw new ApiException(HttpStatus.BAD_GATEWAY, "LLM_FAILED", "AI 응답이 비어 있습니다. 잠시 후 다시 시도하세요.");
        List<ProjectReason> projects = new ArrayList<>();
        for (JsonNode n : root.path("matchedProjects")) {
            String name = n.path("project").asString("");
            if (projectNames.contains(name)) projects.add(new ProjectReason(name, cut(n.path("reason").asString(""), 300)));
        }
        return new Explanation(summary, projects, strings(root.path("gaps")), strings(root.path("toImprove")), strings(root.path("unknowns")));
    }

    private static List<String> strings(JsonNode arr) {
        List<String> out = new ArrayList<>();
        for (JsonNode n : arr) {
            String s = n.asString("").strip();
            if (!s.isEmpty() && out.size() < 10) out.add(cut(s, 200));
        }
        return out;
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private JsonNode parse(String raw) {
        try {
            return json.readTree(raw);
        } catch (RuntimeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "LLM_FAILED", "AI 응답을 해석하지 못했습니다. 잠시 후 다시 시도하세요.");
        }
    }

    /**
     * Daily cap, then one call (the client may retry once), one llm_calls row per HTTP request, logged by size and time only.
     * ponytail: synchronized so the cap can't be overshot by parallel requests; LLM calls run one at a time, fine for one user.
     */
    private synchronized String call(String purpose, String prompt) {
        if (calls.countSince(LocalDate.now().atStartOfDay()) >= dailyLimit) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI_DAILY_LIMIT",
                    "오늘 AI 사용 한도(" + dailyLimit + "회)에 도달했습니다. 점수와 공고 정보는 계속 볼 수 있습니다.");
        }
        long t0 = System.nanoTime();
        try {
            LlmClient.Reply reply = llm.generateJson(prompt);
            int ms = (int) ((System.nanoTime() - t0) / 1_000_000);
            for (int i = 1; i < reply.attempts(); i++) calls.save(new LlmCall(purpose, false, null, null, 0));
            calls.save(new LlmCall(purpose, true, reply.inputTokens(), reply.outputTokens(), ms));
            log.info("LLM {} ok in {} ms, tokens in={} out={}", purpose, ms, reply.inputTokens(), reply.outputTokens());
            return reply.json();
        } catch (LlmClient.LlmException e) {
            int ms = (int) ((System.nanoTime() - t0) / 1_000_000);
            for (int i = 0; i < Math.max(1, e.attempts()); i++) calls.save(new LlmCall(purpose, false, null, null, ms));
            log.warn("LLM {} failed in {} ms: {}", purpose, ms, e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "LLM_FAILED", "AI 호출에 실패했습니다. 잠시 후 다시 시도하세요.");
        }
    }

    // ---------------------------------------------------------------- data

    private Set<String> projectNames(Long userId) {
        return tx.execute(s -> em.createQuery("select p.name from Project p where p.userId = :u", String.class)
                .setParameter("u", userId).getResultStream().collect(Collectors.toSet()));
    }

    private ProfileData loadProfile(Long userId) {
        UserProfile up = em.find(UserProfile.class, userId);
        List<ProfileSkill> skills = owned(ProfileSkill.class, userId);
        List<Project> projects = owned(Project.class, userId);
        List<Experience> exps = owned(Experience.class, userId);
        Map<String, Integer> skillMap = new LinkedHashMap<>();
        skills.forEach(s -> skillMap.put(s.getNameNormalized(), s.getProficiency()));
        ScoreCalculator.Profile calc = new ScoreCalculator.Profile(
                up == null ? List.of() : up.getDesiredJobs(),
                up == null ? List.of() : up.getDesiredRegions(),
                up == null ? List.of() : up.getEmploymentTypes(),
                up == null || up.getCareerLevel() == null ? null : up.getCareerLevel().name(),
                skillMap,
                projects.stream().map(pr -> new ScoreCalculator.Proj(pr.getName(), pr.getTechStack(), pr.getEndDate())).toList(),
                exps.stream().map(e -> new ScoreCalculator.Exp(e.getType().name(),
                        String.join(" ", nz(e.getTitle()), nz(e.getOrganization()), nz(e.getDescription())),
                        e.getStartDate(), e.getEndDate())).toList());
        return new ProfileData(up, skills, projects, exps, calc);
    }

    private <T> List<T> owned(Class<T> type, Long userId) {
        return em.createQuery("select x from " + type.getSimpleName() + " x where x.userId = :u order by x.id", type)
                .setParameter("u", userId).getResultList();
    }

    private static ScoreCalculator.Job toCalcJob(JobPost p) {
        Map<String, List<String>> byKind = p.getSkills().stream().collect(Collectors.groupingBy(JobPost.Skill::kind,
                Collectors.mapping(JobPost.Skill::name, Collectors.toList())));
        Function<String, List<String>> kind = k -> byKind.getOrDefault(k, List.of()).stream().sorted().toList();
        AiRequirements req = p.getAiRequirements() != null && p.getContentHash().equals(p.getAiRequirements().contentHash())
                ? p.getAiRequirements() : null;
        Integer minYears = p.getCareerMinYears() != null ? p.getCareerMinYears() : req == null ? null : req.careerMinYears();
        return new ScoreCalculator.Job(p.getTitle(), p.getJobCategory(),
                req == null ? List.of() : req.duties().stream().map(Item::text).toList(),
                p.getEmploymentType(), minYears, p.getCareerRequirement(), p.getEducationRequirement(), p.getRegion(),
                kind.apply("KEYWORD"), kind.apply("REQUIRED"), kind.apply("PREFERRED"));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
