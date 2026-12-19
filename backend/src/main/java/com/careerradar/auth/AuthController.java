package com.careerradar.auth;

import com.careerradar.auth.AuthDtos.DeleteAccountRequest;
import com.careerradar.auth.AuthDtos.LoginRequest;
import com.careerradar.auth.AuthDtos.MeResponse;
import com.careerradar.auth.AuthDtos.SignupRequest;
import com.careerradar.auth.AuthDtos.TokenResponse;
import com.careerradar.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<MeResponse> signup(@Valid @RequestBody SignupRequest req) {
        return ApiResponse.ok(auth.signup(req));
    }

    @PostMapping("/login")
    ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok(auth.login(req.email(), req.password()));
    }

    @GetMapping("/me")
    ApiResponse<MeResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(auth.me(Long.valueOf(jwt.getSubject())));
    }

    @DeleteMapping("/me")
    ApiResponse<Void> delete(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeleteAccountRequest req) {
        auth.delete(Long.valueOf(jwt.getSubject()), req.password());
        return ApiResponse.ok(null);
    }
}
