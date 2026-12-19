package com.careerradar.matching;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface JobMatchRepository extends JpaRepository<JobMatch, Long> {

    Optional<JobMatch> findByUserIdAndJobPostId(Long userId, Long jobPostId);

    @Modifying
    @Query("delete from JobMatch m where m.userId = :userId")
    int deleteAllForUser(Long userId);
}
