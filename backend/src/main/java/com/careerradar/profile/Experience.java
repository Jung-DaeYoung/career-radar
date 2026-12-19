package com.careerradar.profile;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Entity
@Table(name = "experiences")
public class Experience extends OwnedItem<Experience.Request> {

    public enum Type { WORK, INTERN, ACTIVITY, CONTEST, PART_TIME, ETC }

    public record Request(
            @NotNull(message = "유형을 선택해 주세요.") Type type,
            @NotBlank(message = "활동명을 입력해 주세요.") @Size(max = 100) String title,
            @Size(max = 100) String organization,
            LocalDate startDate,
            LocalDate endDate,
            @Size(max = 5000) String description) {

        @AssertTrue(message = "종료일은 시작일보다 빠를 수 없습니다.")
        public boolean isPeriodValid() {
            return startDate == null || endDate == null || !endDate.isBefore(startDate);
        }
    }

    @Enumerated(EnumType.STRING)
    private Type type;
    private String title;
    private String organization;
    private LocalDate startDate;
    private LocalDate endDate;
    private String description;

    @Override
    void apply(Request r) {
        type = r.type();
        title = r.title().strip();
        organization = r.organization();
        startDate = r.startDate();
        endDate = r.endDate();
        description = r.description();
    }

    public Type getType() { return type; }
    public String getTitle() { return title; }
    public String getOrganization() { return organization; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getDescription() { return description; }
}
