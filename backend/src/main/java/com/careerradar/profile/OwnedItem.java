package com.careerradar.profile;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/** A profile list entry owned by one user. {@code R} is its validated request body. */
@MappedSuperclass
public abstract class OwnedItem<R> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @Column(nullable = false, updatable = false)
    private Long userId;

    public Long getId() { return id; }
    Long getUserId() { return userId; }
    void setUserId(Long userId) { this.userId = userId; }

    /** Copies every field from the request (full replace, PUT semantics). */
    abstract void apply(R req);
}
