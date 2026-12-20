package com.careerradar.job.source;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.careerradar.job.JobContent;
import java.time.LocalDate;
import java.util.Set;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Responses shaped like the documented OpenAPI schemas (JobSummaryResponse / JobDetailResponse); no real API call. */
class RocketpunchJobAdapterTest {

    static final String LIST = """
            {"totalItems":2,"totalPages":1,"page":1,"pageSize":10,"items":[
              {"jobId":101,"title":"백엔드 개발자","company":{"name":"레이더랩"},"seniorities":["BEGINNER"],
               "employmentTypes":["FULL_TIME"],"webUrl":"https://www.rocketpunch.com/jobs/101","endAt":"2026-12-31T23:59:59"},
              {"jobId":102,"title":"이미 저장된 공고","company":{"name":"기존"},"seniorities":["JUNIOR"],
               "employmentTypes":[],"webUrl":"https://www.rocketpunch.com/jobs/102","endAt":null}]}""";

    static final String DETAIL = """
            {"jobId":101,"title":"백엔드 개발자","subtitle":"Java/Spring","company":{"name":"레이더랩"},
             "jobCategory":"개발","seniorities":["BEGINNER"],"employmentTypes":["FULL_TIME"],"workType":"REMOTE",
             "description":"결제 플랫폼을 만듭니다.","duty":"Spring Boot API 개발","minimumQualification":"Java 개발 경험",
             "preferredQualification":null,"jobImages":[],"allowRemote":true,"applyMethod":{"type":"PLATFORM","url":null},
             "createdAt":"2026-12-10T01:00:00Z","endAt":"2026-12-31T15:30:00Z","status":"published","hiring":true,
             "webUrl":"https://www.rocketpunch.com/jobs/101"}""";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private RocketpunchJobAdapter adapter(String key) {
        return new RocketpunchJobAdapter(builder, "https://rp.test", key, "백엔드", "BEGINNER,JUNIOR", 0, Set.of("102")::contains);
    }

    @Test
    void notConfiguredWithoutKey() {
        assertThat(adapter(" ").isConfigured()).isFalse();
        assertThat(adapter("rp_app_x").isConfigured()).isTrue();
    }

    @Test
    void readsNewestPageAndFetchesDetailOnlyForNewPostings() {
        server.expect(requestTo(Matchers.startsWith("https://rp.test/v1/jobs?")))
                .andExpect(header("X-RP-API-Key", "rp_app_x"))
                .andExpect(queryParam("sort", "DATE_DESC"))
                .andExpect(queryParam("pageSize", "10"))
                .andExpect(queryParam("seniorities", "BEGINNER", "JUNIOR"))
                .andRespond(withSuccess(LIST, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://rp.test/v1/jobs/101")).andRespond(withSuccess(DETAIL, MediaType.APPLICATION_JSON));
        // no request for 102: already stored

        JobSourceAdapter.FetchResult r = adapter("rp_app_x").fetch(null, 100);

        server.verify();
        assertThat(r.error()).isNull();
        assertThat(r.apiCalls()).as("quota units: 2 postings listed + 1 detail").isEqualTo(3);
        assertThat(r.jobs()).hasSize(1);
        JobContent j = r.jobs().get(0);
        assertThat(j.externalId()).isEqualTo("101");
        assertThat(j.title()).isEqualTo("백엔드 개발자 — Java/Spring");
        assertThat(j.companyName()).isEqualTo("레이더랩");
        assertThat(j.careerRequirement()).isEqualTo("신입");
        assertThat(j.careerMinYears()).isZero();
        assertThat(j.region()).isEqualTo("원격 근무");
        assertThat(j.deadlineAt()).as("15:30 UTC = next day in KST").isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(j.postedAt()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(j.open()).isTrue();
        assertThat(j.body()).contains("[주요업무]\nSpring Boot API 개발").contains("[자격요건]\nJava 개발 경험").doesNotContain("우대사항");
        assertThat(j.url()).isEqualTo("https://www.rocketpunch.com/jobs/101");
    }

    @Test
    void notApprovedIsReportedAndNotRetried() {
        server.expect(requestTo(Matchers.startsWith("https://rp.test/v1/jobs?")))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"A0003\",\"message\":\"forbidden\",\"timestamp\":\"2026-12-20T00:00:00Z\",\"details\":null}"));

        JobSourceAdapter.FetchResult r = adapter("rp_app_x").fetch(null, 100);

        assertThat(r.error()).contains("403").contains("A0003").contains("승인");
        assertThat(r.retryable()).isFalse();
    }

    @Test
    void quotaHitDuringDetailsKeepsWhatWasFetched() {
        String twoNew = LIST.replace("\"jobId\":102", "\"jobId\":103");
        server.expect(requestTo(Matchers.startsWith("https://rp.test/v1/jobs?"))).andRespond(withSuccess(twoNew, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://rp.test/v1/jobs/101")).andRespond(withSuccess(DETAIL, MediaType.APPLICATION_JSON));
        HttpHeaders h = new HttpHeaders();
        h.add("Retry-After", "1800");
        server.expect(requestTo("https://rp.test/v1/jobs/103"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(h).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"C0010\",\"message\":\"rate limited\"}"));

        JobSourceAdapter.FetchResult r = adapter("rp_app_x").fetch(null, 100);

        assertThat(r.jobs()).hasSize(1);
        assertThat(r.error()).contains("429").contains("1800초");
        assertThat(r.apiCalls()).isEqualTo(3);
    }

    @Test
    void lessThanAPageOfQuotaLeftMakesNoCall() {
        JobSourceAdapter.FetchResult r = adapter("rp_app_x").fetch(null, 9);
        server.verify(); // no request expected
        assertThat(r.apiCalls()).isZero();
        assertThat(r.error()).as("not a fake success").contains("남은 한도");
        assertThat(r.retryable()).isFalse();
    }
}
