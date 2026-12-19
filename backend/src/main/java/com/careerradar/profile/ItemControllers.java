package com.careerradar.profile;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** One endpoint per profile list type; all behavior lives in {@link ItemController}. */
final class ItemControllers {

    private ItemControllers() {}

    @RestController
    @RequestMapping("/api/profile/educations")
    static class Educations extends ItemController<Education, Education.Request> {
        Educations() { super(Education.class, Education::new); }
    }

    @RestController
    @RequestMapping("/api/profile/skills")
    static class Skills extends ItemController<ProfileSkill, ProfileSkill.Request> {
        Skills() { super(ProfileSkill.class, ProfileSkill::new); }
    }

    @RestController
    @RequestMapping("/api/profile/projects")
    static class Projects extends ItemController<Project, Project.Request> {
        Projects() { super(Project.class, Project::new); }
    }

    @RestController
    @RequestMapping("/api/profile/experiences")
    static class Experiences extends ItemController<Experience, Experience.Request> {
        Experiences() { super(Experience.class, Experience::new); }
    }

    @RestController
    @RequestMapping("/api/profile/certifications")
    static class Certifications extends ItemController<Certification, Certification.Request> {
        Certifications() { super(Certification.class, Certification::new); }
    }
}
