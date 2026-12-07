package com.jobtracker.jobs;

import java.util.List;

/**
 * One page of search results.
 *
 * @param source    name of the job site the results came from (must be credited in the UI)
 * @param sourceUrl link to that job site
 */
public record JobSearchPage(List<JobPosting> jobs, int page, boolean hasMore, String source, String sourceUrl) {
}
