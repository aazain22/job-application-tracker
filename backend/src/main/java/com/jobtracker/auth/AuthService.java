package com.jobtracker.auth;

import com.jobtracker.auth.AuthDtos.AuthResponse;
import com.jobtracker.auth.AuthDtos.LoginRequest;
import com.jobtracker.auth.AuthDtos.RegisterRequest;
import com.jobtracker.auth.AuthDtos.UserResponse;
import com.jobtracker.common.EmailAlreadyUsedException;
import com.jobtracker.common.InvalidCredentialsException;
import com.jobtracker.common.ResourceNotFoundException;
import com.jobtracker.user.User;
import com.jobtracker.user.UserRepository;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()));
        try {
            user = users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyUsedException(); // two sign-ups with the same email at the same moment
        }
        return new AuthResponse(tokenService.createToken(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                // Same message for "no such email" and "wrong password", so attackers can't
                // find out which emails are registered.
                .orElseThrow(InvalidCredentialsException::new);
        return new AuthResponse(tokenService.createToken(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return users.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
