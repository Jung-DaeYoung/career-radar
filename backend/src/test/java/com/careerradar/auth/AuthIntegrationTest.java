package com.careerradar.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    MockMvc mvc;

    private static String uniqueEmail() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@Example.com";
    }

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String signupAndLogin(String email, String password) throws Exception {
        postJson("/api/auth/signup", """
                {"email":"%s","password":"%s","name":"홍길동"}""".formatted(email, password))
                .andExpect(status().isCreated());
        String body = postJson("/api/auth/login", """
                {"email":"%s","password":"%s"}""".formatted(email, password))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }

    @Test
    void signupLoginAndAccessProtectedApi() throws Exception {
        String email = uniqueEmail();
        String token = signupAndLogin(email, "password123");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    void protectedApiWithoutTokenIs401() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void invalidTokenIs401() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        String email = uniqueEmail();
        signupAndLogin(email, "password123");
        postJson("/api/auth/login", """
                {"email":"%s","password":"wrong-pass"}""".formatted(email))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void duplicateEmailIs409EvenWithDifferentCase() throws Exception {
        String email = uniqueEmail();
        signupAndLogin(email, "password123");
        postJson("/api/auth/signup", """
                {"email":"%s","password":"password123","name":"x"}""".formatted(email.toUpperCase()))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidSignupReturnsFieldErrors() throws Exception {
        postJson("/api/auth/signup", """
                {"email":"not-an-email","password":"short","name":""}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details.email").exists())
                .andExpect(jsonPath("$.error.details.password").exists())
                .andExpect(jsonPath("$.error.details.name").exists());
    }

    @Test
    void deleteAccountRequiresPasswordAndRemovesUser() throws Exception {
        String email = uniqueEmail();
        String token = signupAndLogin(email, "password123");

        mvc.perform(delete("/api/auth/me").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"wrong-pass\"}"))
                .andExpect(status().isForbidden()) // not 401: client must not treat it as session expiry
                .andExpect(jsonPath("$.error.code").value("PASSWORD_MISMATCH"));

        mvc.perform(delete("/api/auth/me").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"password123\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
        postJson("/api/auth/login", """
                {"email":"%s","password":"password123"}""".formatted(email))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordOver72BytesIsFieldErrorNot500() throws Exception {
        String longKorean = "비밀번호".repeat(7); // 28 chars, 84 UTF-8 bytes
        postJson("/api/auth/signup", """
                {"email":"%s","password":"%s","name":"x"}""".formatted(uniqueEmail(), longKorean))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.password").exists());
        postJson("/api/auth/login", """
                {"email":"%s","password":"%s"}""".formatted(uniqueEmail(), longKorean))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void frameworkClientErrorsKeepTheir4xxStatus() throws Exception {
        String token = signupAndLogin(uniqueEmail(), "password123");
        mvc.perform(post("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
