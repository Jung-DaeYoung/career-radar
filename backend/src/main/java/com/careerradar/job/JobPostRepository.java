package com.careerradar.job;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface JobPostRepository extends JpaRepository<JobPost, Long> {

    Optional<JobPost> findBySourceAndExternalId(JobSource source, String externalId);

    boolean existsBySource_CodeAndExternalId(String sourceCode, String externalId);

    /** Earliest representative post from another source with the same normalized company/title and deadline. */
    @Query("""
            select p from JobPost p
            where p.dedupKey = :key and p.source <> :source and p.deadlineAt = :deadline
              and p.duplicateOfId is null and p.ownerUserId is null
            order by p.id""")
    List<JobPost> findDuplicateCandidates(String key, JobSource source, LocalDate deadline);

    @Query("select p from JobPost p where p.duplicateOfId = :id or (p.id = :dupOf) or (p.duplicateOfId = :dupOf and p.id <> :id)")
    List<JobPost> findLinked(Long id, Long dupOf);

    @Modifying
    @Query("update JobPost p set p.status = com.careerradar.job.JobPost.Status.CLOSED where p.status = com.careerradar.job.JobPost.Status.OPEN and p.deadlineAt < :today")
    int closeExpired(LocalDate today);
}
