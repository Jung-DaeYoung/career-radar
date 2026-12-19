package com.careerradar.matching;

import static org.assertj.core.api.Assertions.assertThat;

import com.careerradar.matching.ScoreCalculator.Check;
import com.careerradar.matching.ScoreCalculator.Exp;
import com.careerradar.matching.ScoreCalculator.Job;
import com.careerradar.matching.ScoreCalculator.Part;
import com.careerradar.matching.ScoreCalculator.Proj;
import com.careerradar.matching.ScoreCalculator.Profile;
import com.careerradar.matching.ScoreCalculator.Result;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ScoreCalculatorTest {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 20);
    static final Map<String, Integer> W = Map.of("skill", 30, "duty", 25, "project", 20, "experience", 10, "condition", 10, "preferred", 5);
    final ScoreCalculator calc = new ScoreCalculator(W);

    static Profile backendNewcomer() {
        return new Profile(List.of("백엔드 개발자"), List.of("서울"), List.of("정규직"), "NEW",
                Map.of("java", 5, "spring boot", 3, "mysql", 1),
                List.of(new Proj("커리어 레이더", List.of("Java", "SpringBoot", "MySQL", "React"), null)),
                List.of(new Exp("INTERN", "백엔드 인턴 java api 개발", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 7, 1))));
    }

    static Job backendJob() {
        return new Job("서버 개발자 신입", "소프트웨어 개발", List.of(), "정규직", 0, "신입", "학력무관", "서울 > 강남구",
                List.of("java", "spring boot", "jpa", "mysql"), List.of(), List.of());
    }

    static Part part(Result r, String key) {
        return r.breakdown().stream().filter(p -> p.key().equals(key)).findFirst().orElseThrow();
    }

    @Test
    void sameInputSameScore() {
        Result a = calc.score(backendNewcomer(), backendJob(), TODAY);
        Result b = calc.score(backendNewcomer(), backendJob(), TODAY);
        assertThat(a).isEqualTo(b);
    }

    @Test
    void eachPartFollowsItsRule() {
        Result r = calc.score(backendNewcomer(), backendJob(), TODAY);
        // skill: java 1.0 + spring boot 0.8 + mysql 0.6 = 2.4 of 4 required -> 0.6 * 30 = 18
        assertThat(part(r, "skill").points()).isEqualTo(18);
        assertThat(r.matchedSkills()).containsExactly("java", "spring boot", "mysql");
        assertThat(r.missingSkills()).containsExactly("jpa");
        // duty: "백엔드 개발자" vs "서버 개발자" (서버 = 백엔드) -> full
        assertThat(part(r, "duty").points()).isEqualTo(25);
        // project: 3 shared skills (java, spring boot alias, mysql) of min(4,4) -> 0.75 * 20 = 15
        assertThat(part(r, "project").points()).isEqualTo(15);
        // experience: 6 relevant intern months of 12 -> 5
        assertThat(part(r, "experience").points()).isEqualTo(5);
        // condition: region, employment type, newcomer all match
        assertThat(part(r, "condition").points()).isEqualTo(10);
        // preferred: posting gives none -> excluded, not zero
        assertThat(part(r, "preferred").points()).isNull();
        // total = (18+25+15+5+10) / 95
        assertThat(r.score()).isEqualTo(Math.round(100f * 73 / 95));
        assertThat(r.requiredCheck()).isEqualTo(Check.MET);
    }

    @Test
    void weightsComeFromConfig() {
        ScoreCalculator skillOnly = new ScoreCalculator(Map.of("skill", 100));
        Result r = skillOnly.score(backendNewcomer(), backendJob(), TODAY);
        assertThat(r.score()).isEqualTo(60); // 2.4 / 4
    }

    @Test
    void aiRequiredSkillsReplaceKeywordsAndPreferredCount() {
        Job j = new Job("백엔드 개발자", null, List.of(), null, null, null, null, null,
                List.of("java", "jpa"), List.of("java"), List.of("aws", "docker"));
        Result r = calc.score(backendNewcomer(), j, TODAY);
        assertThat(r.missingSkills()).isEmpty();
        assertThat(part(r, "preferred").points()).isZero();
        assertThat(r.requiredCheck()).as("no career info").isEqualTo(Check.UNKNOWN);
    }

    @Test
    void missingCareerIsNotMetAndShown() {
        Job senior = new Job("백엔드 개발자", null, List.of(), "정규직", 3, "경력 3년 이상", "대학교졸업(4년)이상", "서울",
                List.of("java"), List.of(), List.of());
        Result r = calc.score(backendNewcomer(), senior, TODAY);
        assertThat(r.requiredCheck()).isEqualTo(Check.NOT_MET);
        assertThat(r.requiredNotes()).anyMatch(n -> n.contains("경력 3년")).anyMatch(n -> n.contains("학력"));
        assertThat(part(r, "condition").note()).contains("신입/경력 불일치");
    }

    @Test
    void emptyProfileScoresZeroWithoutCrashing() {
        Profile empty = new Profile(List.of(), List.of(), List.of(), null, Map.of(), List.of(), List.of());
        Result r = calc.score(empty, backendJob(), TODAY);
        assertThat(r.score()).isZero();
        assertThat(part(r, "duty").note()).contains("희망 직무");
    }

    @Test
    void oldProjectsCountLess() {
        Profile old = new Profile(List.of(), List.of(), List.of(), null, Map.of(),
                List.of(new Proj("옛날", List.of("java", "spring boot", "jpa", "mysql"), LocalDate.of(2020, 1, 1))), List.of());
        assertThat(part(calc.score(old, backendJob(), TODAY), "project").points()).isEqualTo(14); // 20 * 0.7
    }
}
