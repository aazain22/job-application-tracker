package com.jobtracker.application;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every query filters by owner, so one user can never read or change another user's data. */
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findAllByOwnerIdOrderByAppliedDateDescIdDesc(Long ownerId);

    Optional<JobApplication> findByIdAndOwnerId(Long id, Long ownerId);

    /** Used to reset the demo account's data. Must run inside a transaction. */
    void deleteAllByOwnerId(Long ownerId);
}
