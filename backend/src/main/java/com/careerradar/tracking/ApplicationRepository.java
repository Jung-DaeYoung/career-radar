package com.careerradar.tracking;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    Optional<Application> findByIdAndUserId(Long id, Long userId);

    /** The record for any posting of the duplicate group (the same job collected from several sources). */
    @Query("select a from Application a join fetch a.job j join fetch j.source where a.userId = :userId"
            + " and coalesce(j.duplicateOfId, j.id) = :groupId")
    List<Application> findInGroup(Long userId, Long groupId);

    @Query("select a from Application a join fetch a.job j join fetch j.source where a.userId = :userId"
            + " and (:status is null or a.status = :status) order by a.updatedAt desc, a.id desc")
    List<Application> list(Long userId, Application.Status status);

    @Query("select h from StatusHistory h where h.applicationId = :applicationId order by h.changedAt, h.id")
    List<StatusHistory> history(Long applicationId);

    @Query("select a.status, count(a) from Application a where a.userId = :userId group by a.status")
    List<Object[]> countByStatus(Long userId);

    @Query("select a.job.companyName, count(a) from Application a where a.userId = :userId"
            + " group by a.job.companyName order by count(a) desc, a.job.companyName")
    List<Object[]> companies(Long userId, org.springframework.data.domain.Limit limit);
}
