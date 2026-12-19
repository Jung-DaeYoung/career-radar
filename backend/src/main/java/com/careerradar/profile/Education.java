package com.careerradar.profile;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "educations")
public class Education extends OwnedItem<Education.Request> {

    public enum Status { ENROLLED, LEAVE, EXPECTED, GRADUATED }

    public record Request(
            @NotBlank(message = "학교명을 입력해 주세요.") @Size(max = 100) String school,
            @Size(max = 100) String major,
            @Min(1) @Max(6) Integer grade,
            LocalDate graduationDate,
            @NotNull(message = "재학 상태를 선택해 주세요.") Status status,
            @DecimalMin("0") @DecimalMax("5") BigDecimal gpa,
            @DecimalMin("1") @DecimalMax("5") BigDecimal gpaScale) {

        @AssertTrue(message = "학점은 만점보다 클 수 없습니다.")
        public boolean isGpaWithinScale() {
            return gpa == null || gpaScale == null || gpa.compareTo(gpaScale) <= 0;
        }
    }

    private String school;
    private String major;
    private Integer grade;
    private LocalDate graduationDate;
    @Enumerated(EnumType.STRING)
    private Status status;
    private BigDecimal gpa;
    private BigDecimal gpaScale;

    @Override
    void apply(Request r) {
        school = r.school().strip();
        major = r.major();
        grade = r.grade();
        graduationDate = r.graduationDate();
        status = r.status();
        gpa = r.gpa();
        gpaScale = r.gpaScale();
    }

    public String getSchool() { return school; }
    public String getMajor() { return major; }
    public Integer getGrade() { return grade; }
    public LocalDate getGraduationDate() { return graduationDate; }
    public Status getStatus() { return status; }
    public BigDecimal getGpa() { return gpa; }
    public BigDecimal getGpaScale() { return gpaScale; }
}
