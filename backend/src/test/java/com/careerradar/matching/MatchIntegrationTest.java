package com.careerradar.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careerradar.TestAuth;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MatchIntegrationTest {

    static final String BODY = """
            [주요업무] Spring Boot 기반 결제 API 개발 및 운영
            [자격요건] Java 개발 경험, 관계형 데이터베이스(MySQL) 이해
            [우대사항] AWS 운영 경험""";

    /** Answers like a model would, including one invented skill and one invented project that must be dropped. */
    @TestConfiguration
    static class FakeLlm {
        static final List<String> prompts = new ArrayList<>();
        static volatile boolean fail;

        @Bean
        @Primary
        LlmClient fakeLlmClient() {
            return new LlmClient() {
                @Override public boolean isConfigured() { return true; }
                @Override public Reply generateJson(String prompt) {
                    prompts.add(prompt);
                    if (fail) throw new LlmException("down", 2);
                    if (prompt.contains("요구조건을 추출")) {
                        return new Reply("""
                                {"requiredSkills":[{"name":"Java","quote":"Java 개발 경험"},{"name":"MySQL","quote":"데이터베이스(MySQL)"},
                                                   {"name":"Kafka","quote":"Kafka 대용량 처리 경험"},
                                                   {"name":"Kubernetes","quote":"Java 개발 경험"}],
                                 "preferredSkills":[{"name":"AWS","quote":"AWS 운영 경험"}],
                                 "careerMinYears":5,"careerQuote":"Spring Boot 기반 결제 API",
                                 "duties":[{"text":"결제 API 개발","quote":"결제 API 개발 및 운영"}],
                                 "qualifications":[],"preferences":[]}""", 100, 50, 1);
                    }
                    return new Reply("""
                            {"summary":"Java와 Spring Boot 경험이 공고의 결제 API 업무와 맞습니다.",
                             "matchedProjects":[{"project":"결제 시스템","reason":"Spring Boot 사용"},{"project":"없는 프로젝트","reason":"x"}],
                             "gaps":["AWS 경험"],"toImprove":["AWS 기초 학습"],"unknowns":["연봉 확인 필요"]}""", 200, 80, 1);
                }
            };
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        FakeLlm.prompts.clear();
        FakeLlm.fail = false;
        jdbc.update("delete from llm_calls");
    }

    private ResultActions send(MockHttpServletRequestBuilder req, String auth, String json) throws Exception {
        if (json != null) req.contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(req.header("Authorization", auth));
    }

    private String body(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    /** A user with a backend profile and one pasted posting; returns [auth, jobId]. */
    private Object[] setUp() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(put("/api/profile"), a, """
                {"name":"테스터","desiredJobs":["백엔드 개발자"],"desiredRegions":["서울"],"careerLevel":"NEW"}""").andExpect(status().isOk());
        for (String s : new String[] {"Java", "Spring Boot", "MySQL"}) {
            send(post("/api/profile/skills"), a, "{\"name\":\"%s\",\"category\":\"ETC\",\"proficiency\":4}".formatted(s)).andExpect(status().isCreated());
        }
        send(post("/api/profile/projects"), a, """
                {"name":"결제 시스템","techStack":["Java","Spring Boot"]}""").andExpect(status().isCreated());
        String job = body(send(post("/api/jobs/manual"), a, """
                {"url":"https://example.test/p/1","companyName":"매칭테스트회사","title":"백엔드 개발자","region":"서울",
                 "body":%s}""".formatted(quote(BODY)))
                .andExpect(status().isCreated()));
        return new Object[] {a, ((Number) JsonPath.read(job, "$.data.id")).longValue()};
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    @Test
    void scoresWithoutLlmAndExplainNeedsConsent() throws Exception {
        Object[] s = setUp();
        String a = (String) s[0];
        long id = (Long) s[1];

        send(get("/api/matches"), a, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[?(@.jobId == " + id + ")].score").isNotEmpty());
        send(get("/api/matches/" + id), a, null)
                .andExpect(jsonPath("$.data.explanationStatus").value("CONSENT_REQUIRED"))
                .andExpect(jsonPath("$.data.breakdown.length()").value(6));
        send(post("/api/matches/" + id + "/explain"), a, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AI_CONSENT_REQUIRED"));
        assertThat(FakeLlm.prompts).isEmpty();
    }

    @Test
    void explainVerifiesQuotesCachesAndHidesPersonalData() throws Exception {
        Object[] s = setUp();
        String a = (String) s[0];
        long id = (Long) s[1];
        send(put("/api/settings"), a, "{\"aiConsent\":true}").andExpect(jsonPath("$.data.aiConsent").value(true));

        String first = body(send(post("/api/matches/" + id + "/explain"), a, null).andExpect(status().isOk()));
        assertThat(FakeLlm.prompts).hasSize(2); // extract + explain
        List<String> required = JsonPath.read(first, "$.data.requirements.requiredSkills[*].text");
        assertThat(required).as("Kafka quote not in body; Kubernetes not named in its quote").containsExactly("java", "mysql");
        assertThat((Object) JsonPath.read(first, "$.data.requirements.careerMinYears")).as("career number not in its quote").isNull();
        assertThat((String) JsonPath.read(first, "$.data.explanationStatus")).isEqualTo("READY");
        List<String> projects = JsonPath.read(first, "$.data.explanation.matchedProjects[*].project");
        assertThat(projects).containsExactly("결제 시스템");
        assertThat(FakeLlm.prompts.get(1)).doesNotContain("테스터").doesNotContain("@example");

        send(post("/api/matches/" + id + "/explain"), a, null).andExpect(status().isOk());
        assertThat(FakeLlm.prompts).as("same inputs reuse the stored explanation").hasSize(2);

        send(post("/api/profile/skills"), a, "{\"name\":\"AWS\",\"category\":\"CLOUD\",\"proficiency\":2}").andExpect(status().isCreated());
        send(get("/api/matches/" + id), a, null).andExpect(jsonPath("$.data.explanationStatus").value("NONE"));
        send(post("/api/matches/" + id + "/explain"), a, null).andExpect(status().isOk());
        assertThat(FakeLlm.prompts).as("profile changed: explain again, requirements stay cached").hasSize(3);

        send(put("/api/settings"), a, "{\"aiConsent\":false}").andExpect(status().isOk());
        long userId = ((Number) JsonPath.read(body(send(get("/api/auth/me"), a, null)), "$.data.id")).longValue();
        assertThat(jdbc.queryForObject("select count(*) from job_matches where user_id = ?", Integer.class, userId)).isZero();
    }

    @Test
    void failuresAndDailyLimitKeepScores() throws Exception {
        Object[] s = setUp();
        String a = (String) s[0];
        long id = (Long) s[1];
        send(put("/api/settings"), a, "{\"aiConsent\":true}");

        FakeLlm.fail = true;
        send(post("/api/matches/" + id + "/explain"), a, null)
                .andExpect(status().isBadGateway()).andExpect(jsonPath("$.error.code").value("LLM_FAILED"));
        send(get("/api/matches/" + id), a, null).andExpect(status().isOk()).andExpect(jsonPath("$.data.score").isNumber());
        assertThat(jdbc.queryForObject("select count(*) from llm_calls", Integer.class)).as("retry counted").isEqualTo(2);

        jdbc.update("insert into llm_calls (purpose, called_at, success, latency_ms) select 'EXPLAIN', now(6), true, 1 from dual"
                + " union all select 'EXPLAIN', now(6), true, 1 from dual union all select 'EXPLAIN', now(6), true, 1 from dual"
                + " union all select 'EXPLAIN', now(6), true, 1 from dual union all select 'EXPLAIN', now(6), true, 1 from dual");
        FakeLlm.fail = false;
        send(post("/api/matches/" + id + "/explain"), a, null)
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error.code").value("AI_DAILY_LIMIT"));
    }

    @Test
    void otherUsersPostingIs404() throws Exception {
        Object[] s = setUp();
        String b = TestAuth.newUser(mvc);
        send(get("/api/matches/" + s[1]), b, null).andExpect(status().isNotFound());
        send(post("/api/matches/" + s[1] + "/explain"), b, null).andExpect(status().isNotFound());
        send(get("/api/matches").param("minScore", "101"), b, null).andExpect(jsonPath("$.data.total").value(0));
        send(get("/api/settings"), b, null).andExpect(jsonPath("$.data.aiConsent").value(false))
                .andExpect(jsonPath("$.data.aiConfigured").value(true));
    }
}
