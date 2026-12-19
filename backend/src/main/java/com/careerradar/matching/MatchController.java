package com.careerradar.matching;

import com.careerradar.auth.User;
import com.careerradar.common.ApiResponse;
import jakarta.persistence.EntityManager;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MatchController {

    public record Settings(boolean aiConsent, boolean aiConfigured) {}
    public record SettingsRequest(boolean aiConsent) {}

    private final MatchService service;
    private final EntityManager em;

    MatchController(MatchService service, EntityManager em) {
        this.service = service;
        this.em = em;
    }

    private static Long uid(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    @GetMapping("/matches")
    public ApiResponse<MatchService.Page> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") int minScore,
                                  @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.list(uid(jwt), Math.max(0, minScore), Math.max(0, page), Math.clamp(size, 1, 100)));
    }

    @GetMapping("/matches/{jobId}")
    public ApiResponse<MatchService.Detail> detail(@AuthenticationPrincipal Jwt jwt, @PathVariable Long jobId) {
        return ApiResponse.ok(service.detail(uid(jwt), jobId));
    }

    @PostMapping("/matches/{jobId}/explain")
    public ApiResponse<MatchService.Detail> explain(@AuthenticationPrincipal Jwt jwt, @PathVariable Long jobId) {
        return ApiResponse.ok(service.explain(uid(jwt), jobId));
    }

    @GetMapping("/settings")
    @Transactional(readOnly = true)
    public ApiResponse<Settings> settings(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(new Settings(em.find(User.class, uid(jwt)).isAiConsent(), service.llmConfigured()));
    }

    /** Withdrawing consent also deletes every stored explanation. */
    @PutMapping("/settings")
    @Transactional
    public ApiResponse<Settings> update(@AuthenticationPrincipal Jwt jwt, @RequestBody SettingsRequest r) {
        User u = em.find(User.class, uid(jwt));
        u.setAiConsent(r.aiConsent());
        if (!r.aiConsent()) service.deleteExplanations(u.getId());
        return ApiResponse.ok(new Settings(u.isAiConsent(), service.llmConfigured()));
    }

    @Configuration
    static class Config {
        @Bean
        ScoreCalculator scoreCalculator(Environment env) {
            return new ScoreCalculator(Binder.get(env).bind("matching.weights", Bindable.mapOf(String.class, Integer.class)).get());
        }
    }
}
