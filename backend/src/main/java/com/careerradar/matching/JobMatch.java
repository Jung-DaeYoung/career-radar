package com.careerradar.matching;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Cached LLM explanation for one user + posting; valid while input_hash matches the current prompt. */
@Entity
@Table(name = "job_matches")
public class JobMatch {

    public record ProjectReason(String project, String reason) {}
    public record Explanation(String summary, List<ProjectReason> matchedProjects, List<String> gaps,
                              List<String> toImprove, List<String> unknowns) {}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long jobPostId;
    @Column(columnDefinition = "char(40)")
    private String inputHash;
    @JdbcTypeCode(SqlTypes.JSON)
    private Explanation aiExplanation;
    private LocalDateTime createdAt;

    protected JobMatch() {}

    JobMatch(Long userId, Long jobPostId) {
        this.userId = userId;
        this.jobPostId = jobPostId;
    }

    void set(String inputHash, Explanation e) {
        this.inputHash = inputHash;
        this.aiExplanation = e;
        this.createdAt = LocalDateTime.now();
    }

    public String getInputHash() { return inputHash; }
    public Explanation getAiExplanation() { return aiExplanation; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
