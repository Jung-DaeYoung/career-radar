package com.careerradar.job.source;

import com.careerradar.job.JobContent;
import java.time.Instant;
import java.util.List;

/** One external job source. Implementations never throw from {@link #fetch}: failures come back in the result. */
public interface JobSourceAdapter {

    String code();

    String displayName();

    /** "API" | "PUBLIC_DATA" | "MOCK" */
    String accessType();

    /** False when a required key is missing: the source is shown as NOT_CONFIGURED and never called. */
    boolean isConfigured();

    /** Max API calls per calendar day (0 = no limit). */
    int dailyCallLimit();

    /**
     * Fetch postings changed since {@code since} (null = first run), using at most {@code maxCalls} calls.
     */
    FetchResult fetch(Instant since, int maxCalls);

    /**
     * {@code resumeFrom}: set when the fetch stopped early (page/call budget) without an error; the next run starts there
     * instead of at this run's start time, so nothing past the cut is skipped.
     */
    record FetchResult(List<JobContent> jobs, int apiCalls, String error, boolean retryable, Instant resumeFrom) {

        public FetchResult(List<JobContent> jobs, int apiCalls, String error, boolean retryable) {
            this(jobs, apiCalls, error, retryable, null);
        }

        static FetchResult ok(List<JobContent> jobs, int apiCalls) {
            return new FetchResult(jobs, apiCalls, null, false, null);
        }

        static FetchResult truncated(List<JobContent> jobs, int apiCalls, Instant resumeFrom) {
            return new FetchResult(jobs, apiCalls, null, false, resumeFrom);
        }

        static FetchResult failed(List<JobContent> partial, int apiCalls, String error, boolean retryable) {
            return new FetchResult(partial, apiCalls, error, retryable, null);
        }
    }
}
