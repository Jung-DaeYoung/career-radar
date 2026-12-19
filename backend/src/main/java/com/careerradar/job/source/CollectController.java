package com.careerradar.job.source;

import com.careerradar.common.ApiResponse;
import com.careerradar.job.JobSource;
import com.careerradar.job.JobSourceRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// ponytail: any logged-in user may collect (personal tool); restrict to ROLE_ADMIN before opening to others
@RestController
@RequestMapping("/api")
public class CollectController {

    private final CollectService collect;
    private final JobSourceRepository sources;
    private final CrawlRunRepository runs;

    CollectController(CollectService collect, JobSourceRepository sources, CrawlRunRepository runs) {
        this.collect = collect;
        this.sources = sources;
        this.runs = runs;
    }

    public record SourceView(String code, String name, String accessType, String status, Integer dailyCallLimit,
                             LocalDateTime lastSuccessAt, CrawlRun lastRun) {}

    public record CollectRequest(Set<String> sources) {}

    @GetMapping("/sources")
    ApiResponse<List<SourceView>> sources() {
        List<SourceView> out = new ArrayList<>();
        for (JobSourceAdapter a : collect.adapters()) {
            JobSource s = sources.findByCode(a.code()).orElse(null);
            CrawlRun last = s == null ? null : runs.findFirstBySourceOrderByStartedAtDesc(s).orElse(null);
            String status = !a.isConfigured() ? "NOT_CONFIGURED"
                    : last == null ? "NEVER_RUN"
                    : last.getResult() == CrawlRun.Result.SUCCESS ? "OK" : "ERROR";
            out.add(new SourceView(a.code(), a.displayName(), a.accessType(), status,
                    a.dailyCallLimit() > 0 ? a.dailyCallLimit() : null, s == null ? null : s.getLastSuccessAt(), last));
        }
        sources.findByCode(JobSource.LINK_ONLY).ifPresent(s ->
                out.add(new SourceView(s.getCode(), s.getName(), s.getAccessType(), "OK", null, null, null)));
        return ApiResponse.ok(out);
    }

    @PostMapping("/collect")
    ApiResponse<List<CrawlRun>> collect(@RequestBody(required = false) CollectRequest req) {
        return ApiResponse.ok(collect.collect(req == null ? null : req.sources(), "MANUAL"));
    }

    @GetMapping("/crawl-runs")
    ApiResponse<Map<String, Object>> crawlRuns(@RequestParam(required = false) String source,
                                               @RequestParam(defaultValue = "0") int page) {
        Page<CrawlRun> p = runs.search(source, PageRequest.of(Math.max(page, 0), 20));
        return ApiResponse.ok(Map.of("items", p.getContent(), "page", p.getNumber(), "size", p.getSize(), "total", p.getTotalElements()));
    }
}
