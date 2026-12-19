package com.careerradar.job.source;

import com.careerradar.job.JobContent;
import com.careerradar.job.JobPost;
import com.careerradar.job.JobPostRepository;
import com.careerradar.job.JobSource;
import com.careerradar.job.JobSourceRepository;
import com.careerradar.job.source.JobSourceAdapter.FetchResult;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs adapters one by one. Each adapter is isolated: its failure is recorded in crawl_runs and the next one still runs.
 */
@Service
public class CollectService {

    private static final Logger log = LoggerFactory.getLogger(CollectService.class);
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    static final int MAX_ATTEMPTS = 3;

    private final List<JobSourceAdapter> adapters;
    private final JobSourceRepository sources;
    private final JobPostRepository posts;
    private final CrawlRunRepository runs;
    private final TransactionTemplate tx;
    private final long retryBaseDelayMs;

    CollectService(List<JobSourceAdapter> adapters, JobSourceRepository sources, JobPostRepository posts,
                   CrawlRunRepository runs, TransactionTemplate tx,
                   @Value("${collect.retry-base-delay-ms:1000}") long retryBaseDelayMs) {
        this.adapters = adapters;
        this.sources = sources;
        this.posts = posts;
        this.runs = runs;
        this.tx = tx;
        this.retryBaseDelayMs = retryBaseDelayMs;
    }

    public List<JobSourceAdapter> adapters() {
        return adapters;
    }

    // ponytail: one global lock, a single-instance app collects one source at a time; per-source locks if that ever matters
    public synchronized List<CrawlRun> collect(Set<String> codes, String trigger) {
        List<CrawlRun> result = new ArrayList<>();
        for (JobSourceAdapter adapter : adapters) {
            if (codes != null && !codes.isEmpty() && !codes.contains(adapter.code())) continue;
            if (!adapter.isConfigured()) continue; // shown as NOT_CONFIGURED on /api/sources; never recorded as a run
            result.add(runIsolated(adapter, trigger));
        }
        tx.executeWithoutResult(s -> posts.closeExpired(LocalDate.now()));
        return result;
    }

    /** A bug or DB error in one source must not stop the others, and must still leave a FAILED run row. */
    private CrawlRun runIsolated(JobSourceAdapter adapter, String trigger) {
        JobSource source = sourceFor(adapter);
        CrawlRun run = new CrawlRun(source, trigger);
        int[] callsMade = {0};
        try {
            return runOne(adapter, source, run, callsMade);
        } catch (RuntimeException e) {
            log.error("Collect {} crashed: {}", adapter.code(), e.toString());
            run.finish(CrawlRun.Result.FAILED, 0, 0, 0, callsMade[0], 1, "수집 중 오류: " + e.getClass().getSimpleName());
            return runs.save(run);
        }
    }

    private CrawlRun runOne(JobSourceAdapter adapter, JobSource source, CrawlRun run, int[] callsMade) {
        int remaining = Integer.MAX_VALUE;
        if (adapter.dailyCallLimit() > 0) {
            remaining = adapter.dailyCallLimit() - runs.sumApiCallsSince(source, LocalDate.now().atStartOfDay());
            if (remaining <= 0) {
                run.finish(CrawlRun.Result.SKIPPED, 0, 0, 0, 0, 0, "오늘 호출 한도(" + adapter.dailyCallLimit() + "회)를 모두 사용했습니다.");
                return runs.save(run);
            }
        }

        LocalDateTime since = source.getLastSuccessAt();
        FetchResult fetched = null;
        int attempts = 0;
        int calls = 0;
        while (attempts < MAX_ATTEMPTS) {
            attempts++;
            fetched = adapter.fetch(since == null ? null : since.atZone(KST).toInstant(), remaining - calls);
            calls += fetched.apiCalls();
            callsMade[0] = calls;
            boolean retry = fetched.error() != null && fetched.retryable() && fetched.jobs().isEmpty()
                    && attempts < MAX_ATTEMPTS && calls < remaining;
            if (!retry) break;
            sleep(retryBaseDelayMs << (attempts - 1)); // 1s, 2s
        }

        FetchResult f = fetched;
        LocalDateTime startedAt = run.getStartedAt();
        int[] counts = tx.execute(s -> store(source, f.jobs()));
        CrawlRun.Result outcome = f.error() == null ? CrawlRun.Result.SUCCESS
                : f.jobs().isEmpty() ? CrawlRun.Result.FAILED : CrawlRun.Result.PARTIAL;
        run.finish(outcome, f.jobs().size(), counts[0], counts[1], calls, attempts, f.error());
        if (outcome == CrawlRun.Result.SUCCESS) {
            // next incremental fetch starts from when this one started (nothing changed mid-run is missed),
            // or from where the adapter stopped when it hit its page/call budget
            source.markSuccess(f.resumeFrom() != null ? LocalDateTime.ofInstant(f.resumeFrom(), KST) : startedAt);
            sources.save(source);
        } else {
            log.warn("Collect {} {}: {}", adapter.code(), outcome, f.error());
        }
        return runs.save(run);
    }

    /** Upserts by (source, external_id), then links cross-source duplicates. Returns {created, updated}. */
    private int[] store(JobSource source, List<JobContent> jobs) {
        int created = 0, updated = 0;
        LocalDateTime now = LocalDateTime.now();
        for (JobContent c : jobs) {
            if (c.externalId() == null || c.url() == null || c.companyName() == null || c.title() == null) continue;
            JobPost post = posts.findBySourceAndExternalId(source, c.externalId()).orElse(null);
            if (post == null) {
                post = new JobPost(source, c.externalId(), null);
                post.apply(c, now);
                if (post.getDeadlineAt() != null) {
                    JobPost p = post;
                    posts.findDuplicateCandidates(p.getDedupKey(), source, p.getDeadlineAt()).stream()
                            .findFirst().ifPresent(d -> p.markDuplicateOf(d.getId()));
                }
                posts.save(post);
                created++;
            } else if (post.apply(c, now)) {
                updated++;
            }
        }
        return new int[] {created, updated};
    }

    private JobSource sourceFor(JobSourceAdapter adapter) {
        return sources.findByCode(adapter.code())
                .orElseGet(() -> sources.save(new JobSource(adapter.code(), adapter.displayName(), adapter.accessType())));
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
