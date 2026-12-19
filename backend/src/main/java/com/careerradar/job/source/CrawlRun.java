package com.careerradar.job.source;

import com.careerradar.job.JobSource;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "crawl_runs")
public class CrawlRun {

    public enum Result { SUCCESS, PARTIAL, FAILED, SKIPPED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id")
    private JobSource source;

    private String triggerType;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    private Result result;
    private int fetchedCount;
    private int createdCount;
    private int updatedCount;
    private int apiCalls;
    private int attempts;
    private String errorMessage;

    protected CrawlRun() {}

    CrawlRun(JobSource source, String triggerType) {
        this.source = source;
        this.triggerType = triggerType;
        this.startedAt = LocalDateTime.now();
        this.result = Result.FAILED;
    }

    void finish(Result result, int fetched, int created, int updated, int apiCalls, int attempts, String error) {
        this.result = result;
        this.fetchedCount = fetched;
        this.createdCount = created;
        this.updatedCount = updated;
        this.apiCalls = apiCalls;
        this.attempts = attempts;
        this.errorMessage = error == null ? null : error.substring(0, Math.min(error.length(), 1000));
        this.finishedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getSourceCode() { return source.getCode(); }
    public String getTriggerType() { return triggerType; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public Result getResult() { return result; }
    public int getFetchedCount() { return fetchedCount; }
    public int getCreatedCount() { return createdCount; }
    public int getUpdatedCount() { return updatedCount; }
    public int getApiCalls() { return apiCalls; }
    public int getAttempts() { return attempts; }
    public String getErrorMessage() { return errorMessage; }
}
