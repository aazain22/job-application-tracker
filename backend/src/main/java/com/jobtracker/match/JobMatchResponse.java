package com.jobtracker.match;

import java.time.Instant;
import java.util.List;

/** Response of POST /api/jobs/match. */
public record JobMatchResponse(
        String jobId,
        int score,
        String verdict,
        List<String> matchingSkills,
        List<String> missingSkills,
        List<String> summary,
        String advice,
        String model,
        Instant analyzedAt) {

    static JobMatchResponse from(JobMatch match) {
        return new JobMatchResponse(match.getJobId(), match.getScore(), verdict(match.getScore()),
                match.getMatchingSkills(), match.getMissingSkills(), match.getSummary(), match.getAdvice(),
                match.getModel(), match.getCreatedAt());
    }

    static String verdict(int score) {
        if (score >= 75) {
            return "Strong fit";
        }
        if (score >= 50) {
            return "Good fit";
        }
        if (score >= 25) {
            return "Partial fit";
        }
        return "Weak fit";
    }
}
