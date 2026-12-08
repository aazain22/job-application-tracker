package com.jobtracker.profile;

import com.jobtracker.common.ResourceNotFoundException;
import com.jobtracker.match.JobMatchService;
import com.jobtracker.user.User;
import com.jobtracker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET/PUT /api/profile: the logged-in user's skills, used by AI job matching. */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserRepository users;
    private final JobMatchService jobMatchService;

    public ProfileController(UserRepository users, JobMatchService jobMatchService) {
        this.users = users;
        this.jobMatchService = jobMatchService;
    }

    /**
     * @param aiMatching whether this server has an AI model set up (the frontend hides "Analyze match" if not)
     * @param aiModel    the model's name, or null when AI matching is off
     */
    public record ProfileResponse(String name, String email, String skills, boolean aiMatching, String aiModel) {
    }

    public record ProfileRequest(
            @Size(max = User.MAX_SKILLS_LENGTH, message = "Skills must be at most " + User.MAX_SKILLS_LENGTH + " characters")
            String skills) {
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ProfileResponse get(@AuthenticationPrincipal Jwt jwt) {
        return toResponse(currentUser(jwt));
    }

    @PutMapping
    @Transactional
    public ProfileResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileRequest request) {
        User user = currentUser(jwt);
        user.setSkills(request.skills()); // saved when the transaction commits
        return toResponse(user);
    }

    private User currentUser(Jwt jwt) {
        return users.findById(Long.valueOf(jwt.getSubject()))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private ProfileResponse toResponse(User user) {
        boolean ai = jobMatchService.isAvailable();
        return new ProfileResponse(user.getName(), user.getEmail(), user.getSkills(), ai,
                ai ? jobMatchService.modelName() : null);
    }
}
