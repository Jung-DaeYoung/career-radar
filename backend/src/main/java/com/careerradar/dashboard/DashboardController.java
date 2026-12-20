package com.careerradar.dashboard;

import com.careerradar.common.ApiResponse;
import com.careerradar.job.JobDtos.SearchParams;
import com.careerradar.job.JobDtos.Summary;
import com.careerradar.job.JobService;
import com.careerradar.matching.MatchService;
import com.careerradar.tracking.Application;
import com.careerradar.tracking.ApplicationRepository;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Limit;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Everything the dashboard shows, in one call, composed from the feature services. Profile completeness has its own endpoint. */
@RestController
public class DashboardController {

    public record Company(String name, long count) {}
    public record Dashboard(List<MatchService.Summary> topMatches, Integer avgScore, long matchCount, long newJobs,
                            List<Summary> closingSoon, Map<Application.Status, Long> applicationStats,
                            List<Company> interestCompanies) {}

    private final MatchService matches;
    private final JobService jobs;
    private final ApplicationRepository apps;

    DashboardController(MatchService matches, JobService jobs, ApplicationRepository apps) {
        this.matches = matches;
        this.jobs = jobs;
        this.apps = apps;
    }

    @GetMapping("/api/dashboard")
    @Transactional(readOnly = true)
    public ApiResponse<Dashboard> get(@AuthenticationPrincipal Jwt jwt) {
        Long uid = Long.valueOf(jwt.getSubject());
        LocalDate today = LocalDate.now();

        List<MatchService.Summary> scored = matches.list(uid, 0, 0, Integer.MAX_VALUE).items();
        Integer avg = scored.isEmpty() ? null
                : (int) Math.round(scored.stream().mapToInt(MatchService.Summary::score).average().orElse(0));

        List<Summary> closing = jobs.search(uid, new SearchParams(null, null, null, null, null,
                today.plusDays(7), null, "OPEN", "deadline", today), 0, 10).items(); // OPEN can lag past the deadline until the next collection

        Map<Application.Status, Long> stats = new LinkedHashMap<>();
        for (Application.Status s : Application.Status.values()) stats.put(s, 0L);
        apps.countByStatus(uid).forEach(r -> stats.put((Application.Status) r[0], (Long) r[1]));

        List<Company> companies = apps.companies(uid, Limit.of(5)).stream()
                .map(r -> new Company((String) r[0], (Long) r[1])).toList();

        return ApiResponse.ok(new Dashboard(scored.subList(0, Math.min(10, scored.size())), avg, scored.size(),
                jobs.countCollectedSince(today.minusDays(6).atStartOfDay()), closing, stats, companies));
    }
}
