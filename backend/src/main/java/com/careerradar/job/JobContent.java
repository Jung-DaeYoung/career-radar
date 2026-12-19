package com.careerradar.job;

import java.time.LocalDate;
import java.util.List;

/**
 * One posting in the common shape every source maps to.
 * {@code keywords} are already normalized skill/keyword names as given by the source.
 */
public record JobContent(
        String externalId,
        String url,
        String companyName,
        String title,
        String jobCategory,
        String employmentType,
        String careerRequirement,
        Integer careerMinYears,
        String educationRequirement,
        String region,
        String salaryText,
        String body,
        LocalDate postedAt,
        LocalDate deadlineAt,
        boolean open,
        List<String> keywords) {}
