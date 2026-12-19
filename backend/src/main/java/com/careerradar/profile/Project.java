package com.careerradar.profile;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "projects")
public class Project extends OwnedItem<Project.Request> {

    /** Only http(s) links: these are rendered as hrefs. */
    static final String URL = "^https?://\\S+$";

    public record Request(
            @NotBlank(message = "프로젝트명을 입력해 주세요.") @Size(max = 100) String name,
            @Size(max = 5000) String description,
            LocalDate startDate,
            LocalDate endDate,
            @Size(max = 30) List<@NotBlank @Size(max = 50) String> techStack,
            @Size(max = 100) String role,
            @Size(max = 5000) String features,
            @Size(max = 5000) String problemSolving,
            @Size(max = 5000) String achievements,
            @Size(max = 500) @Pattern(regexp = URL, message = "http:// 또는 https:// 로 시작하는 주소를 입력해 주세요.") String githubUrl,
            @Size(max = 500) @Pattern(regexp = URL, message = "http:// 또는 https:// 로 시작하는 주소를 입력해 주세요.") String deployUrl) {

        @AssertTrue(message = "종료일은 시작일보다 빠를 수 없습니다.")
        public boolean isPeriodValid() {
            return startDate == null || endDate == null || !endDate.isBefore(startDate);
        }
    }

    private String name;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> techStack = new ArrayList<>();
    private String role;
    private String features;
    private String problemSolving;
    private String achievements;
    private String githubUrl;
    private String deployUrl;

    @Override
    void apply(Request r) {
        name = r.name().strip();
        description = r.description();
        startDate = r.startDate();
        endDate = r.endDate();
        techStack = r.techStack() == null ? new ArrayList<>() : r.techStack().stream().map(String::strip).distinct().toList();
        role = r.role();
        features = r.features();
        problemSolving = r.problemSolving();
        achievements = r.achievements();
        githubUrl = blankToNull(r.githubUrl());
        deployUrl = blankToNull(r.deployUrl());
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public List<String> getTechStack() { return techStack; }
    public String getRole() { return role; }
    public String getFeatures() { return features; }
    public String getProblemSolving() { return problemSolving; }
    public String getAchievements() { return achievements; }
    public String getGithubUrl() { return githubUrl; }
    public String getDeployUrl() { return deployUrl; }
}
