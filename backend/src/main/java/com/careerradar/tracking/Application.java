package com.careerradar.tracking;

import com.careerradar.job.JobPost;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A posting the user tracks: INTERESTED doubles as the bookmark, later statuses follow the application. */
@Entity
@Table(name = "applications")
public class Application {

    public enum Status { INTERESTED, PREPARING, APPLIED, DOCUMENT_PASSED, INTERVIEWING, ACCEPTED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_post_id")
    private JobPost job;
    @Enumerated(EnumType.STRING)
    private Status status;
    private LocalDate appliedAt;
    private LocalDateTime interviewAt;
    private String memo;
    private String nextAction;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected Application() {}

    Application(Long userId, JobPost job) {
        this.userId = userId;
        this.job = job;
        this.createdAt = LocalDateTime.now();
    }

    void apply(Status status, LocalDate appliedAt, LocalDateTime interviewAt, String memo, String nextAction) {
        this.status = status;
        this.appliedAt = appliedAt;
        this.interviewAt = interviewAt;
        this.memo = memo;
        this.nextAction = nextAction;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public JobPost getJob() { return job; }
    public Status getStatus() { return status; }
    public LocalDate getAppliedAt() { return appliedAt; }
    public LocalDateTime getInterviewAt() { return interviewAt; }
    public String getMemo() { return memo; }
    public String getNextAction() { return nextAction; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
