package com.jobtracker.jobs;

/** A job site API that can be searched. Add a new site by adding another implementation. */
public interface JobSource {

    JobMarket market();

    /** False when the site needs API keys that this server doesn't have. */
    boolean isConfigured();

    /**
     * @param query keywords, or null for the newest jobs
     * @param page  1-based page number
     * @throws org.springframework.web.client.RestClientException when the site can't be reached or returns an error
     */
    JobSearchPage search(String query, int page);
}
