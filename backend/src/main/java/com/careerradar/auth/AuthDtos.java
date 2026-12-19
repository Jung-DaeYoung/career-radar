package com.careerradar.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {}

    public record SignupRequest(
            @NotBlank(message = "이메일을 입력해 주세요.") @Email(message = "이메일 형식이 아닙니다.") @Size(max = 255) String email,
            @NotBlank(message = "비밀번호를 입력해 주세요.") @Size(min = 8, max = 72, message = "비밀번호는 8자 이상으로 입력해 주세요.") String password,
            @NotBlank(message = "이름을 입력해 주세요.") @Size(max = 50, message = "이름은 50자 이하로 입력해 주세요.") String name) {

        @Override
        public String toString() { return "SignupRequest[redacted]"; }
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
        @Override
        public String toString() { return "LoginRequest[redacted]"; }
    }

    public record DeleteAccountRequest(@NotBlank(message = "비밀번호를 입력해 주세요.") String password) {
        @Override
        public String toString() { return "DeleteAccountRequest[redacted]"; }
    }

    public record TokenResponse(String accessToken, long expiresIn) {}

    public record MeResponse(Long id, String email, String name, boolean aiConsent, LocalDateTime createdAt) {
        static MeResponse of(User u) {
            return new MeResponse(u.getId(), u.getEmail(), u.getName(), u.isAiConsent(), u.getCreatedAt());
        }
    }
}
