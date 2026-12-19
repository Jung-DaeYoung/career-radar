package com.careerradar.job.source;

import com.careerradar.job.JobContent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/**
 * Saramin Open API job-search (https://oapi.saramin.co.kr/guide/job-search).
 * 500 calls/day, up to 110 postings per call. No posting body is provided: the detail is the original url.
 */
@Component
public class SaraminJobAdapter implements JobSourceAdapter {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");
    /** close-type 1 = 접수마감일; 2 채용시 / 3 상시 / 4 수시 have no real deadline. */
    private static final String CLOSE_TYPE_DEADLINE = "1";
    private static final int PAGE_SIZE = 110;

    private final RestClient http;
    private final String accessKey;
    private final String keywords;
    private final int maxPages;
    private final long pageDelayMs;

    @Autowired
    SaraminJobAdapter(@Value("${collect.saramin.base-url:https://oapi.saramin.co.kr}") String baseUrl,
                      @Value("${collect.saramin.access-key:}") String accessKey,
                      @Value("${collect.saramin.keywords:}") String keywords,
                      @Value("${collect.saramin.max-pages:5}") int maxPages,
                      @Value("${collect.saramin.page-delay-ms:500}") long pageDelayMs) {
        this(RestClient.builder(), baseUrl, accessKey, keywords, maxPages, pageDelayMs);
    }

    SaraminJobAdapter(RestClient.Builder builder, String baseUrl,
                      String accessKey, String keywords, int maxPages, long pageDelayMs) {
        this.http = builder.baseUrl(baseUrl).build();
        this.accessKey = accessKey.strip();
        this.keywords = keywords.strip();
        this.maxPages = maxPages;
        this.pageDelayMs = pageDelayMs;
    }

    @Override public String code() { return "SARAMIN"; }
    @Override public String displayName() { return "사람인"; }
    @Override public String accessType() { return "API"; }
    @Override public boolean isConfigured() { return !accessKey.isEmpty(); }
    @Override public int dailyCallLimit() { return 500; }

    @Override
    public FetchResult fetch(Instant since, int maxCalls) {
        List<JobContent> jobs = new ArrayList<>();
        int calls = 0;
        long lastModified = 0;
        boolean more = true;
        // first run: last 3 days only, to stay well inside the daily quota
        long updatedMin = (since != null ? since : Instant.now().minusSeconds(3 * 86400)).getEpochSecond();
        for (int page = 0; page < maxPages && calls < maxCalls && more; page++) {
            if (page > 0) sleep(pageDelayMs);
            JsonNode root;
            try {
                calls++;
                int start = page;
                root = http.get()
                        .uri(u -> {
                            u.path("/job-search")
                                    .queryParam("access-key", accessKey)
                                    .queryParam("updated_min", updatedMin)
                                    .queryParam("sort", "ua") // oldest change first: a cut-off run can resume
                                    .queryParam("count", PAGE_SIZE)
                                    .queryParam("start", start)
                                    .queryParam("fields", "posting-date,expiration-date");
                            if (!keywords.isEmpty()) u.queryParam("keywords", keywords);
                            return u.build();
                        })
                        .header("Accept", "application/json")
                        .retrieve()
                        .body(JsonNode.class);
            } catch (RestClientResponseException e) {
                return apiError(jobs, calls, errorBody(e), e.getStatusCode().is5xxServerError());
            } catch (RestClientException e) {
                // never include the URL: it carries the access key
                return FetchResult.failed(jobs, calls, "사람인 API 연결 실패: " + e.getClass().getSimpleName(), true);
            }
            if (root == null) return FetchResult.failed(jobs, calls, "사람인 API 빈 응답", true);
            if (root.has("code")) return apiError(jobs, calls, root, false);

            JsonNode list = root.path("jobs").path("job");
            for (JsonNode j : list) {
                jobs.add(toContent(j));
                String m = text(j.path("modification-timestamp"));
                if (m != null && m.matches("\\d+")) lastModified = Math.max(lastModified, Long.parseLong(m));
            }
            int total = root.path("jobs").path("total").asInt(0);
            more = list.size() == PAGE_SIZE && (page + 1) * PAGE_SIZE < total;
        }
        if (more && lastModified > 0) {
            // stopped by max-pages / call budget: resume from the last change we saw (re-fetching it is harmless)
            return FetchResult.truncated(jobs, calls, Instant.ofEpochSecond(lastModified));
        }
        return FetchResult.ok(jobs, calls);
    }

    static JobContent toContent(JsonNode j) {
        JsonNode p = j.path("position");
        JsonNode exp = p.path("experience-level");
        boolean hasDeadline = CLOSE_TYPE_DEADLINE.equals(text(j.path("close-type").path("code")));
        return new JobContent(
                text(j.path("id")),
                text(j.path("url")),
                unescape(text(j.path("company").path("detail").path("name"))),
                unescape(text(p.path("title"))),
                unescape(text(p.path("job-code").path("name"))),
                unescape(text(p.path("job-type").path("name"))),
                unescape(text(exp.path("name"))),
                exp.path("min").isMissingNode() || exp.path("min").isNull() ? null : exp.path("min").asInt(),
                unescape(text(p.path("required-education-level").path("name"))),
                unescape(text(p.path("location").path("name"))),
                unescape(text(j.path("salary").path("name"))),
                null,
                epochDate(j.path("posting-timestamp")),
                hasDeadline ? epochDate(j.path("expiration-timestamp")) : null,
                j.path("active").asInt(1) == 1,
                keywords(text(j.path("keyword"))));
    }

    private static List<String> keywords(String csv) {
        if (csv == null) return List.of();
        return Arrays.stream(unescape(csv).split(","))
                .map(s -> s.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " "))
                .filter(s -> !s.isEmpty() && s.length() <= 100)
                .distinct()
                .toList();
    }

    private static LocalDate epochDate(JsonNode n) {
        String s = text(n);
        if (s == null || !s.matches("\\d+")) return null;
        return Instant.ofEpochSecond(Long.parseLong(s)).atZone(KST).toLocalDate();
    }

    /** Values are documented as strings but some samples are numbers: accept both. */
    private static String text(JsonNode n) {
        if (n == null || n.isMissingNode() || n.isNull()) return null;
        String s = n.asString().strip();
        return s.isEmpty() ? null : s;
    }

    private static String unescape(String s) {
        return s == null ? null : s.replace("&gt;", ">").replace("&lt;", "<").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&amp;", "&");
    }

    private FetchResult apiError(List<JobContent> partial, int calls, JsonNode err, boolean httpRetryable) {
        String code = err == null ? null : text(err.path("code"));
        String message = err == null ? null : text(err.path("message"));
        // 1/2: key missing/invalid, 3: bad param, 4: daily limit -> retrying won't help. 99: server error.
        boolean retryable = httpRetryable || "99".equals(code);
        return FetchResult.failed(partial, calls, "사람인 API 오류 " + (code == null ? "" : code + ": ") + (message == null ? "" : message), retryable);
    }

    private static JsonNode errorBody(RestClientResponseException e) {
        try {
            return e.getResponseBodyAs(JsonNode.class);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
