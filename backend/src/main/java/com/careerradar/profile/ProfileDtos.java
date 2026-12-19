package com.careerradar.profile;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class ProfileDtos {

    private ProfileDtos() {}

    public record ProfileRequest(
            @NotBlank(message = "이름을 입력해 주세요.") @Size(max = 50) String name,
            @Size(max = 30) @Pattern(regexp = "^$|^[0-9+\\- ]{7,30}$", message = "숫자와 하이픈(-)으로 입력해 주세요.") String phone,
            @Size(max = 100) String region,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> desiredJobs,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> desiredIndustries,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> desiredRegions,
            @Min(value = 0, message = "0 이상으로 입력해 주세요.") @Max(100000) Integer desiredSalaryMin,
            @Size(max = 10) List<@NotBlank @Size(max = 30) String> employmentTypes,
            @Size(max = 10) List<@NotBlank @Size(max = 30) String> companySizes,
            @Size(max = 10) List<@NotBlank @Size(max = 30) String> preferredCompanyTypes,
            UserProfile.CareerLevel careerLevel) {

        @Override
        public String toString() { return "ProfileRequest[redacted]"; }
    }

    /** name/email live on users; everything else on user_profiles. */
    public record ProfileView(String name, String email, UserProfile profile) {}

    public record Section(String key, String label) {}

    public record Completeness(int percent, List<Section> missing) {

        /** 7 equally weighted sections; each is either done or missing. */
        static Completeness of(boolean basic, boolean preferences, long educations, long skills,
                               long projects, long experiences, long certifications) {
            List<Section> missing = new java.util.ArrayList<>();
            if (!basic) missing.add(new Section("basic", "거주 지역"));
            if (!preferences) missing.add(new Section("preferences", "희망 직무"));
            if (educations == 0) missing.add(new Section("educations", "학력"));
            if (skills < ProfileService.MIN_SKILLS) missing.add(new Section("skills", "기술 " + ProfileService.MIN_SKILLS + "개 이상"));
            if (projects == 0) missing.add(new Section("projects", "프로젝트"));
            if (experiences == 0) missing.add(new Section("experiences", "경력·활동"));
            if (certifications == 0) missing.add(new Section("certifications", "자격증·어학"));
            int sections = 7;
            return new Completeness(Math.round((sections - missing.size()) * 100f / sections), missing);
        }
    }
}
