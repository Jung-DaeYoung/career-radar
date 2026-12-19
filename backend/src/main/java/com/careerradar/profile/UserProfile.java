package com.careerradar.profile;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Basic info (besides name/email on users) and desired job conditions. 1:1 with users. */
@Entity
@Table(name = "user_profiles")
public class UserProfile {

    public enum CareerLevel { NEW, EXPERIENCED, ANY }

    @Id
    @JsonIgnore
    private Long userId;
    private String phone;
    private String region;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> desiredJobs = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> desiredIndustries = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> desiredRegions = new ArrayList<>();
    private Integer desiredSalaryMin;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> employmentTypes = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> companySizes = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> preferredCompanyTypes = new ArrayList<>();
    @Enumerated(EnumType.STRING)
    private CareerLevel careerLevel;
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected UserProfile() {}

    UserProfile(Long userId) {
        this.userId = userId;
    }

    void apply(ProfileDtos.ProfileRequest r) {
        phone = Project.blankToNull(r.phone());
        region = Project.blankToNull(r.region());
        desiredJobs = clean(r.desiredJobs());
        desiredIndustries = clean(r.desiredIndustries());
        desiredRegions = clean(r.desiredRegions());
        desiredSalaryMin = r.desiredSalaryMin();
        employmentTypes = clean(r.employmentTypes());
        companySizes = clean(r.companySizes());
        preferredCompanyTypes = clean(r.preferredCompanyTypes());
        careerLevel = r.careerLevel();
        updatedAt = LocalDateTime.now();
    }

    private static List<String> clean(List<String> values) {
        return values == null ? new ArrayList<>() : values.stream().map(String::strip).distinct().toList();
    }

    public String getPhone() { return phone; }
    public String getRegion() { return region; }
    public List<String> getDesiredJobs() { return desiredJobs; }
    public List<String> getDesiredIndustries() { return desiredIndustries; }
    public List<String> getDesiredRegions() { return desiredRegions; }
    public Integer getDesiredSalaryMin() { return desiredSalaryMin; }
    public List<String> getEmploymentTypes() { return employmentTypes; }
    public List<String> getCompanySizes() { return companySizes; }
    public List<String> getPreferredCompanyTypes() { return preferredCompanyTypes; }
    public CareerLevel getCareerLevel() { return careerLevel; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
