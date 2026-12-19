package com.careerradar.profile;

import com.careerradar.common.ApiResponse;
import com.careerradar.profile.ProfileDtos.Completeness;
import com.careerradar.profile.ProfileDtos.ProfileRequest;
import com.careerradar.profile.ProfileDtos.ProfileView;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profiles;

    ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    ApiResponse<ProfileView> get(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(profiles.get(userId(jwt)));
    }

    @PutMapping
    ApiResponse<ProfileView> update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileRequest req) {
        return ApiResponse.ok(profiles.update(userId(jwt), req));
    }

    @GetMapping("/completeness")
    ApiResponse<Completeness> completeness(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(profiles.completeness(userId(jwt)));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
