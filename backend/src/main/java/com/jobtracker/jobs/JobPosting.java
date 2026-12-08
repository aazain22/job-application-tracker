package com.jobtracker.jobs;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
 * @param description    longer plain-text description, kept on the server for AI matching (not sent to the browser)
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
        String source,
        @JsonIgnore String description) {

    /** Descriptions are cut to this length: a small local model reads ~1,500 tokens quickly, not 10,000. */
    static final int MAX_DESCRIPTION_LENGTH = 6000;
}
