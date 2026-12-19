package com.careerradar.job;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;

/** Hashes for change detection and cross-source duplicate candidates. */
public final class JobKeys {

    private JobKeys() {}

    public static String contentHash(JobContent c) {
        return sha1(String.join("\u0001", Objects.toString(c.url(), ""), c.companyName(), c.title(),
                Objects.toString(c.jobCategory(), ""), Objects.toString(c.employmentType(), ""),
                Objects.toString(c.careerRequirement(), ""), Objects.toString(c.educationRequirement(), ""),
                Objects.toString(c.region(), ""), Objects.toString(c.salaryText(), ""), Objects.toString(c.body(), ""),
                Objects.toString(c.postedAt(), ""), Objects.toString(c.deadlineAt(), ""), String.valueOf(c.open()),
                String.join(",", c.keywords())));
    }

    /** Same company + same title after normalization. Only a candidate: deadlines must also match to link. */
    public static String dedupKey(String company, String title) {
        return sha1(normalizeCompany(company) + "|" + normalizeText(title));
    }

    static String normalizeCompany(String company) {
        return normalizeText(company.replace("(주)", "").replace("㈜", "").replace("주식회사", ""));
    }

    static String normalizeText(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\s\\p{Punct}·]+", "");
    }

    private static String sha1(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
