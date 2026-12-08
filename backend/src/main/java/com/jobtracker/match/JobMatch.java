package com.jobtracker.match;

import com.jobtracker.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.hibernate.annotations.CreationTimestamp;

/**
 * A saved AI analysis of one job for one user. Saved so that analyzing the same job again is instant and free,
 * until the user changes their profile (profileHash changes, so a new analysis is made).
 */
@Entity
@Table(name = "job_matches",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "job_id", "profile_hash"}))
public class JobMatch {

    private static final String SEPARATOR = "\n"; // list fields are stored as one line per item

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User owner;

    @Column(name = "job_id", nullable = false, length = 500)
    private String jobId;

    @Column(name = "profile_hash", nullable = false, length = 64)
    private String profileHash;

    @Column(nullable = false)
    private int score;

    @Column(length = 1000)
    private String matchingSkills;

    @Column(length = 1000)
    private String missingSkills;

    @Column(length = 1500)
    private String summary;

    @Column(length = 500)
    private String advice;

    @Column(nullable = false, length = 100)
    private String model;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected JobMatch() {
        // required by JPA
    }

    public JobMatch(User owner, String jobId, String profileHash, int score, List<String> matchingSkills,
                    List<String> missingSkills, List<String> summary, String advice, String model) {
        this.owner = owner;
        this.jobId = jobId;
        this.profileHash = profileHash;
        this.score = score;
        this.matchingSkills = join(matchingSkills, 1000);
        this.missingSkills = join(missingSkills, 1000);
        this.summary = join(summary, 1500);
        this.advice = advice == null ? null : truncate(advice, 500);
        this.model = truncate(model, 100);
    }

    private static String join(List<String> items, int maxLength) {
        return truncate(String.join(SEPARATOR, items), maxLength);
    }

    private static String truncate(String text, int maxLength) {
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private static List<String> split(String text) {
        return text == null || text.isEmpty() ? List.of() : Arrays.asList(text.split(SEPARATOR));
    }

    public Long getId() { return id; }
    public String getJobId() { return jobId; }
    public int getScore() { return score; }
    public List<String> getMatchingSkills() { return split(matchingSkills); }
    public List<String> getMissingSkills() { return split(missingSkills); }
    public List<String> getSummary() { return split(summary); }
    public String getAdvice() { return advice; }
    public String getModel() { return model; }
    public Instant getCreatedAt() { return createdAt; }
}
