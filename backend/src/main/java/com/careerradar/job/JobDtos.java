package com.careerradar.job;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class JobDtos {

    private JobDtos() {}

    public record SearchParams(String q, String skills, String region, String career, String employmentType,
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deadlineBefore, String source, String status, String sort,
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deadlineAfter) {}

    public record Summary(Long id, String title, String companyName, String region, String careerRequirement,
                          String employmentType, LocalDate deadlineAt, JobPost.Status status, String sourceCode,
                          String sourceName, LocalDateTime collectedAt, boolean owned, List<String> keywords) {}

    public record Linked(Long id, String sourceName, String url) {}

    public record Detail(Long id, String title, String companyName, String url, String jobCategory,
                         String employmentType, String careerRequirement, String educationRequirement, String region,
                         String salaryText, String body, LocalDate postedAt, LocalDate deadlineAt,
                         LocalDateTime collectedAt, LocalDateTime lastCheckedAt, JobPost.Status status,
                         String sourceCode, String sourceName, boolean owned, List<String> keywords,
                         List<Linked> otherSources) {}

    /** A posting from a site without an API, saved by the user. The server never requests this url. */
    public record ManualRequest(
            @NotBlank(message = "공고 주소를 입력해 주세요.") @Size(max = 1000)
            @Pattern(regexp = "^https?://\\S+$", message = "http:// 또는 https:// 로 시작하는 주소를 입력해 주세요.") String url,
            @NotBlank(message = "회사명을 입력해 주세요.") @Size(max = 200) String companyName,
            @NotBlank(message = "공고 제목을 입력해 주세요.") @Size(max = 300) String title,
            LocalDate deadlineAt,
            @Size(max = 300) String region,
            @Size(max = 100) String employmentType,
            @Size(max = 100) String careerRequirement,
            @Size(max = 20000, message = "본문은 20,000자까지 붙여넣을 수 있어요.") String body) {}
}
