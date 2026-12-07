package com.jobtracker.jobs;

import java.time.Instant;

/**
 * One job opening, in the same shape whatever site it came from.
 *
 * @param id             unique id from the source site
 * @param location       where the job is, or where candidates may live for remote jobs
 * @param workMode       "Remote", "Hybrid" or "On-site"
 * @param salaryPeriod   "year", "month", "week", "day" or "hour"; null when there is no salary
 * @param summary        short plain-text description
 * @param applyUrl       the job's page on the source site, which links to the company's application
 * @param source         name of the site the job came from, shown as "via ..."
 */
public record JobPosting(
        String id,
        String title,
        String company,
        String companyLogo,
        String location,
        String workMode,
        String employmentType,
        Long salaryMin,
        Long salaryMax,
        String salaryCurrency,
        String salaryPeriod,
        Instant postedAt,
        String summary,
        String applyUrl,
        String source) {
}
