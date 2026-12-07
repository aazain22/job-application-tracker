package com.jobtracker.jobs;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/jobs?market=REMOTE&q=java&page=1: job openings from job site APIs (logged-in users only). */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobSearchService jobSearchService;

    public JobController(JobSearchService jobSearchService) {
        this.jobSearchService = jobSearchService;
    }

    @GetMapping
    public JobSearchPage search(
            @RequestParam(defaultValue = "REMOTE") JobMarket market,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page) {
        return jobSearchService.search(market, q, page);
    }
}
