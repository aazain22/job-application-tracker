package com.jobtracker.application;

import java.time.LocalDate;

/** What the API returns. Matches the JobApplication type in the frontend. */
public record ApplicationResponse(
        Long id,
        String company,
        String role,
        ApplicationStatus status,
        LocalDate appliedDate,
        String location,
        String jobUrl,
        String notes) {

    public static ApplicationResponse from(JobApplication a) {
        return new ApplicationResponse(
                a.getId(), a.getCompany(), a.getRole(), a.getStatus(),
                a.getAppliedDate(), a.getLocation(), a.getJobUrl(), a.getNotes());
    }
}
