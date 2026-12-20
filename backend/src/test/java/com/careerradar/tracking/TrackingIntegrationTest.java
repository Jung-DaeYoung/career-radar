package com.careerradar.tracking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careerradar.TestAuth;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TrackingIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    private ResultActions send(MockHttpServletRequestBuilder req, String auth, String json) throws Exception {
        if (json != null) req = req.contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(req.header("Authorization", auth));
    }

    private static <T> T read(ResultActions r, String path) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), path);
    }

    /** A user-saved posting: visible only to its owner. */
    private long manualJob(String auth, String company) throws Exception {
        Integer id = read(send(post("/api/jobs/manual"), auth, """
                {"url":"https://example.test/job","companyName":"%s","title":"백엔드 신입","deadlineAt":"%s"}"""
                .formatted(company, java.time.LocalDate.now().plusDays(3))).andExpect(status().isCreated()), "$.data.id");
        return id;
    }

    private long track(String auth, long jobId) throws Exception {
        Integer id = read(send(post("/api/applications"), auth, "{\"jobPostId\":" + jobId + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("INTERESTED")), "$.data.id");
        return id;
    }

    @Test
    void statusChangesAreRecordedInHistory() throws Exception {
        String a = TestAuth.newUser(mvc);
        long app = track(a, manualJob(a, "레이더"));

        send(patch("/api/applications/" + app), a, "{\"status\":\"APPLIED\",\"appliedAt\":\"2026-12-20\",\"memo\":\"자소서 제출\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPLIED"))
                .andExpect(jsonPath("$.data.memo").value("자소서 제출"));
        // memo only: no history row
        send(patch("/api/applications/" + app), a, "{\"memo\":\"면접 준비\"}")
                .andExpect(jsonPath("$.data.status").value("APPLIED"));
        send(patch("/api/applications/" + app), a, "{\"status\":\"INTERVIEWING\"}").andExpect(status().isOk());

        send(get("/api/applications/" + app + "/history"), a, null)
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].fromStatus").doesNotExist())
                .andExpect(jsonPath("$.data[0].toStatus").value("INTERESTED"))
                .andExpect(jsonPath("$.data[1].fromStatus").value("INTERESTED"))
                .andExpect(jsonPath("$.data[1].toStatus").value("APPLIED"))
                .andExpect(jsonPath("$.data[2].fromStatus").value("APPLIED"))
                .andExpect(jsonPath("$.data[2].toStatus").value("INTERVIEWING"));

        send(get("/api/applications?status=INTERVIEWING"), a, null)
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].companyName").value("레이더"));
        send(get("/api/applications?status=APPLIED"), a, null).andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void secondTrackOfSamePostingIsConflict() throws Exception {
        String a = TestAuth.newUser(mvc);
        long job = manualJob(a, "중복");
        track(a, job);
        send(post("/api/applications"), a, "{\"jobPostId\":" + job + "}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ALREADY_TRACKED"));
        send(get("/api/applications/by-job/" + job), a, null).andExpect(jsonPath("$.data.status").value("INTERESTED"));

        // the same job from another source (linked duplicate) is the same record
        long copy = manualJob(a, "중복");
        jdbc.update("update job_posts set duplicate_of_id = ? where id = ?", job, copy);
        send(post("/api/applications"), a, "{\"jobPostId\":" + copy + "}").andExpect(status().isConflict());
        send(get("/api/applications/by-job/" + copy), a, null).andExpect(jsonPath("$.data.jobPostId").value(job));
    }

    @Test
    void otherUsersRecordsAndPostingsAreNotFound() throws Exception {
        String a = TestAuth.newUser(mvc);
        String b = TestAuth.newUser(mvc);
        long job = manualJob(a, "비공개");
        long app = track(a, job);

        send(get("/api/applications/" + app + "/history"), b, null).andExpect(status().isNotFound());
        send(patch("/api/applications/" + app), b, "{\"status\":\"REJECTED\"}").andExpect(status().isNotFound());
        send(delete("/api/applications/" + app), b, null).andExpect(status().isNotFound());
        send(get("/api/applications"), b, null).andExpect(jsonPath("$.data.length()").value(0));
        send(get("/api/applications/by-job/" + job), b, null).andExpect(jsonPath("$.data").doesNotExist());
        // b can't track a's private saved link
        send(post("/api/applications"), b, "{\"jobPostId\":" + job + "}").andExpect(status().isNotFound());

        send(get("/api/applications/" + app + "/history"), a, null).andExpect(status().isOk());
    }

    @Test
    void deleteRemovesRecordAndInvalidInputIsRejected() throws Exception {
        String a = TestAuth.newUser(mvc);
        long app = track(a, manualJob(a, "삭제"));
        send(patch("/api/applications/" + app), a, "{\"memo\":\"" + "x".repeat(2001) + "\"}")
                .andExpect(status().isBadRequest());
        send(patch("/api/applications/" + app), a, "{\"status\":\"NOPE\"}").andExpect(status().isBadRequest());
        send(post("/api/applications"), a, "{}").andExpect(status().isBadRequest());

        send(delete("/api/applications/" + app), a, null).andExpect(status().isOk());
        send(get("/api/applications/" + app + "/history"), a, null).andExpect(status().isNotFound());
    }

    @Test
    void dashboardCountsOnlyTheUsersOwnRecords() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(get("/api/dashboard"), a, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applicationStats.INTERESTED").value(0))
                .andExpect(jsonPath("$.data.applicationStats.REJECTED").value(0))
                .andExpect(jsonPath("$.data.interestCompanies.length()").value(0))
                .andExpect(jsonPath("$.data.newJobs").isNumber())
                .andExpect(jsonPath("$.data.topMatches").isArray());

        long first = manualJob(a, "알파");
        track(a, first);
        long app = track(a, manualJob(a, "알파"));
        track(a, manualJob(a, "베타"));
        send(patch("/api/applications/" + app), a, "{\"status\":\"APPLIED\"}").andExpect(status().isOk());
        // deadline passed but not yet marked CLOSED (no collection ran): not "closing soon"
        jdbc.update("update job_posts set deadline_at = ? where id = ?", java.time.LocalDate.now().minusDays(1), first);

        ResultActions r = send(get("/api/dashboard"), a, null)
                .andExpect(jsonPath("$.data.applicationStats.INTERESTED").value(2))
                .andExpect(jsonPath("$.data.applicationStats.APPLIED").value(1))
                .andExpect(jsonPath("$.data.interestCompanies[0].name").value("알파"))
                .andExpect(jsonPath("$.data.interestCompanies[0].count").value(2))
                .andExpect(jsonPath("$.data.avgScore").isNumber());
        // the shared test DB may hold other postings closing sooner, so only check the list is deadline-ordered
        java.util.List<String> deadlines = read(r, "$.data.closingSoon[*].deadlineAt");
        assertThat(deadlines).isNotEmpty().isSorted().allMatch(d -> d.compareTo(java.time.LocalDate.now().toString()) >= 0);
        java.util.List<Integer> ids = read(r, "$.data.closingSoon[*].id");
        assertThat(ids).doesNotContain((int) first);

        // another user sees none of it
        send(get("/api/dashboard"), TestAuth.newUser(mvc), null)
                .andExpect(jsonPath("$.data.applicationStats.INTERESTED").value(0));
    }
}
