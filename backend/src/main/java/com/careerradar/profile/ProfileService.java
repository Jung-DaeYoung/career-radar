package com.careerradar.profile;

import com.careerradar.auth.User;
import com.careerradar.auth.UserRepository;
import com.careerradar.common.ApiException;
import com.careerradar.profile.ProfileDtos.Completeness;
import com.careerradar.profile.ProfileDtos.ProfileRequest;
import com.careerradar.profile.ProfileDtos.ProfileView;
import com.careerradar.profile.ProfileDtos.Section;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    /** Skills needed before matching has something to work with. */
    static final int MIN_SKILLS = 3;

    @PersistenceContext
    private EntityManager em;

    private final UserRepository users;

    ProfileService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public ProfileView get(Long userId) {
        User user = user(userId);
        UserProfile profile = em.find(UserProfile.class, userId);
        return new ProfileView(user.getName(), user.getEmail(), profile != null ? profile : new UserProfile(userId));
    }

    @Transactional
    public ProfileView update(Long userId, ProfileRequest req) {
        User user = user(userId);
        user.rename(req.name().strip());
        UserProfile profile = em.find(UserProfile.class, userId);
        if (profile == null) {
            profile = new UserProfile(userId);
            em.persist(profile);
        }
        profile.apply(req);
        return new ProfileView(user.getName(), user.getEmail(), profile);
    }

    @Transactional(readOnly = true)
    public Completeness completeness(Long userId) {
        UserProfile p = em.find(UserProfile.class, userId);
        return Completeness.of(
                p != null && p.getRegion() != null,
                p != null && !p.getDesiredJobs().isEmpty(),
                count(Education.class, userId),
                count(ProfileSkill.class, userId),
                count(Project.class, userId),
                count(Experience.class, userId),
                count(Certification.class, userId));
    }

    private long count(Class<?> type, Long userId) {
        return em.createQuery("select count(e) from " + type.getSimpleName() + " e where e.userId = :u", Long.class)
                .setParameter("u", userId)
                .getSingleResult();
    }

    private User user(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "사용자를 찾을 수 없습니다."));
    }
}
