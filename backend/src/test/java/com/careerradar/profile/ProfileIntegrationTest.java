package com.careerradar.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careerradar.TestAuth;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private static final String PROJECT = """
            {"name":"Career Radar","techStack":["Java"," Spring Boot ","Java"],"startDate":"2026-01-01","endDate":"2026-06-30",
             "githubUrl":"https://github.com/example/radar"}""";

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
                               String auth, String json) throws Exception {
        if (json != null) req.contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(req.header("Authorization", auth));
    }

    private long create(String auth, String path, String json) throws Exception {
        String body = send(post(path), auth, json).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.data.id")).longValue();
    }

    @Test
    void emptyProfileThenUpdateRoundTrips() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(get("/api/profile"), a, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("tester"))
                .andExpect(jsonPath("$.data.profile.desiredJobs").isEmpty());

        send(put("/api/profile"), a, """
                {"name":"김개발","region":"서울","desiredJobs":["백엔드 개발자"],"employmentTypes":["정규직"],
                 "desiredSalaryMin":3500,"careerLevel":"NEW"}""").andExpect(status().isOk());

        send(get("/api/profile"), a, null)
                .andExpect(jsonPath("$.data.name").value("김개발"))
                .andExpect(jsonPath("$.data.profile.region").value("서울"))
                .andExpect(jsonPath("$.data.profile.desiredJobs[0]").value("백엔드 개발자"))
                .andExpect(jsonPath("$.data.profile.careerLevel").value("NEW"))
                .andExpect(jsonPath("$.data.profile.userId").doesNotExist());
    }

    @Test
    void projectCrudWithJsonTechStack() throws Exception {
        String a = TestAuth.newUser(mvc);
        long id = create(a, "/api/profile/projects", PROJECT);

        send(get("/api/profile/projects"), a, null)
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].techStack.length()").value(2)) // trimmed + de-duplicated
                .andExpect(jsonPath("$.data[0].techStack[1]").value("Spring Boot"))
                .andExpect(jsonPath("$.data[0].userId").doesNotExist());

        send(put("/api/profile/projects/" + id), a, """
                {"name":"Renamed","techStack":["React"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Renamed"))
                .andExpect(jsonPath("$.data.githubUrl").doesNotExist()); // PUT replaces all fields

        send(delete("/api/profile/projects/" + id), a, null).andExpect(status().isOk());
        send(get("/api/profile/projects"), a, null).andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void otherUsersItemsAreInvisibleAndUntouchable() throws Exception {
        String a = TestAuth.newUser(mvc);
        String b = TestAuth.newUser(mvc);
        long id = create(a, "/api/profile/projects", PROJECT);

        send(get("/api/profile/projects"), b, null).andExpect(jsonPath("$.data").isEmpty());
        send(put("/api/profile/projects/" + id), b, "{\"name\":\"hijack\"}").andExpect(status().isNotFound());
        send(delete("/api/profile/projects/" + id), b, null).andExpect(status().isNotFound());
        send(get("/api/profile/projects"), a, null).andExpect(jsonPath("$.data[0].name").value("Career Radar"));
    }

    @Test
    void rejectsUnsafeUrlsAndInvalidPeriods() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(post("/api/profile/projects"), a, """
                {"name":"x","githubUrl":"javascript:alert(1)","startDate":"2026-05-01","endDate":"2026-01-01"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.githubUrl").exists())
                .andExpect(jsonPath("$.error.details.periodValid").exists());
        send(post("/api/profile/educations"), a, """
                {"school":"한국대","status":"ENROLLED","gpa":4.8,"gpaScale":4.5}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.gpaWithinScale").exists());
        send(post("/api/profile/skills"), a, """
                {"name":"Java","category":"NOPE","proficiency":3}""")
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateSkillIgnoringCaseIs409() throws Exception {
        String a = TestAuth.newUser(mvc);
        create(a, "/api/profile/skills", "{\"name\":\"Spring Boot\",\"category\":\"FRAMEWORK\",\"proficiency\":3}");
        send(post("/api/profile/skills"), a, "{\"name\":\"spring  boot\",\"category\":\"FRAMEWORK\",\"proficiency\":4}")
                .andExpect(status().isConflict());
    }

    @Test
    void nonUniqueIntegrityFailureIsNotReportedAsDuplicate() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(delete("/api/auth/me"), a, "{\"password\":\"password123\"}").andExpect(status().isOk());
        // token still valid until expiry; the FK to users fails
        send(post("/api/profile/skills"), a, "{\"name\":\"Go\",\"category\":\"LANGUAGE\",\"proficiency\":2}")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"));
    }

    @Test
    void completenessTracksSections() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(get("/api/profile/completeness"), a, null)
                .andExpect(jsonPath("$.data.percent").value(0))
                .andExpect(jsonPath("$.data.missing.length()").value(7));

        send(put("/api/profile"), a, "{\"name\":\"x\",\"region\":\"서울\",\"desiredJobs\":[\"백엔드\"]}");
        create(a, "/api/profile/projects", PROJECT);
        for (String s : new String[] {"Java", "Spring", "MySQL"}) {
            create(a, "/api/profile/skills", "{\"name\":\"%s\",\"category\":\"ETC\",\"proficiency\":3}".formatted(s));
        }
        send(get("/api/profile/completeness"), a, null)
                .andExpect(jsonPath("$.data.percent").value(57)) // 4 of 7
                .andExpect(jsonPath("$.data.missing[*].key").value(
                        org.hamcrest.Matchers.containsInAnyOrder("educations", "experiences", "certifications")));
    }

    @Test
    void completenessBoundaries() {
        assertThat(ProfileDtos.Completeness.of(true, true, 1, 3, 1, 1, 1).percent()).isEqualTo(100);
        assertThat(ProfileDtos.Completeness.of(true, true, 1, 2, 1, 1, 1).missing())
                .extracting(ProfileDtos.Section::key).containsExactly("skills");
    }

    @Test
    void deletingAccountRemovesAllProfileRows() throws Exception {
        String a = TestAuth.newUser(mvc);
        send(put("/api/profile"), a, "{\"name\":\"x\",\"region\":\"서울\"}");
        create(a, "/api/profile/projects", PROJECT);
        create(a, "/api/profile/skills", "{\"name\":\"Go\",\"category\":\"LANGUAGE\",\"proficiency\":2}");
        String me = send(get("/api/auth/me"), a, null).andReturn().getResponse().getContentAsString();
        long userId = ((Number) JsonPath.read(me, "$.data.id")).longValue();

        send(delete("/api/auth/me"), a, "{\"password\":\"password123\"}").andExpect(status().isOk());

        for (String table : new String[] {"user_profiles", "projects", "profile_skills"}) {
            Integer left = jdbc.queryForObject("select count(*) from " + table + " where user_id = ?", Integer.class, userId);
            assertThat(left).as(table).isZero();
        }
    }
}
