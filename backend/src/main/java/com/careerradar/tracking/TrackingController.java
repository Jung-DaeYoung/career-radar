package com.careerradar.tracking;

import com.careerradar.common.ApiResponse;
import com.careerradar.tracking.TrackingService.HistoryView;
import com.careerradar.tracking.TrackingService.Request;
import com.careerradar.tracking.TrackingService.View;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class TrackingController {

    private final TrackingService service;

    TrackingController(TrackingService service) {
        this.service = service;
    }

    private static Long uid(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    @GetMapping
    public ApiResponse<List<View>> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Application.Status status) {
        return ApiResponse.ok(service.list(uid(jwt), status));
    }

    /** The user's record for one posting, or data: null. */
    @GetMapping("/by-job/{jobPostId}")
    public ApiResponse<View> byJob(@AuthenticationPrincipal Jwt jwt, @PathVariable Long jobPostId) {
        return ApiResponse.ok(service.byJob(uid(jwt), jobPostId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<View> create(@AuthenticationPrincipal Jwt jwt,
                                    @Validated({Default.class, Request.Create.class}) @RequestBody Request r) {
        return ApiResponse.ok(service.create(uid(jwt), r));
    }

    @PatchMapping("/{id}")
    public ApiResponse<View> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody Request r) {
        return ApiResponse.ok(service.update(uid(jwt), id, r));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(uid(jwt), id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{id}/history")
    public ApiResponse<List<HistoryView>> history(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ApiResponse.ok(service.history(uid(jwt), id));
    }
}
