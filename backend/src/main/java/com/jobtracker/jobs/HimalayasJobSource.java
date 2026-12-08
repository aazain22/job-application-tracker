package com.jobtracker.jobs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Remote jobs from Himalayas (https://himalayas.app/docs/remote-jobs-api). Free, no key needed.
 *
 * <p>Their terms: Apply buttons must use the job's Himalayas link, and Himalayas must be credited.
 */
@Component
class HimalayasJobSource implements JobSource {

    static final String NAME = "Himalayas";
    static final int PAGE_SIZE = 20; // fixed by the API

    private final RestClient client;

    @Autowired
    HimalayasJobSource(
            @Value("${app.jobs.himalayas.base-url}") String baseUrl,
            @Value("${app.jobs.himalayas.api-key:}") String apiKey) {
        this(RestClient.builder().requestFactory(JobText.requestFactory()), baseUrl, apiKey);
    }

    /** Tests pass a builder bound to a mock server. */
    HimalayasJobSource(RestClient.Builder builder, String baseUrl, String apiKey) {
        builder.baseUrl(baseUrl);
        if (apiKey != null && !apiKey.isBlank()) { // optional: a free key gives higher rate limits
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
        }
        this.client = builder.build();
    }

    @Override
    public JobMarket market() {
        return JobMarket.REMOTE;
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public JobSearchPage search(String query, int page) {
        Response response = client.get()
                .uri(uri -> uri.path("/jobs/api/search")
                        .queryParam("country", "IN") // jobs open to candidates in India, incl. worldwide ones
                        // Keywords match anywhere in the description, so "newest first" would put loose
                        // matches on top: sort by relevance when searching, by date when browsing.
                        .queryParam("sort", query == null ? "recent" : "relevant")
                        .queryParam("page", page)
                        .queryParamIfPresent("q", Optional.ofNullable(query))
                        .build())
                .retrieve()
                .body(Response.class);

        List<Job> jobs = response == null || response.jobs() == null ? List.of() : response.jobs();
        boolean hasMore = jobs.size() == PAGE_SIZE
                && (response.totalCount() == null || (long) page * PAGE_SIZE < response.totalCount());
        List<JobPosting> postings = jobs.stream()
                .map(HimalayasJobSource::toPosting)
                .filter(Objects::nonNull)
                .toList();
        return new JobSearchPage(postings, page, hasMore, NAME, "https://himalayas.app");
    }

    private static JobPosting toPosting(Job job) {
        if (job.applicationLink() == null || job.title() == null) {
            return null;
        }
        Long min = JobText.amount(job.minSalary());
        Long max = JobText.amount(job.maxSalary());
        boolean hasSalary = (min != null || max != null) && job.currency() != null;
        return new JobPosting(
                job.guid() != null ? job.guid() : job.applicationLink(),
                job.title().trim(),
                job.companyName() != null ? job.companyName().trim() : "Company not listed",
                job.companyLogo(),
                location(job.locationRestrictions()),
                "Remote",
                job.employmentType(),
                hasSalary ? min : null,
                hasSalary ? max : null,
                hasSalary ? job.currency() : null,
                hasSalary ? period(job.salaryPeriod()) : null,
                job.pubDate() != null ? Instant.ofEpochSecond(job.pubDate()) : null,
                JobText.truncate(JobText.plain(job.excerpt()), 280),
                job.applicationLink(),
                NAME,
                JobText.truncate(JobText.plain(job.description() != null ? job.description() : job.excerpt()),
                        JobPosting.MAX_DESCRIPTION_LENGTH));
    }

    /** Where candidates may live. An empty list means anywhere. */
    static String location(List<String> countries) {
        if (countries == null || countries.isEmpty()) {
            return "Anywhere";
        }
        if (countries.size() <= 3) {
            return String.join(", ", countries);
        }
        return countries.size() + " countries";
    }

    private static String period(String period) {
        if (period == null) {
            return "year";
        }
        return switch (period.toLowerCase()) {
            case "hourly" -> "hour";
            case "daily" -> "day";
            case "weekly" -> "week";
            case "monthly" -> "month";
            default -> "year";
        };
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Response(Long totalCount, List<Job> jobs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Job(
            String guid,
            String title,
            String companyName,
            String companyLogo,
            String employmentType,
            Double minSalary,
            Double maxSalary,
            String currency,
            String salaryPeriod,
            List<String> locationRestrictions,
            Long pubDate,
            String excerpt,
            String description,
            String applicationLink) {
    }
}
