package com.careerradar.job.source;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.careerradar.job.JobContent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Parses a response shaped like the official job-search example; no real API call. */
class SaraminJobAdapterTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private SaraminJobAdapter adapter(String key) {
        return new SaraminJobAdapter(builder, "https://oapi.test", key, "", 5, 0);
    }

    @Test
    void notConfiguredWithoutKey() {
        assertThat(adapter("  ").isConfigured()).isFalse();
        assertThat(adapter("k").isConfigured()).isTrue();
    }

    @Test
    void mapsDocumentedFields() throws Exception {
        String body = Files.readString(Path.of("src/test/resources/fixtures/saramin-job-search.json"));
        server.expect(requestTo(Matchers.startsWith("https://oapi.test/job-search")))
                .andExpect(queryParam("access-key", "test-key"))
                .andExpect(queryParam("count", "110"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        JobSourceAdapter.FetchResult r = adapter("test-key").fetch(null, 500);

        server.verify();
        assertThat(r.error()).isNull();
        assertThat(r.apiCalls()).isEqualTo(1);
        assertThat(r.jobs()).hasSize(2);

        JobContent a = r.jobs().get(0);
        assertThat(a.externalId()).isEqualTo("27614114");
        assertThat(a.companyName()).isEqualTo("(주)테스트컴퍼니");
        assertThat(a.title()).isEqualTo("백엔드 개발자 > 신입 모집");
        assertThat(a.region()).isEqualTo("서울 > 강남구,서울 > 서초구");
        assertThat(a.careerMinYears()).isZero();
        assertThat(a.employmentType()).isEqualTo("정규직");
        assertThat(a.deadlineAt()).isEqualTo(LocalDate.of(2026, 7, 3)); // 1783036800 in KST
        assertThat(a.open()).isTrue();
        assertThat(a.keywords()).containsExactly("java", "spring boot", "jpa");
        assertThat(a.body()).isNull(); // the API provides no posting body

        JobContent b = r.jobs().get(1);
        assertThat(b.deadlineAt()).as("상시 has no real deadline").isNull();
        assertThat(b.careerMinYears()).isEqualTo(2); // string "2" accepted
        assertThat(b.open()).isFalse();
    }

    @Test
    void dailyLimitErrorIsNotRetryable() {
        server.expect(requestTo(Matchers.startsWith("https://oapi.test/job-search")))
                .andRespond(withSuccess("{\"code\":4,\"message\":\"일일 최대 요청 가능 횟수 초과\"}", MediaType.APPLICATION_JSON));

        JobSourceAdapter.FetchResult r = adapter("k").fetch(null, 500);

        assertThat(r.jobs()).isEmpty();
        assertThat(r.error()).contains("4").doesNotContain("access-key=");
        assertThat(r.retryable()).isFalse();
    }

    @Test
    void serverErrorIsRetryable() {
        server.expect(requestTo(Matchers.startsWith("https://oapi.test/job-search"))).andRespond(withServerError());
        JobSourceAdapter.FetchResult r = adapter("k").fetch(null, 500);
        assertThat(r.retryable()).isTrue();
        assertThat(r.error()).doesNotContain("k&");
    }

    @Test
    void cutOffFetchReportsWhereToResume() {
        StringBuilder jobs = new StringBuilder();
        for (int i = 0; i < 110; i++) {
            if (i > 0) jobs.append(',');
            jobs.append("{\"id\":\"").append(i).append("\",\"url\":\"https://x.test/").append(i)
                .append("\",\"active\":1,\"company\":{\"detail\":{\"name\":\"c\"}},\"position\":{\"title\":\"t\"},")
                .append("\"modification-timestamp\":\"").append(1781827200 + i).append("\"}");
        }
        server.expect(requestTo(Matchers.startsWith("https://oapi.test/job-search")))
                .andExpect(queryParam("sort", "ua"))
                .andRespond(withSuccess("{\"jobs\":{\"total\":\"500\",\"job\":[" + jobs + "]}}", MediaType.APPLICATION_JSON));

        JobSourceAdapter.FetchResult r = new SaraminJobAdapter(builder, "https://oapi.test", "k", "", 1, 0).fetch(null, 500);

        assertThat(r.jobs()).hasSize(110);
        assertThat(r.resumeFrom()).isEqualTo(java.time.Instant.ofEpochSecond(1781827200 + 109));
    }

    @Test
    void stopsAtCallBudget() {
        JobSourceAdapter.FetchResult r = adapter("k").fetch(null, 0);
        assertThat(r.apiCalls()).isZero();
        server.verify(); // no request made
    }
}
