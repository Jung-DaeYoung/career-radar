package com.careerradar.profile;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

@Entity
@Table(name = "profile_skills")
public class ProfileSkill extends OwnedItem<ProfileSkill.Request> {

    public enum Category { LANGUAGE, FRAMEWORK, DATABASE, CLOUD, TOOL, ETC }

    public record Request(
            @NotBlank(message = "기술명을 입력해 주세요.") @Size(max = 100) String name,
            @NotNull(message = "분류를 선택해 주세요.") Category category,
            @NotNull(message = "숙련도를 선택해 주세요.") @Min(1) @Max(5) Integer proficiency,
            @Size(max = 500) String experienceNote) {}

    private String nameNormalized;
    private String displayName;
    @Enumerated(EnumType.STRING)
    private Category category;
    private Integer proficiency;
    private String experienceNote;

    @Override
    void apply(Request r) {
        displayName = r.name().strip();
        nameNormalized = normalize(displayName);
        category = r.category();
        proficiency = r.proficiency();
        experienceNote = r.experienceNote();
    }

    // ponytail: case/space only; alias map (스프링부트 -> spring boot) comes with matching in Phase 4
    static String normalize(String name) {
        return name.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    public String getName() { return displayName; }
    public String getNameNormalized() { return nameNormalized; }
    public Category getCategory() { return category; }
    public Integer getProficiency() { return proficiency; }
    public String getExperienceNote() { return experienceNote; }
}
