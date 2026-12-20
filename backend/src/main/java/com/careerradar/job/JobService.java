package com.careerradar.job;

import com.careerradar.common.ApiException;
import com.careerradar.job.JobDtos.Detail;
import com.careerradar.job.JobDtos.Linked;
import com.careerradar.job.JobDtos.ManualRequest;
import com.careerradar.job.JobDtos.SearchParams;
import com.careerradar.job.JobDtos.Summary;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobService {

    @PersistenceContext
    private EntityManager em;

    private final JobPostRepository posts;
    private final JobSourceRepository sources;
    private final boolean mockVisible;

    JobService(JobPostRepository posts, JobSourceRepository sources,
               @Value("${collect.mock.enabled:false}") boolean mockVisible) {
        this.posts = posts;
        this.sources = sources;
        this.mockVisible = mockVisible;
    }

    public record Page(List<Summary> items, int page, int size, long total) {}

    /**
     * Shared collected posts + the user's own saved links. Filters apply to every row of a duplicate group; each group
     * shows once, as its lowest-id matching row (so an OPEN copy from another source still surfaces).
     * ponytail: LIKE scans; switch title/company to an ngram FULLTEXT index when the table gets large.
     */
    @Transactional(readOnly = true)
    public Page search(Long userId, SearchParams s, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        params.put("me", userId);
        String status = blank(s.status()) ? "OPEN" : s.status().toUpperCase(Locale.ROOT);
        if (!"ALL".equals(status)) params.put("status", parseStatus(status));
        if (!blank(s.q())) params.put("q", like(s.q()));
        List<String> skills = new ArrayList<>();
        if (!blank(s.skills())) {
            for (String k : s.skills().split(",")) if (!k.isBlank()) skills.add(k.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " "));
            if (!skills.isEmpty()) params.put("skills", skills);
        }
        if (!blank(s.region())) params.put("region", like(s.region()));
        if (!blank(s.employmentType())) params.put("et", like(s.employmentType()));
        if (s.deadlineBefore() != null) params.put("deadline", s.deadlineBefore());
        if (s.deadlineAfter() != null) params.put("deadlineFrom", s.deadlineAfter());
        if (!blank(s.source())) params.put("source", s.source().toUpperCase(Locale.ROOT));

        String where = " from JobPost p join p.source src where " + filters("p", "src", params, s)
                + " and not exists (select 1 from JobPost o join o.source osrc where"
                + " coalesce(o.duplicateOfId, o.id) = coalesce(p.duplicateOfId, p.id) and o.id < p.id and "
                + filters("o", "osrc", params, s) + ")";
        String order = "deadline".equals(s.sort())
                ? " order by case when p.deadlineAt is null then 1 else 0 end, p.deadlineAt asc, p.id desc"
                : " order by p.collectedAt desc, p.id desc";

        TypedQuery<Long> count = em.createQuery("select count(p)" + where, Long.class);
        TypedQuery<JobPost> list = em.createQuery("select p" + where + order, JobPost.class);
        params.forEach((k, v) -> { count.setParameter(k, v); list.setParameter(k, v); });
        List<JobPost> rows = list.setFirstResult(page * size).setMaxResults(size).getResultList();
        Map<Long, List<String>> keywords = keywordsOf(rows);
        List<Summary> items = rows.stream().map(p -> new Summary(p.getId(), p.getTitle(), p.getCompanyName(),
                p.getRegion(), p.getCareerRequirement(), p.getEmploymentType(), p.getDeadlineAt(), p.getStatus(),
                p.getSource().getCode(), p.getSource().getName(), p.getCollectedAt(), p.getOwnerUserId() != null,
                keywords.getOrDefault(p.getId(), List.of()))).toList();
        return new Page(items, page, size, count.getSingleResult());
    }

    /** The same conditions for the outer row and for the group sibling check; params are shared by name. */
    private String filters(String p, String src, Map<String, Object> params, SearchParams s) {
        StringBuilder w = new StringBuilder("(" + p + ".ownerUserId is null or " + p + ".ownerUserId = :me)");
        if (!mockVisible) w.append(" and ").append(src).append(".code <> '").append(JobSource.MOCK).append("'");
        if (params.containsKey("status")) w.append(" and ").append(p).append(".status = :status");
        if (params.containsKey("q")) {
            w.append(" and (lower(").append(p).append(".title) like :q escape '\\' or lower(").append(p).append(".companyName) like :q escape '\\')");
        }
        if (params.containsKey("skills")) {
            w.append(" and exists (select 1 from JobPost x join x.skills k where x = ").append(p).append(" and k.name in :skills)");
        }
        if (params.containsKey("region")) w.append(" and lower(").append(p).append(".region) like :region escape '\\'");
        if ("NEW".equalsIgnoreCase(s.career())) {
            w.append(" and (").append(p).append(".careerMinYears = 0 or ").append(p).append(".careerRequirement like '%신입%')");
        } else if ("EXPERIENCED".equalsIgnoreCase(s.career())) {
            w.append(" and (").append(p).append(".careerMinYears > 0 or ").append(p).append(".careerRequirement like '%경력%')");
        }
        if (params.containsKey("et")) w.append(" and lower(").append(p).append(".employmentType) like :et escape '\\'");
        if (params.containsKey("deadline")) w.append(" and ").append(p).append(".deadlineAt <= :deadline");
        if (params.containsKey("deadlineFrom")) w.append(" and ").append(p).append(".deadlineAt >= :deadlineFrom");
        if (params.containsKey("source")) w.append(" and ").append(src).append(".code = :source");
        return w.toString();
    }

    /** Collected (not user-saved) postings since the given time, one per duplicate group. */
    @Transactional(readOnly = true)
    public long countCollectedSince(LocalDateTime since) {
        return em.createQuery("select count(distinct coalesce(p.duplicateOfId, p.id)) from JobPost p join p.source src"
                        + " where p.ownerUserId is null and p.collectedAt >= :since"
                        + (mockVisible ? "" : " and src.code <> '" + JobSource.MOCK + "'"), Long.class)
                .setParameter("since", since).getSingleResult();
    }

    @Transactional(readOnly = true)
    public Detail detail(Long userId, Long id) {
        JobPost p = visible(userId, id);
        Long rep = p.getDuplicateOfId() != null ? p.getDuplicateOfId() : p.getId();
        List<Linked> others = posts.findLinked(rep, rep).stream()
                .filter(o -> !o.getId().equals(p.getId()))
                .map(o -> new Linked(o.getId(), o.getSource().getName(), o.getUrl()))
                .toList();
        return new Detail(p.getId(), p.getTitle(), p.getCompanyName(), p.getUrl(), p.getJobCategory(),
                p.getEmploymentType(), p.getCareerRequirement(), p.getEducationRequirement(), p.getRegion(),
                p.getSalaryText(), p.getBody(), p.getPostedAt(), p.getDeadlineAt(), p.getCollectedAt(),
                p.getLastCheckedAt(), p.getStatus(), p.getSource().getCode(), p.getSource().getName(),
                p.getOwnerUserId() != null, p.getSkills().stream().map(JobPost.Skill::name).sorted().toList(), others);
    }

    @Transactional
    public Detail createManual(Long userId, ManualRequest r) {
        JobSource linkOnly = sources.findByCode(JobSource.LINK_ONLY).orElseThrow();
        JobPost p = new JobPost(linkOnly, null, userId);
        p.apply(toContent(r), LocalDateTime.now());
        posts.save(p);
        return detail(userId, p.getId());
    }

    @Transactional
    public Detail updateManual(Long userId, Long id, ManualRequest r) {
        JobPost p = owned(userId, id);
        p.apply(toContent(r), LocalDateTime.now());
        return detail(userId, id);
    }

    @Transactional
    public void deleteManual(Long userId, Long id) {
        posts.delete(owned(userId, id));
    }

    private static JobContent toContent(ManualRequest r) {
        return new JobContent(null, r.url().strip(), r.companyName().strip(), r.title().strip(), null,
                emptyToNull(r.employmentType()), emptyToNull(r.careerRequirement()), null, null,
                emptyToNull(r.region()), null, emptyToNull(r.body()), null, r.deadlineAt(), true, List.of());
    }

    /** The posting if this user may see it, else 404. */
    public JobPost visible(Long userId, Long id) {
        JobPost p = posts.findById(id).orElse(null);
        boolean hiddenMock = p != null && !mockVisible && JobSource.MOCK.equals(p.getSource().getCode());
        if (p == null || hiddenMock || (p.getOwnerUserId() != null && !p.getOwnerUserId().equals(userId))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "공고를 찾을 수 없습니다.");
        }
        return p;
    }

    private JobPost owned(Long userId, Long id) {
        JobPost p = posts.findById(id).orElse(null);
        if (p == null || p.getOwnerUserId() == null || !p.getOwnerUserId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "공고를 찾을 수 없습니다.");
        }
        return p;
    }

    private Map<Long, List<String>> keywordsOf(List<JobPost> rows) {
        Map<Long, List<String>> out = new LinkedHashMap<>();
        if (rows.isEmpty()) return out;
        em.createQuery("select p.id, k.name from JobPost p join p.skills k where p in :rows order by k.name", Object[].class)
                .setParameter("rows", rows)
                .getResultList()
                .forEach(r -> out.computeIfAbsent((Long) r[0], x -> new ArrayList<>()).add((String) r[1]));
        return out;
    }

    private static JobPost.Status parseStatus(String s) {
        try {
            return JobPost.Status.valueOf(s);
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "status는 OPEN, CLOSED, ALL 중 하나입니다.");
        }
    }

    private static String like(String s) {
        return "%" + s.strip().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String emptyToNull(String s) {
        return blank(s) ? null : s.strip();
    }
}
