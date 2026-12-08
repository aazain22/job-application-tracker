package com.jobtracker.match;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** POST /api/jobs/match { "jobId": "..." }: AI analysis of how well a job fits the logged-in user's profile. */
@RestController
@RequestMapping("/api/jobs/match")
public class JobMatchController {

    private final JobMatchService jobMatchService;

    public JobMatchController(JobMatchService jobMatchService) {
        this.jobMatchService = jobMatchService;
    }

    public record MatchRequest(
            @NotBlank(message = "Job id is required")
            @Size(max = 500, message = "Job id is too long")
            String jobId) {
    }

    @PostMapping
    public JobMatchResponse match(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MatchRequest request) {
        return jobMatchService.match(Long.valueOf(jwt.getSubject()), request.jobId());
    }
}
