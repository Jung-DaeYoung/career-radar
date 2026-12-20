package com.careerradar.tracking;

import com.careerradar.common.ApiException;
import com.careerradar.job.JobPost;
import com.careerradar.job.JobService;
import com.careerradar.tracking.Application.Status;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackingService {

    /** The whole form: every field is replaced; a null status (PATCH) keeps the current one, (POST) means INTERESTED. */
    public record Request(@NotNull(groups = Create.class, message = "공고를 선택해 주세요.") Long jobPostId,
                          Status status, LocalDate appliedAt, LocalDateTime interviewAt,
                          @Size(max = 2000, message = "메모는 2,000자까지 쓸 수 있어요.") String memo,
                          @Size(max = 500, message = "다음 할 일은 500자까지 쓸 수 있어요.") String nextAction) {

        public interface Create {}

        @Override
        public String toString() { return "Request[redacted]"; }
    }

    public record View(Long id, Long jobPostId, String title, String companyName, LocalDate deadlineAt,
                       JobPost.Status jobStatus, String sourceCode, String sourceName, Status status,
                       LocalDate appliedAt, LocalDateTime interviewAt, String memo, String nextAction,
                       LocalDateTime createdAt, LocalDateTime updatedAt) {

        static View of(Application a) {
            JobPost j = a.getJob();
            return new View(a.getId(), j.getId(), j.getTitle(), j.getCompanyName(), j.getDeadlineAt(), j.getStatus(),
                    j.getSource().getCode(), j.getSource().getName(), a.getStatus(), a.getAppliedAt(),
                    a.getInterviewAt(), a.getMemo(), a.getNextAction(), a.getCreatedAt(), a.getUpdatedAt());
        }
    }

    public record HistoryView(Status fromStatus, Status toStatus, LocalDateTime changedAt) {}

    private final ApplicationRepository apps;
    private final JobService jobs;
    private final EntityManager em;

    TrackingService(ApplicationRepository apps, JobService jobs, EntityManager em) {
        this.apps = apps;
        this.jobs = jobs;
        this.em = em;
    }

    @Transactional(readOnly = true)
    public List<View> list(Long userId, Status status) {
        return apps.list(userId, status).stream().map(View::of).toList();
    }

    @Transactional(readOnly = true)
    public View byJob(Long userId, Long jobPostId) {
        JobPost job = em.find(JobPost.class, jobPostId);
        return job == null ? null : inGroup(userId, job).map(View::of).orElse(null);
    }

    /**
     * One record per real job: a copy of the same posting from another source counts as already tracked.
     * Checked first for a clear message; a parallel insert of the same row still hits uk_applications_user_job (409).
     */
    @Transactional
    public View create(Long userId, Request r) {
        JobPost job = jobs.visible(userId, r.jobPostId());
        if (inGroup(userId, job).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_TRACKED", "이미 관심 등록한 공고입니다.");
        }
        Application a = new Application(userId, job);
        Status status = r.status() == null ? Status.INTERESTED : r.status();
        a.apply(status, r.appliedAt(), r.interviewAt(), trim(r.memo()), trim(r.nextAction()));
        apps.saveAndFlush(a);
        em.persist(new StatusHistory(a.getId(), null, status));
        return View.of(a);
    }

    @Transactional
    public View update(Long userId, Long id, Request r) {
        Application a = owned(userId, id);
        Status before = a.getStatus();
        Status after = r.status() == null ? before : r.status();
        a.apply(after, r.appliedAt(), r.interviewAt(), trim(r.memo()), trim(r.nextAction()));
        if (after != before) em.persist(new StatusHistory(a.getId(), before, after));
        return View.of(a);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        apps.delete(owned(userId, id)); // history goes with it (FK cascade)
    }

    @Transactional(readOnly = true)
    public List<HistoryView> history(Long userId, Long id) {
        return apps.history(owned(userId, id).getId()).stream()
                .map(h -> new HistoryView(h.getFromStatus(), h.getToStatus(), h.getChangedAt())).toList();
    }

    private java.util.Optional<Application> inGroup(Long userId, JobPost job) {
        Long groupId = job.getDuplicateOfId() != null ? job.getDuplicateOfId() : job.getId();
        return apps.findInGroup(userId, groupId).stream().findFirst();
    }

    private Application owned(Long userId, Long id) {
        return apps.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "지원 기록을 찾을 수 없습니다."));
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
