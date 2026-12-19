package com.careerradar.job;

import java.util.List;

/**
 * Requirements an LLM extracted from a posting body. Every item carries the exact quote it came from and was kept only
 * if that quote is in the body. {@code contentHash} ties it to the body version it was made from.
 */
public record AiRequirements(String contentHash, List<Item> requiredSkills, List<Item> preferredSkills,
                             Integer careerMinYears, List<Item> duties, List<Item> qualifications, List<Item> preferences) {

    public record Item(String text, String quote) {}
}
