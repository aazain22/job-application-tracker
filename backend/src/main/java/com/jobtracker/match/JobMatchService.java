package com.jobtracker.match;

import com.jobtracker.common.AiUnavailableException;
import com.jobtracker.common.DailyLimitExceededException;
import com.jobtracker.common.ProfileIncompleteException;
import com.jobtracker.common.ResourceNotFoundException;
import com.jobtracker.jobs.JobPosting;
import com.jobtracker.jobs.JobSearchService;
import com.jobtracker.user.User;
import com.jobtracker.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * "Analyze match" for one job: checks, then asks the AI model, then saves the result.
 *
 * <p>Not one big transaction on purpose: a local model can take a minute or two, and a database transaction
 * shouldn't stay open that long. Each repository call runs in its own short transaction.
 */
@Service
public class JobMatchService {

    private static final Logger log = LoggerFactory.getLogger(JobMatchService.class);

    private final JobMatcher matcher;
    private final JobSearchService jobSearch;
    private final JobMatchRepository matches;
    private final UserRepository users;
    private final int dailyLimit;

    public JobMatchService(JobMatcher matcher, JobSearchService jobSearch, JobMatchRepository matches,
                           UserRepository users, @Value("${app.ai.daily-limit:20}") int dailyLimit) {
        this.matcher = matcher;
        this.jobSearch = jobSearch;
        this.matches = matches;
        this.users = users;
        this.dailyLimit = dailyLimit;
    }

    public boolean isAvailable() {
        return matcher.isAvailable();
    }

    public String modelName() {
        return matcher.modelName();
    }

    public JobMatchResponse match(Long userId, String jobId) {
        if (!matcher.isAvailable()) {
            throw new AiUnavailableException("AI matching isn't set up on this server.");
        }
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getSkills() == null) {
            throw new ProfileIncompleteException("Add your skills on the Profile page first.");
        }
        // The job text comes from our own search results, never from the request, so this endpoint can't be used
        // to send arbitrary text to the AI model.
        JobPosting job = jobSearch.findJob(jobId).orElseThrow(() -> new ResourceNotFoundException(
                "This job is no longer in recent search results. Search again, then analyze it."));

        String profileHash = sha256(user.getSkills());
        var saved = matches.findByOwnerIdAndJobIdAndProfileHash(userId, jobId, profileHash);
        if (saved.isPresent()) {
            return JobMatchResponse.from(saved.get()); // already analyzed with this profile: free and instant
        }

        Instant startOfToday = Instant.now().truncatedTo(ChronoUnit.DAYS); // UTC
        if (matches.countByOwnerIdAndCreatedAtAfter(userId, startOfToday) >= dailyLimit) {
            throw new DailyLimitExceededException(
                    "You've used today's " + dailyLimit + " AI analyses. Try again tomorrow.");
        }

        MatchAnalysis analysis;
        long started = System.currentTimeMillis();
        try {
            analysis = matcher.analyze(user.getSkills(), job);
        } catch (RuntimeException e) {
            log.warn("AI match failed for job {} with {}: {}", jobId, matcher.modelName(), e.toString());
            throw new AiUnavailableException("The AI model didn't give a usable answer. Try again in a moment.");
        }
        log.info("AI match for job {} took {} ms ({})", jobId, System.currentTimeMillis() - started, matcher.modelName());

        List<String> matching = analysis.requirements().stream()
                .filter(MatchAnalysis.Requirement::candidateHas).map(MatchAnalysis.Requirement::skill).toList();
        List<String> missing = analysis.requirements().stream()
                .filter(r -> !r.candidateHas()).map(MatchAnalysis.Requirement::skill).toList();

        JobMatch match = new JobMatch(users.getReferenceById(userId), jobId, profileHash,
                score(matching.size(), analysis.requirements().size()),
                matching, missing, analysis.summary(), analysis.advice(), matcher.modelName());
        try {
            return JobMatchResponse.from(matches.save(match));
        } catch (DataIntegrityViolationException e) {
            // Two clicks at once both ran the analysis: keep the one that was saved first.
            return matches.findByOwnerIdAndJobIdAndProfileHash(userId, jobId, profileHash)
                    .map(JobMatchResponse::from)
                    .orElseThrow(() -> e);
        }
    }

    /**
     * The score is worked out here, not by the model: the share of the job's key requirements the profile meets.
     * Small models give inconsistent numbers, but they're good at the yes/no checks this is built from.
     */
    static int score(int met, int total) {
        return total == 0 ? 0 : Math.round(100f * met / total);
    }

    static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every Java runtime has SHA-256
        }
    }
}
