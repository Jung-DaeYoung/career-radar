package com.careerradar.profile;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Certificates and language tests (type = LANGUAGE, with score). */
@Entity
@Table(name = "certifications")
public class Certification extends OwnedItem<Certification.Request> {

    public enum Type { CERT, LANGUAGE }

    public record Request(
            @NotNull(message = "유형을 선택해 주세요.") Type type,
            @NotBlank(message = "이름을 입력해 주세요.") @Size(max = 100) String name,
            @Size(max = 30) String score,
            LocalDate acquiredDate) {}

    @Enumerated(EnumType.STRING)
    private Type type;
    private String name;
    private String score;
    private LocalDate acquiredDate;

    @Override
    void apply(Request r) {
        type = r.type();
        name = r.name().strip();
        score = r.score();
        acquiredDate = r.acquiredDate();
    }

    public Type getType() { return type; }
    public String getName() { return name; }
    public String getScore() { return score; }
    public LocalDate getAcquiredDate() { return acquiredDate; }
}
