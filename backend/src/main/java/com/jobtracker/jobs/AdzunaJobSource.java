package com.jobtracker.jobs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Jobs in India from Adzuna (https://developer.adzuna.com). Needs a free app id and key; without them this
 * source is switched off and the India tab says so.
 *
 * <p>Their terms: link to the job with {@code redirect_url} and credit Adzuna.
 */
@Component
class AdzunaJobSource implements JobSource {

    static final String NAME = "Adzuna";
    static final int PAGE_SIZE = 20;

    private final RestClient client;
    private final String appId;
    private final String appKey;

    @Autowired
    AdzunaJobSource(
            @Value("${app.jobs.adzuna.base-url}") String baseUrl,
            @Value("${app.jobs.adzuna.app-id:}") String appId,
            @Value("${app.jobs.adzuna.app-key:}") String appKey) {
        this(RestClient.builder().requestFactory(JobText.requestFactory()), baseUrl, appId, appKey);
    }

    /** Tests pass a builder bound to a mock server. */
    AdzunaJobSource(RestClient.Builder builder, String baseUrl, String appId, String appKey) {
        this.client = builder.baseUrl(baseUrl).build();
        this.appId = appId;
        this.appKey = appKey;
    }

    @Override
    public JobMarket market() {
        return JobMarket.INDIA;
    }

    @Override
    public boolean isConfigured() {
        return appId != null && !appId.isBlank() && appKey != null && !appKey.isBlank();
    }

    @Override
    public JobSearchPage search(String query, int page) {
        Response response = client.get()
                .uri(uri -> uri.path("/v1/api/jobs/in/search/{page}")
                        .queryParam("app_id", appId)
                        .queryParam("app_key", appKey)
                        .queryParam("results_per_page", PAGE_SIZE)
                        // Newest first when browsing; Adzuna's default relevance order when searching.
                        .queryParamIfPresent("sort_by", Optional.ofNullable(query == null ? "date" : null))
                        .queryParamIfPresent("what", Optional.ofNullable(query))
                        .build(page))
                .retrieve()
                .body(Response.class);

        List<Job> jobs = response == null || response.results() == null ? List.of() : response.results();
        boolean hasMore = jobs.size() == PAGE_SIZE
                && (response.count() == null || (long) page * PAGE_SIZE < response.count());
        List<JobPosting> postings = jobs.stream()
                .map(AdzunaJobSource::toPosting)
                .filter(Objects::nonNull)
                .toList();
        return new JobSearchPage(postings, page, hasMore, NAME, "https://www.adzuna.in");
    }

    private static JobPosting toPosting(Job job) {
        String title = JobText.plain(job.title()); // Adzuna wraps matched words in <strong>
        if (job.redirectUrl() == null || title == null) {
            return null;
        }
        String description = JobText.plain(job.description());
        // Adzuna also estimates salaries for jobs that don't list one; only show real ones.
        boolean hasSalary = !"1".equals(job.salaryIsPredicted())
                && (JobText.amount(job.salaryMin()) != null || JobText.amount(job.salaryMax()) != null);
        return new JobPosting(
                job.id(),
                title,
                job.company() != null && job.company().displayName() != null
                        ? job.company().displayName().trim() : "Company not listed",
                null,
                job.location() != null ? job.location().displayName() : "India",
                workMode(title, description),
                employmentType(job.contractTime()),
                hasSalary ? JobText.amount(job.salaryMin()) : null,
                hasSalary ? JobText.amount(job.salaryMax()) : null,
                hasSalary ? "INR" : null,
                hasSalary ? "year" : null,
                parseInstant(job.created()),
                JobText.truncate(description, 280),
                job.redirectUrl(),
                NAME,
                // Adzuna's API only returns a short excerpt of each description, so AI matching sees less here.
                JobText.truncate(description, JobPosting.MAX_DESCRIPTION_LENGTH));
    }

    /** Adzuna has no work-mode field, so it's a best guess from the text. Most listings are on-site. */
    static String workMode(String title, String description) {
        String text = (title + " " + Objects.toString(description, "")).toLowerCase(Locale.ROOT);
        if (text.contains("hybrid")) {
            return "Hybrid";
        }
        if (text.contains("remote") || text.contains("work from home") || text.contains("wfh")) {
            return "Remote";
        }
        return "On-site";
    }

    private static String employmentType(String contractTime) {
        if (contractTime == null) {
            return null;
        }
        return switch (contractTime) {
            case "full_time" -> "Full Time";
            case "part_time" -> "Part Time";
            default -> null;
        };
    }

    private static Instant parseInstant(String value) {
        try {
            return value == null ? null : Instant.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Response(Long count, List<Job> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Job(
            String id,
            String title,
            String description,
            String created,
            @JsonProperty("redirect_url") String redirectUrl,
            Company company,
            Location location,
            @JsonProperty("salary_min") Double salaryMin,
            @JsonProperty("salary_max") Double salaryMax,
            @JsonProperty("salary_is_predicted") String salaryIsPredicted,
            @JsonProperty("contract_time") String contractTime) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Company(@JsonProperty("display_name") String displayName) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Location(@JsonProperty("display_name") String displayName) {
    }
}
