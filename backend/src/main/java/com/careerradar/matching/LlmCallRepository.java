package com.careerradar.matching;

import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LlmCallRepository extends JpaRepository<LlmCall, Long> {

    @Query("select count(c) from LlmCall c where c.calledAt >= :since")
    long countSince(LocalDateTime since);
}
