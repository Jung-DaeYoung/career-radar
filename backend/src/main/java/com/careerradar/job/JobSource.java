package com.careerradar.job;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "job_sources")
public class JobSource {

    public static final String LINK_ONLY = "LINK_ONLY";
    public static final String MOCK = "MOCK";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private String name;
    private String accessType;
    private LocalDateTime lastSuccessAt;

    protected JobSource() {}

    public JobSource(String code, String name, String accessType) {
        this.code = code;
        this.name = name;
        this.accessType = accessType;
    }

    public void markSuccess(LocalDateTime at) { this.lastSuccessAt = at; }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getAccessType() { return accessType; }
    public LocalDateTime getLastSuccessAt() { return lastSuccessAt; }
}
