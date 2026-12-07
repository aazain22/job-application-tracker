package com.jobtracker.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.hibernate.validator.constraints.URL;

/** Body for POST and PUT /api/applications. Same rules as the frontend form. */
public record ApplicationRequest(
        @NotBlank(message = "Company is required")
        @Size(max = 100, message = "Company must be at most 100 characters")
        String company,

        @NotBlank(message = "Role is required")
        @Size(max = 100, message = "Role must be at most 100 characters")
        String role,

        @NotNull(message = "Status is required")
        ApplicationStatus status,

        @NotNull(message = "Applied date is required")
        LocalDate appliedDate,

        @Size(max = 100, message = "Location must be at most 100 characters")
        String location,

        @URL(message = "Enter a valid URL")
        @Size(max = 500, message = "URL must be at most 500 characters")
        String jobUrl,

        @Size(max = 1000, message = "Notes must be at most 1000 characters")
        String notes) {
}
