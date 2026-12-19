package com.careerradar.job.source;

import com.careerradar.job.JobSource;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CrawlRunRepository extends JpaRepository<CrawlRun, Long> {

    @Query("select coalesce(sum(r.apiCalls), 0) from CrawlRun r where r.source = :source and r.startedAt >= :since")
    int sumApiCallsSince(JobSource source, LocalDateTime since);

    @EntityGraph(attributePaths = "source")
    Optional<CrawlRun> findFirstBySourceOrderByStartedAtDesc(JobSource source);

    @Query(value = "select r from CrawlRun r join fetch r.source s where (:code is null or s.code = :code) order by r.startedAt desc",
           countQuery = "select count(r) from CrawlRun r where (:code is null or r.source.code = :code)")
    Page<CrawlRun> search(String code, Pageable pageable);
}
