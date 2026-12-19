package com.careerradar.auth;

import com.careerradar.auth.AuthDtos.MeResponse;
import com.careerradar.auth.AuthDtos.SignupRequest;
import com.careerradar.auth.AuthDtos.TokenResponse;
import com.careerradar.common.ApiException;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration expiry;
    /** Compared against when the email is unknown, so login timing doesn't reveal registered emails. */
    private final String dummyHash;

    AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                @Value("${jwt.expiry}") Duration expiry) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.expiry = expiry;
        this.dummyHash = passwordEncoder.encode("timing-equalizer");
    }

    @Transactional
    public MeResponse signup(SignupRequest req) {
        if (tooLongForBcrypt(req.password())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "입력값을 확인해 주세요.",
                    Map.of("password", "비밀번호가 너무 깁니다. 한글은 24자 이하로 입력해 주세요."));
        }
        String email = normalize(req.email());
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "이미 가입된 이메일입니다.");
        }
        try {
            User user = users.saveAndFlush(new User(email, passwordEncoder.encode(req.password()), req.name().strip()));
            return MeResponse.of(user);
        } catch (DataIntegrityViolationException e) { // concurrent signup with same email
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "이미 가입된 이메일입니다.");
        }
    }

    @Transactional(readOnly = true)
    public TokenResponse login(String email, String password) {
        User found = users.findByEmail(normalize(email)).orElse(null);
        boolean ok = passwordMatches(password, found == null ? dummyHash : found.getPasswordHash());
        if (found == null || !ok) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "이메일 또는 비밀번호가 올바르지 않습니다.");
        }
        User user = found;
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(expiry))
                .claim("scope", user.getRole())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenResponse(token, expiry.toSeconds());
    }

    @Transactional(readOnly = true)
    public MeResponse me(Long userId) {
        return MeResponse.of(find(userId));
    }

    /** Deletes the account; user-owned rows in later tables cascade via FK ON DELETE CASCADE. */
    @Transactional
    public void delete(Long userId, String password) {
        User user = find(userId);
        if (!passwordMatches(password, user.getPasswordHash())) {
            // 403, not 401: the session is valid, only the confirmation failed
            throw new ApiException(HttpStatus.FORBIDDEN, "PASSWORD_MISMATCH", "비밀번호가 올바르지 않습니다.");
        }
        users.delete(user);
    }

    private User find(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "사용자를 찾을 수 없습니다."));
    }

    private boolean passwordMatches(String raw, String hash) {
        return !tooLongForBcrypt(raw) && passwordEncoder.matches(raw, hash);
    }

    /** BCrypt accepts at most 72 bytes; @Size counts characters. */
    private static boolean tooLongForBcrypt(String raw) {
        return raw.getBytes(StandardCharsets.UTF_8).length > 72;
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
