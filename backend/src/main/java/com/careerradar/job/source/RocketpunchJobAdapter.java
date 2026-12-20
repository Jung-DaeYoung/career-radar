package com.careerradar.job.source;

import com.careerradar.job.JobContent;
import com.careerradar.job.JobPostRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/**
 * Rocketpunch Open API (https://docs.rocketpunch.com/openapi), beta. Needs admin approval for job read (403 A0003 until then).
 * Quota counts postings returned, not calls: 10/min, 30/hour, 100/day by default; a list page of 10 costs 10, a detail 1.
 * No incremental parameter exists, so each run reads the newest list page and fetches the detail (body, deadline, status)
 * only for postings not stored yet: at most 10 + 10 = 20 units a run, 3 scheduled runs = 60 a day.
 * apiCalls in the result are therefore quota units (postings), which is what the daily limit is checked against.
 * ponytail: known postings are not re-read, so an early close shows only once endAt passes (상시 postings stay OPEN);
 * re-check open ones with spare quota if that matters.
 */
@Component
public class RocketpunchJobAdapter implements JobSourceAdapter {

    static final String CODE = "ROCKETPUNCH";
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int PAGE_SIZE = 10; // the jobs endpoint rejects more
    private static final Map<String, String> SENIORITY = Map.of("BEGINNER", "신입", "JUNIOR", "주니어",
            "MIDLEVEL", "미들", "SENIOR", "시니어", "EXECUTIVE", "임원");

    private final RestClient http;
    private final String apiKey;
    private final String keyword;
    private final List<String> seniorities;
    private final long minuteWaitMs;
    private final Predicate<String> known;

    @Autowired
    RocketpunchJobAdapter(@Value("${collect.rocketpunch.base-url:https://openapi.rocketpunch.com}") String baseUrl,
                          @Value("${collect.rocketpunch.api-key:}") String apiKey,
                          @Value("${collect.rocketpunch.keyword:}") String keyword,
                          @Value("${collect.rocketpunch.seniorities:BEGINNER}") String seniorities,
                          @Value("${collect.rocketpunch.minute-wait-ms:61000}") long minuteWaitMs,
                          JobPostRepository posts) {
        this(RestClient.builder(), baseUrl, apiKey, keyword, seniorities, minuteWaitMs,
                id -> posts.existsBySource_CodeAndExternalId(CODE, id));
    }

    RocketpunchJobAdapter(RestClient.Builder builder, String baseUrl, String apiKey, String keyword, String seniorities,
                          long minuteWaitMs, Predicate<String> known) {
        this.http = builder.baseUrl(baseUrl).build();
        this.apiKey = apiKey.strip();
        this.keyword = keyword.strip();
        this.seniorities = Arrays.stream(seniorities.split("[,\\s]+")).map(String::strip).filter(s -> !s.isEmpty()).toList();
        this.minuteWaitMs = minuteWaitMs;
        this.known = known;
    }

    @Override public String code() { return CODE; }
    @Override public String displayName() { return "로켓펀치"; }
    @Override public String accessType() { return "API"; }
    @Override public boolean isConfigured() { return !apiKey.isEmpty(); }
    @Override public int dailyCallLimit() { return 100; }

    /** {@code since} is unused: the API has no updated-since filter. {@code maxCalls} = postings left in today's quota. */
    @Override
    public FetchResult fetch(Instant since, int maxCalls) {
        List<JobContent> jobs = new ArrayList<>();
        if (maxCalls < PAGE_SIZE) { // a list call returning more than what is left is rejected whole: don't spend a request
            return FetchResult.failed(jobs, 0, "오늘 남은 한도(" + maxCalls + "건)가 한 페이지(10건)보다 적어 건너뛰었습니다.", false);
        }
        JsonNode list;
        try {
            list = http.get().uri(u -> {
                        u.path("/v1/jobs").queryParam("sort", "DATE_DESC").queryParam("page", 1).queryParam("pageSize", PAGE_SIZE);
                        if (!keyword.isEmpty()) u.queryParam("keyword", keyword);
                        seniorities.forEach(s -> u.queryParam("seniorities", s));
                        return u.build();
                    })
                    .header("X-RP-API-Key", apiKey).header("Accept", "application/json")
                    .retrieve().body(JsonNode.class);
        } catch (RestClientResponseException e) {
            return apiError(jobs, 0, e);
        } catch (RestClientException e) {
            return FetchResult.failed(jobs, 0, "로켓펀치 API 연결 실패: " + e.getClass().getSimpleName(), true);
        }
        if (list == null) return FetchResult.failed(jobs, 0, "로켓펀치 API 빈 응답", true);
        int used = list.path("items").size();

        List<String> fresh = new ArrayList<>();
        for (JsonNode item : list.path("items")) {
            String id = text(item.path("jobId"));
            if (id != null && !known.test(id)) fresh.add(id);
        }
        if (!fresh.isEmpty()) sleep(minuteWaitMs); // the list used this minute's 10; details go in the next one
        for (String id : fresh) {
            if (used >= maxCalls) break;
            JsonNode d;
            try {
                d = http.get().uri("/v1/jobs/{id}", id)
                        .header("X-RP-API-Key", apiKey).header("Accept", "application/json")
                        .retrieve().body(JsonNode.class);
            } catch (RestClientResponseException e) {
                if (e.getStatusCode().value() == 404) continue; // turned into a draft or deleted meanwhile: costs nothing
                return apiError(jobs, used, e);
            } catch (RestClientException e) {
                return FetchResult.failed(jobs, used, "로켓펀치 API 연결 실패: " + e.getClass().getSimpleName(), true);
            }
            used++;
            if (d != null) jobs.add(toContent(d));
        }
        return FetchResult.ok(jobs, used);
    }

    static JobContent toContent(JsonNode d) {
        List<String> levels = strings(d.path("seniorities"));
        String career = String.join(", ", levels.stream().map(s -> SENIORITY.getOrDefault(s, s)).toList());
        String title = text(d.path("title"));
        String subtitle = text(d.path("subtitle"));
        return new JobContent(
                text(d.path("jobId")),
                text(d.path("webUrl")),
                text(d.path("company").path("name")),
                subtitle == null ? title : title + " — " + subtitle,
                text(d.path("jobCategory")),
                // ponytail: raw codes (no Korean names in the docs); look them up via /v1/codes/employment-types if shown often
                emptyToNull(String.join(", ", strings(d.path("employmentTypes")))),
                emptyToNull(career),
                levels.equals(List.of("BEGINNER")) ? Integer.valueOf(0) : null,
                null,
                "REMOTE".equals(text(d.path("workType"))) ? "원격 근무" : null, // the API gives no location
                null,
                body(d),
                kstDate(d.path("createdAt")),
                kstDate(d.path("endAt")), // null = 상시채용
                "published".equals(text(d.path("status"))) && d.path("hiring").asBoolean(false),
                List.of());
    }

    /** The posting's own sections, labelled like a Korean posting, so requirement extraction can quote from them. */
    private static String body(JsonNode d) {
        StringBuilder b = new StringBuilder();
        for (String[] s : new String[][] {{"description", "소개"}, {"duty", "주요업무"}, {"minimumQualification", "자격요건"},
                {"preferredQualification", "우대사항"}, {"benefit", "복지"}, {"hireProcess", "채용절차"}}) {
            String v = text(d.path(s[0]));
            if (v != null) b.append(b.isEmpty() ? "" : "\n\n").append('[').append(s[1]).append("]\n").append(v);
        }
        return b.isEmpty() ? null : b.toString();
    }

    private static LocalDate kstDate(JsonNode n) {
        String s = text(n);
        if (s == null) return null;
        try {
            return OffsetDateTime.parse(s).atZoneSameInstant(KST).toLocalDate();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static List<String> strings(JsonNode arr) {
        List<String> out = new ArrayList<>();
        arr.forEach(n -> { String s = text(n); if (s != null) out.add(s); });
        return out;
    }

    private static String text(JsonNode n) {
        if (n == null || n.isMissingNode() || n.isNull()) return null;
        String s = n.asString().strip();
        return s.isEmpty() ? null : s;
    }

    private static String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    /** 401 C0001 bad key, 403 A0003 job read not approved, 429 C0010 quota: none of these improve on an immediate retry. */
    private static FetchResult apiError(List<JobContent> partial, int used, RestClientResponseException e) {
        String code = null, message = null;
        try {
            JsonNode err = e.getResponseBodyAs(JsonNode.class);
            if (err != null) { code = text(err.path("code")); message = text(err.path("message")); }
        } catch (RuntimeException ignored) {
            // not JSON
        }
        int status = e.getStatusCode().value();
        String hint = "A0003".equals(code) ? " (채용공고 조회 승인 대기 중)" : status == 429 ? " (호출 한도 초과"
                + (e.getResponseHeaders() != null && e.getResponseHeaders().getFirst("Retry-After") != null
                    ? ", " + e.getResponseHeaders().getFirst("Retry-After") + "초 후 가능" : "") + ")" : "";
        return FetchResult.failed(partial, used, "로켓펀치 API 오류 " + status + (code == null ? "" : " " + code)
                + (message == null ? "" : ": " + message) + hint, e.getStatusCode().is5xxServerError());
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
