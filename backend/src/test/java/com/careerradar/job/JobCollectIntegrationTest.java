package com.careerradar.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careerradar.TestAuth;
import com.careerradar.job.source.JobSourceAdapter;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JobCollectIntegrationTest {

    /** Extra sources for this test only: one always fails, one re-publishes a MOCK posting, one has a 1-call daily limit. */
    @TestConfiguration
    static class TestSources {

        static JobSourceAdapter adapter(String code, int limit, JobSourceAdapter.FetchResult result) {
            return new JobSourceAdapter() {
                @Override public String code() { return code; }
                @Override public String displayName() { return code; }
                @Override public String accessType() { return "API"; }
                @Override public boolean isConfigured() { return true; }
                @Override public int dailyCallLimit() { return limit; }
                @Override public FetchResult fetch(Instant since, int maxCalls) { return result; }
            };
        }

        @Bean
        JobSourceAdapter failing() {
            return adapter("T_FAIL", 0, new JobSourceAdapter.FetchResult(List.of(), 1, "boom", true));
        }

        @Bean
        JobSourceAdapter duplicate() {
            LocalDate deadline = LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(2); // same as MOCK m1
            JobContent same = new JobContent("dup-1", "https://example.com/dup/1", "(테스트) 레이더소프트",
                    "백엔드 개발자 (Java/Spring) 신입", null, null, "신입", 0, null, "서울", null, null, null, deadline, true, List.of());
            return adapter("T_DUP", 0, new JobSourceAdapter.FetchResult(List.of(same), 1, null, false));
        }

        @Bean
        JobSourceAdapter crashing() { // a bug inside the adapter/store path, not a reported error
            return new JobSourceAdapter() {
                @Override public String code() { return "T_CRASH"; }
                @Override public String displayName() { return "T_CRASH"; }
                @Override public String accessType() { return "API"; }
                @Override public boolean isConfigured() { return true; }
                @Override public int dailyCallLimit() { return 0; }
                @Override public FetchResult fetch(Instant since, int maxCalls) { throw new IllegalStateException("bug"); }
            };
        }

        @Bean
        JobSourceAdapter longValues() {
            JobContent c = new JobContent("long-1", "https://example.com/long/1", "긴값회사", "x".repeat(500),
                    "직무,".repeat(200), null, null, null, null, "지역,".repeat(200), null, null, null, null, true, List.of());
            return adapter("T_LONG", 0, new JobSourceAdapter.FetchResult(List.of(c), 1, null, false));
        }

        @Bean
        JobSourceAdapter limited() {
            return adapter("T_LIMIT", 1, new JobSourceAdapter.FetchResult(List.of(), 1, null, false));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private ResultActions send(MockHttpServletRequestBuilder req, String auth, String json) throws Exception {
        if (json != null) req.contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(req.header("Authorization", auth));
    }

    private String collect(String auth, String sourcesJson) throws Exception {
        return send(post("/api/collect"), auth, sourcesJson).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private int mockPostCount() {
        return jdbc.queryForObject("select count(*) from job_posts p join job_sources s on s.id = p.source_id where s.code = 'MOCK'", Integer.class);
    }

    @Test
    void collectingTwiceCreatesNoDuplicates() throws Exception {
        String a = TestAuth.newUser(mvc);
        collect(a, "{\"sources\":[\"MOCK\"]}");
        String second = collect(a, "{\"sources\":[\"MOCK\"]}");
        assertThat((Integer) JsonPath.read(second, "$.data[0].createdCount")).isZero();
        assertThat((String) JsonPath.read(second, "$.data[0].result")).isEqualTo("SUCCESS");
        assertThat(mockPostCount()).isEqualTo(6);
    }

    @Test
    void oneFailingSourceDoesNotStopOthers() throws Exception {
        String a = TestAuth.newUser(mvc);
        String body = collect(a, null);
        List<String> failed = JsonPath.read(body, "$.data[?(@.sourceCode == 'T_FAIL')].result");
        List<Integer> attempts = JsonPath.read(body, "$.data[?(@.sourceCode == 'T_FAIL')].attempts");
        List<String> mock = JsonPath.read(body, "$.data[?(@.sourceCode == 'MOCK')].result");
        assertThat(failed).containsExactly("FAILED");
        assertThat(attempts).containsExactly(3); // retried
        assertThat(mock).containsExactly("SUCCESS");
        List<String> crashed = JsonPath.read(body, "$.data[?(@.sourceCode == 'T_CRASH')].result");
        assertThat(crashed).as("a thrown exception still leaves a FAILED run").containsExactly("FAILED");
        List<String> longOne = JsonPath.read(body, "$.data[?(@.sourceCode == 'T_LONG')].result");
        assertThat(longOne).as("over-long source values are cut, not fatal").containsExactly("SUCCESS");
        List<String> saramin = JsonPath.read(body, "$.data[?(@.sourceCode == 'SARAMIN')]");
        assertThat(saramin).as("unconfigured source is never run").isEmpty();

        send(get("/api/sources"), a, null)
                .andExpect(jsonPath("$.data[?(@.code == 'SARAMIN')].status").value("NOT_CONFIGURED"))
                .andExpect(jsonPath("$.data[?(@.code == 'T_FAIL')].status").value("ERROR"))
                .andExpect(jsonPath("$.data[?(@.code == 'MOCK')].status").value("OK"));
    }

    @Test
    void dailyLimitSkipsFurtherRuns() throws Exception {
        String a = TestAuth.newUser(mvc);
        collect(a, "{\"sources\":[\"T_LIMIT\"]}");
        String second = collect(a, "{\"sources\":[\"T_LIMIT\"]}");
        assertThat((String) JsonPath.read(second, "$.data[0].result")).isEqualTo("SKIPPED");
        assertThat((Integer) JsonPath.read(second, "$.data[0].apiCalls")).isZero();
    }

    @Test
    void crossSourceDuplicateIsLinkedNotMerged() throws Exception {
        String a = TestAuth.newUser(mvc);
        collect(a, "{\"sources\":[\"MOCK\"]}");
        collect(a, "{\"sources\":[\"T_DUP\"]}");

        Long mockId = jdbc.queryForObject("select p.id from job_posts p join job_sources s on s.id = p.source_id where s.code='MOCK' and p.external_id='m1'", Long.class);
        Long dupOf = jdbc.queryForObject("select p.duplicate_of_id from job_posts p join job_sources s on s.id = p.source_id where s.code='T_DUP' and p.external_id='dup-1'", Long.class);
        assertThat(dupOf).isEqualTo(mockId);

        send(get("/api/jobs").param("q", "레이더소프트"), a, null)
                .andExpect(jsonPath("$.data.total").value(1)) // one row per duplicate group
                .andExpect(jsonPath("$.data.items[0].id").value(mockId));
        send(get("/api/jobs").param("q", "레이더소프트").param("source", "T_DUP"), a, null)
                .andExpect(jsonPath("$.data.total").value(1)); // the linked copy is findable by its own source

        jdbc.update("update job_posts set status='CLOSED' where id = ?", mockId);
        send(get("/api/jobs").param("q", "레이더소프트"), a, null)
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].sourceCode").value("T_DUP")); // still-open copy surfaces
        jdbc.update("update job_posts set status='OPEN' where id = ?", mockId);
        send(get("/api/jobs/" + mockId), a, null)
                .andExpect(jsonPath("$.data.otherSources[0].sourceName").value("T_DUP"))
                .andExpect(jsonPath("$.data.keywords", Matchers.hasItem("java")));
    }

    @Test
    void searchFilters() throws Exception {
        String a = TestAuth.newUser(mvc);
        collect(a, "{\"sources\":[\"MOCK\"]}");
        send(get("/api/jobs").param("source", "MOCK").param("skills", "Spring Boot"), a, null)
                .andExpect(jsonPath("$.data.items[*].title", Matchers.everyItem(Matchers.anyOf(
                        Matchers.containsString("백엔드"), Matchers.containsString("서버")))))
                .andExpect(jsonPath("$.data.total").value(2));
        send(get("/api/jobs").param("source", "MOCK").param("career", "EXPERIENCED"), a, null)
                .andExpect(jsonPath("$.data.items[*].careerRequirement", Matchers.everyItem(Matchers.containsString("경력"))));
        send(get("/api/jobs").param("source", "MOCK").param("sort", "deadline"), a, null)
                .andExpect(jsonPath("$.data.items[0].title").value("백엔드 개발자 (Java/Spring) 신입")); // D-2 first
        send(get("/api/jobs").param("q", "100%_"), a, null).andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        send(get("/api/jobs").param("status", "NOPE"), a, null).andExpect(status().isBadRequest());
        send(get("/api/jobs/999999999"), a, null).andExpect(status().isNotFound());
    }

    @Test
    void manualLinksArePrivateToTheirOwner() throws Exception {
        String a = TestAuth.newUser(mvc);
        String b = TestAuth.newUser(mvc);
        String created = send(post("/api/jobs/manual"), a, """
                {"url":"https://www.wanted.co.kr/wd/1","companyName":"원티드에서 본 회사","title":"백엔드 엔지니어","deadlineAt":"2099-01-01"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sourceCode").value("LINK_ONLY"))
                .andExpect(jsonPath("$.data.owned").value(true))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(created, "$.data.id")).longValue();

        send(get("/api/jobs").param("q", "원티드에서 본 회사"), a, null).andExpect(jsonPath("$.data.total").value(1));
        send(get("/api/jobs").param("q", "원티드에서 본 회사"), b, null).andExpect(jsonPath("$.data.total").value(0));
        send(get("/api/jobs/" + id), b, null).andExpect(status().isNotFound());
        send(put("/api/jobs/manual/" + id), b, "{\"url\":\"https://x.test\",\"companyName\":\"x\",\"title\":\"x\"}").andExpect(status().isNotFound());
        send(delete("/api/jobs/manual/" + id), b, null).andExpect(status().isNotFound());

        send(post("/api/jobs/manual"), a, "{\"url\":\"javascript:alert(1)\",\"companyName\":\"x\",\"title\":\"x\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.details.url").exists());

        send(put("/api/jobs/manual/" + id), a, """
                {"url":"https://www.wanted.co.kr/wd/1","companyName":"원티드에서 본 회사","title":"백엔드 엔지니어","deadlineAt":"2000-01-01"}""")
                .andExpect(jsonPath("$.data.status").value("CLOSED")); // past deadline
        send(get("/api/jobs").param("q", "원티드에서 본 회사"), a, null).andExpect(jsonPath("$.data.total").value(0));
        send(get("/api/jobs").param("q", "원티드에서 본 회사").param("status", "ALL"), a, null).andExpect(jsonPath("$.data.total").value(1));

        send(delete("/api/jobs/manual/" + id), a, null).andExpect(status().isOk());
    }

    @Test
    void deletingAccountRemovesSavedLinks() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(post("/api/jobs/manual"), a, "{\"url\":\"https://x.test/1\",\"companyName\":\"c\",\"title\":\"t\"}").andExpect(status().isCreated());
        long userId = ((Number) JsonPath.read(send(get("/api/auth/me"), a, null).andReturn().getResponse().getContentAsString(), "$.data.id")).longValue();
        send(delete("/api/auth/me"), a, "{\"password\":\"password123\"}").andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from job_posts where owner_user_id = ?", Integer.class, userId)).isZero();
    }
}
