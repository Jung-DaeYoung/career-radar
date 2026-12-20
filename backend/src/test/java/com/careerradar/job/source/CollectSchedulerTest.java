package com.careerradar.job.source;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careerradar.TestAuth;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CollectSchedulerTest {

    @Autowired CollectScheduler scheduler;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

    @Test
    void scheduledRunRecordsRunsAndClosesExpiredPostings() throws Exception {
        // a saved link is never re-fetched, so only the scheduled closeExpired can close it
        String auth = TestAuth.newUser(mvc);
        String body = mvc.perform(post("/api/jobs/manual").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.test/x\",\"companyName\":\"c\",\"title\":\"t\",\"deadlineAt\":\"%s\"}"
                                .formatted(LocalDate.now().plusDays(1))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.data.id");
        jdbc.update("update job_posts set deadline_at = ? where id = ?", LocalDate.now().minusDays(1), id);
        long before = jdbc.queryForObject("select count(*) from crawl_runs where trigger_type = 'SCHEDULED'", Long.class);

        scheduler.run(); // MOCK is the only configured source in tests (Saramin has no key)

        assertThat(jdbc.queryForObject("select count(*) from crawl_runs where trigger_type = 'SCHEDULED'", Long.class))
                .as("one SCHEDULED run for MOCK").isEqualTo(before + 1);
        assertThat(jdbc.queryForObject("select status from job_posts where id = ?", String.class, id)).isEqualTo("CLOSED");
    }
}
