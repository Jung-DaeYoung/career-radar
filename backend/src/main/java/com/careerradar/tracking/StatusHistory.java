package com.careerradar.tracking;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "application_status_history")
public class StatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long applicationId;
    @Enumerated(EnumType.STRING)
    private Application.Status fromStatus;
    @Enumerated(EnumType.STRING)
    private Application.Status toStatus;
    private LocalDateTime changedAt;

    protected StatusHistory() {}

    StatusHistory(Long applicationId, Application.Status from, Application.Status to) {
        this.applicationId = applicationId;
        this.fromStatus = from;
        this.toStatus = to;
        this.changedAt = LocalDateTime.now();
    }

    public Application.Status getFromStatus() { return fromStatus; }
    public Application.Status getToStatus() { return toStatus; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
