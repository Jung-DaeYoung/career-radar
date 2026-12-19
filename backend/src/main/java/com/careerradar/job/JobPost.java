package com.careerradar.job;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "job_posts")
public class JobPost {

    public enum Status { OPEN, CLOSED }

    @Embeddable
    public record Skill(@Column(name = "name_normalized") String name, String kind) {}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id")
    private JobSource source;

    private String externalId;
    private Long ownerUserId;
    private String url;
    private String companyName;
    private String title;
    private String jobCategory;
    private String employmentType;
    private String careerRequirement;
    private Integer careerMinYears;
    private String educationRequirement;
    private String region;
    private String salaryText;
    private String body;
    private LocalDate postedAt;
    private LocalDate deadlineAt;
    private LocalDateTime collectedAt;
    private LocalDateTime lastCheckedAt;
    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    private Status status;
    private String contentHash;
    private String dedupKey;
    private Long duplicateOfId;

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    private AiRequirements aiRequirements;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "job_post_skills", joinColumns = @JoinColumn(name = "job_post_id"))
    private Set<Skill> skills = new HashSet<>();

    protected JobPost() {}

    public JobPost(JobSource source, String externalId, Long ownerUserId) {
        this.source = source;
        this.externalId = externalId;
        this.ownerUserId = ownerUserId;
        this.collectedAt = LocalDateTime.now();
    }

    /** Overwrites all content fields. Returns true when the content changed. */
    public boolean apply(JobContent c, LocalDateTime now) {
        String hash = JobKeys.contentHash(c);
        boolean changed = !hash.equals(contentHash);
        // sources send comma-joined lists of any length: cut to the column sizes (V3) instead of failing the insert
        url = cut(c.url(), 1000);
        companyName = cut(c.companyName(), 200);
        title = cut(c.title(), 300);
        jobCategory = cut(c.jobCategory(), 300);
        employmentType = cut(c.employmentType(), 100);
        careerRequirement = cut(c.careerRequirement(), 100);
        careerMinYears = c.careerMinYears();
        educationRequirement = cut(c.educationRequirement(), 100);
        region = cut(c.region(), 300);
        salaryText = cut(c.salaryText(), 200);
        body = c.body();
        postedAt = c.postedAt();
        deadlineAt = c.deadlineAt();
        status = c.open() && (deadlineAt == null || !deadlineAt.isBefore(now.toLocalDate())) ? Status.OPEN : Status.CLOSED;
        contentHash = hash;
        dedupKey = JobKeys.dedupKey(companyName, title);
        lastCheckedAt = now;
        if (changed) {
            aiRequirements = null; // made from the old body
            skills.clear();
            c.keywords().forEach(k -> skills.add(new Skill(k, "KEYWORD")));
        }
        return changed;
    }

    public void markDuplicateOf(Long id) { this.duplicateOfId = id; }

    /** Stores verified LLM requirements and exposes their skills as REQUIRED / PREFERRED next to the source keywords. */
    public void setAiRequirements(AiRequirements r) {
        aiRequirements = r;
        skills.removeIf(s -> !"KEYWORD".equals(s.kind()));
        r.requiredSkills().forEach(i -> skills.add(new Skill(i.text(), "REQUIRED")));
        r.preferredSkills().forEach(i -> skills.add(new Skill(i.text(), "PREFERRED")));
    }

    public AiRequirements getAiRequirements() { return aiRequirements; }
    public String getContentHash() { return contentHash; }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    public Long getId() { return id; }
    public JobSource getSource() { return source; }
    public String getExternalId() { return externalId; }
    public Long getOwnerUserId() { return ownerUserId; }
    public String getUrl() { return url; }
    public String getCompanyName() { return companyName; }
    public String getTitle() { return title; }
    public String getJobCategory() { return jobCategory; }
    public String getEmploymentType() { return employmentType; }
    public String getCareerRequirement() { return careerRequirement; }
    public Integer getCareerMinYears() { return careerMinYears; }
    public String getEducationRequirement() { return educationRequirement; }
    public String getRegion() { return region; }
    public String getSalaryText() { return salaryText; }
    public String getBody() { return body; }
    public LocalDate getPostedAt() { return postedAt; }
    public LocalDate getDeadlineAt() { return deadlineAt; }
    public LocalDateTime getCollectedAt() { return collectedAt; }
    public LocalDateTime getLastCheckedAt() { return lastCheckedAt; }
    public Status getStatus() { return status; }
    public String getDedupKey() { return dedupKey; }
    public Long getDuplicateOfId() { return duplicateOfId; }
    public Set<Skill> getSkills() { return skills; }
}
