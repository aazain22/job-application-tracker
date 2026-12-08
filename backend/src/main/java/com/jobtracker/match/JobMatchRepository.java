package com.jobtracker.match;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobMatchRepository extends JpaRepository<JobMatch, Long> {

    Optional<JobMatch> findByOwnerIdAndJobIdAndProfileHash(Long ownerId, String jobId, String profileHash);

    /** New analyses since a moment in time, for the daily limit. */
    long countByOwnerIdAndCreatedAtAfter(Long ownerId, Instant since);
}
