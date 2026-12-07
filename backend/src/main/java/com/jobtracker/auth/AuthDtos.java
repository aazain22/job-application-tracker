package com.jobtracker.auth;

import com.jobtracker.user.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request/response bodies for /api/auth. Match the types in frontend/src/types/auth.ts. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Name is required")
            @Size(min = 2, max = 50, message = "Name must be 2-50 characters")
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email")
            @Size(max = 255)
            String email,

            // BCrypt only uses the first 72 bytes of a password.
            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
            String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record UserResponse(Long id, String name, String email) {
        public static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getName(), user.getEmail());
        }
    }

    public record AuthResponse(String token, UserResponse user) {
    }
}
