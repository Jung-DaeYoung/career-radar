package com.careerradar.matching;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Rule-based match score. Pure function of its inputs (no clock, no I/O): same profile + same posting = same score.
 * A part the posting gives no information for is left out of the total instead of scoring 0 ("확인 필요").
 */
public class ScoreCalculator {

    public enum Check { MET, NOT_MET, UNKNOWN }

    public record Proj(String name, List<String> techStack, LocalDate endDate) {}
    public record Exp(String type, String text, LocalDate start, LocalDate end) {}
    public record Profile(List<String> desiredJobs, List<String> desiredRegions, List<String> employmentTypes,
                          String careerLevel, Map<String, Integer> skills, List<Proj> projects, List<Exp> experiences) {}
    public record Job(String title, String jobCategory, List<String> duties, String employmentType, Integer careerMinYears,
                      String careerRequirement, String educationRequirement, String region,
                      List<String> keywords, List<String> requiredSkills, List<String> preferredSkills) {}

    /** points null = not scorable for this posting, excluded from the total. */
    public record Part(String key, String label, Integer points, int max, String note) {}
    public record Result(int score, List<Part> breakdown, List<String> matchedSkills, List<String> missingSkills,
                         Check requiredCheck, List<String> requiredNotes) {}

    private final Map<String, Integer> weights;

    public ScoreCalculator(Map<String, Integer> weights) {
        this.weights = weights;
    }

    public Result score(Profile p, Job j, LocalDate today) {
        Map<String, Integer> held = new LinkedHashMap<>();
        p.skills().forEach((k, v) -> held.put(SkillNames.normalize(k), v));
        List<String> required = norm(j.requiredSkills().isEmpty() ? j.keywords() : j.requiredSkills());
        List<String> preferred = norm(j.preferredSkills());
        Set<String> allJobSkills = new LinkedHashSet<>(required);
        allJobSkills.addAll(preferred);

        List<Part> parts = new ArrayList<>();
        List<String> matched = required.stream().filter(held::containsKey).toList();
        List<String> missing = required.stream().filter(s -> !held.containsKey(s)).toList();

        // 기술 스택: share of required skills held, weighted by proficiency 1..5 -> 0.6..1.0
        if (required.isEmpty()) {
            parts.add(part("skill", "기술 스택", null, "공고에 기술 정보가 없어 확인 필요"));
        } else {
            double sum = 0;
            for (String s : matched) sum += proficiencyWeight(held.get(s));
            parts.add(part("skill", "기술 스택", sum / required.size(), matched.size() + "/" + required.size() + "개 보유"));
        }

        // 직무 일치: best share of a desired job's words found in the posting's title/category/duties
        String jobText = roleText(String.join(" ", j.title(), nz(j.jobCategory()), String.join(" ", j.duties())));
        if (p.desiredJobs().isEmpty()) {
            parts.add(part("duty", "직무 일치", 0.0, "프로필에 희망 직무를 입력하면 계산됩니다"));
        } else {
            double best = 0;
            String bestJob = null;
            for (String want : p.desiredJobs()) {
                List<String> words = words(roleText(want));
                if (words.isEmpty()) continue;
                double f = words.stream().filter(jobText::contains).count() / (double) words.size();
                if (f > best) { best = f; bestJob = want; }
            }
            parts.add(part("duty", "직무 일치", best, bestJob == null ? "희망 직무와 겹치는 표현 없음" : "희망 직무 '" + bestJob + "'와 일치"));
        }

        // 프로젝트: best project's overlap with the posting's skills (4 shared = full), projects older than 2 years x0.7
        if (allJobSkills.isEmpty()) {
            parts.add(part("project", "프로젝트", null, "공고에 기술 정보가 없어 확인 필요"));
        } else if (p.projects().isEmpty()) {
            parts.add(part("project", "프로젝트", 0.0, "프로필에 프로젝트를 입력하면 계산됩니다"));
        } else {
            double best = 0;
            String bestName = null;
            for (Proj pr : p.projects()) {
                long overlap = pr.techStack().stream().map(SkillNames::normalize).distinct().filter(allJobSkills::contains).count();
                double f = Math.min(1.0, overlap / (double) Math.min(allJobSkills.size(), 4));
                boolean recent = pr.endDate() == null || !pr.endDate().isBefore(today.minusYears(2));
                f *= recent ? 1.0 : 0.7;
                if (f > best) { best = f; bestName = pr.name(); }
            }
            parts.add(part("project", "프로젝트", best, bestName == null ? "공고 기술을 쓴 프로젝트 없음" : "'" + bestName + "' 관련"));
        }

        // 관련 경험: months of work/intern experience mentioning the posting's skills or title words, vs required years (min 1)
        List<String> topicWords = new ArrayList<>(allJobSkills);
        topicWords.addAll(words(roleText(j.title())));
        long months = 0;
        for (Exp e : p.experiences()) {
            if (!"WORK".equals(e.type()) && !"INTERN".equals(e.type()) || e.start() == null) continue;
            String text = roleText(e.text());
            if (topicWords.stream().anyMatch(text::contains)) months += monthsBetween(e.start(), e.end(), today);
        }
        int targetYears = j.careerMinYears() == null ? 1 : Math.max(1, j.careerMinYears());
        parts.add(part("experience", "관련 경험", Math.min(1.0, months / (targetYears * 12.0)),
                months == 0 ? "관련 인턴·경력 없음" : "관련 경력 약 " + months + "개월"));

        // 희망 조건: region / employment type / 신입·경력, only the ones both sides state
        int compared = 0, met = 0;
        List<String> notes = new ArrayList<>();
        if (j.region() != null && !p.desiredRegions().isEmpty()) {
            compared++;
            String jr = flat(j.region());
            if (p.desiredRegions().stream().anyMatch(r -> !flat(r).isEmpty() && jr.contains(flat(r)))) { met++; notes.add("지역 일치"); }
            else notes.add("지역 불일치");
        }
        if (j.employmentType() != null && !p.employmentTypes().isEmpty()) {
            compared++;
            String je = flat(j.employmentType());
            if (p.employmentTypes().stream().anyMatch(t -> !flat(t).isEmpty() && je.contains(flat(t)))) { met++; notes.add("고용형태 일치"); }
            else notes.add("고용형태 불일치");
        }
        Boolean newcomerOk = newcomerOk(j);
        if (newcomerOk != null && ("NEW".equals(p.careerLevel()) || "EXPERIENCED".equals(p.careerLevel()))) {
            compared++;
            boolean ok = "NEW".equals(p.careerLevel()) ? newcomerOk : (j.careerMinYears() != null && j.careerMinYears() > 0) || nz(j.careerRequirement()).contains("경력");
            if (ok) { met++; notes.add("신입/경력 일치"); } else notes.add("신입/경력 불일치");
        }
        parts.add(part("condition", "희망 조건", compared == 0 ? null : met / (double) compared,
                compared == 0 ? "비교할 조건 없음" : String.join(", ", notes)));

        // 우대사항
        if (preferred.isEmpty()) {
            parts.add(part("preferred", "우대사항", null, "공고에 우대 기술 정보 없음"));
        } else {
            long h = preferred.stream().filter(held::containsKey).count();
            parts.add(part("preferred", "우대사항", h / (double) preferred.size(), h + "/" + preferred.size() + "개 보유"));
        }

        int got = 0, max = 0;
        for (Part pt : parts) if (pt.points() != null) { got += pt.points(); max += pt.max(); }
        int score = max == 0 ? 0 : (int) Math.round(100.0 * got / max);

        List<String> reqNotes = new ArrayList<>();
        Check career = careerCheck(p, j, today, reqNotes);
        Check edu = educationCheck(j, reqNotes);
        Check overall = career == Check.NOT_MET || edu == Check.NOT_MET ? Check.NOT_MET
                : career == Check.UNKNOWN || edu == Check.UNKNOWN ? Check.UNKNOWN : Check.MET;
        return new Result(score, parts, matched, missing, overall, reqNotes);
    }

    private Part part(String key, String label, Double fraction, String note) {
        int w = weights.getOrDefault(key, 0);
        return new Part(key, label, fraction == null ? null : (int) Math.round(w * fraction), w, note);
    }

    private static Check careerCheck(Profile p, Job j, LocalDate today, List<String> notes) {
        Integer min = j.careerMinYears();
        if (min == null) { notes.add("경력 조건: 원문 확인 필요"); return Check.UNKNOWN; }
        if (min == 0) return Check.MET;
        long months = p.experiences().stream().filter(e -> "WORK".equals(e.type()) && e.start() != null)
                .mapToLong(e -> monthsBetween(e.start(), e.end(), today)).sum();
        if (months >= min * 12L) return Check.MET;
        notes.add("경력 " + min + "년 이상 요구 (입력된 경력 약 " + months / 12 + "년 " + months % 12 + "개월)");
        return Check.NOT_MET;
    }

    private static Check educationCheck(Job j, List<String> notes) {
        String e = nz(j.educationRequirement());
        if (e.isBlank() || e.contains("무관")) return Check.MET;
        notes.add("학력 조건 '" + e + "': 직접 확인 필요"); // the profile does not record degree level
        return Check.UNKNOWN;
    }

    private static Boolean newcomerOk(Job j) {
        if (j.careerMinYears() != null) return j.careerMinYears() == 0 || nz(j.careerRequirement()).contains("신입");
        String c = nz(j.careerRequirement());
        if (c.contains("신입")) return true;
        if (c.contains("경력")) return false;
        return null;
    }

    private static double proficiencyWeight(Integer p) {
        return p == null ? 0.8 : 0.6 + 0.1 * (Math.max(1, Math.min(5, p)) - 1);
    }

    private static long monthsBetween(LocalDate start, LocalDate end, LocalDate today) {
        LocalDate e = end == null || end.isAfter(today) ? today : end;
        return Math.max(0, ChronoUnit.MONTHS.between(start, e));
    }

    private static List<String> norm(List<String> skills) {
        return skills.stream().map(SkillNames::normalize).filter(s -> !s.isEmpty()).distinct().toList();
    }

    // role words: "서버"/"backend" -> "백엔드" etc., so "백엔드 개발자" matches "서버 개발자"
    private static final Map<String, String> ROLE_ALIASES = Map.of(
            "서버", "백엔드", "backend", "백엔드", "server", "백엔드", "back-end", "백엔드",
            "frontend", "프론트엔드", "front-end", "프론트엔드", "프론트", "프론트엔드", "웹프론트", "프론트엔드",
            "developer", "개발자", "engineer", "엔지니어");

    static String roleText(String s) {
        StringBuilder b = new StringBuilder();
        for (String w : nz(s).toLowerCase(Locale.ROOT).split("[\\s,/·()\\[\\]>]+")) {
            if (w.isEmpty()) continue;
            b.append(ROLE_ALIASES.getOrDefault(w, w)).append(' ');
        }
        return b.toString();
    }

    private static List<String> words(String s) {
        return List.of(s.split(" ")).stream().filter(w -> w.length() >= 2).distinct().toList();
    }

    private static String flat(String s) {
        return nz(s).toLowerCase(Locale.ROOT).replaceAll("[\\s>·,]", "");
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
