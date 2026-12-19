package com.careerradar.job;

import com.careerradar.common.ApiResponse;
import com.careerradar.job.JobDtos.Detail;
import com.careerradar.job.JobDtos.ManualRequest;
import com.careerradar.job.JobDtos.SearchParams;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobs;

    JobController(JobService jobs) {
        this.jobs = jobs;
    }

    @GetMapping
    ApiResponse<JobService.Page> search(@AuthenticationPrincipal Jwt jwt, SearchParams params,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(jobs.search(userId(jwt), params, Math.max(page, 0), Math.clamp(size, 1, 100)));
    }

    @GetMapping("/{id}")
    ApiResponse<Detail> detail(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ApiResponse.ok(jobs.detail(userId(jwt), id));
    }

    @PostMapping("/manual")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<Detail> createManual(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ManualRequest req) {
        return ApiResponse.ok(jobs.createManual(userId(jwt), req));
    }

    @PutMapping("/manual/{id}")
    ApiResponse<Detail> updateManual(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                     @Valid @RequestBody ManualRequest req) {
        return ApiResponse.ok(jobs.updateManual(userId(jwt), id, req));
    }

    @DeleteMapping("/manual/{id}")
    ApiResponse<Void> deleteManual(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        jobs.deleteManual(userId(jwt), id);
        return ApiResponse.ok(null);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
