package com.careerradar.job;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobSourceRepository extends JpaRepository<JobSource, Long> {
    Optional<JobSource> findByCode(String code);
}
