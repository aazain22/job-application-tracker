package com.jobtracker.application;

import com.jobtracker.common.ResourceNotFoundException;
import com.jobtracker.user.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class JobApplicationService {

    private final JobApplicationRepository repository;
    private final UserRepository users;

    public JobApplicationService(JobApplicationRepository repository, UserRepository users) {
        this.repository = repository;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long userId) {
        return repository.findAllByOwnerIdOrderByAppliedDateDescIdDesc(userId).stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long userId, Long id) {
        return ApplicationResponse.from(getOwnedOrThrow(userId, id));
    }

    public ApplicationResponse create(Long userId, ApplicationRequest request) {
        // getReferenceById avoids an extra SELECT; the token already proved the user exists.
        JobApplication application = new JobApplication(users.getReferenceById(userId), request);
        return ApplicationResponse.from(repository.save(application));
    }

    public ApplicationResponse update(Long userId, Long id, ApplicationRequest request) {
        JobApplication application = getOwnedOrThrow(userId, id);
        application.update(request);
        return ApplicationResponse.from(repository.saveAndFlush(application));
    }

    public void delete(Long userId, Long id) {
        repository.delete(getOwnedOrThrow(userId, id));
    }

    /** Another user's application gives 404, not 403, so its existence is not revealed. */
    private JobApplication getOwnedOrThrow(Long userId, Long id) {
        return repository.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application " + id + " not found"));
    }
}
