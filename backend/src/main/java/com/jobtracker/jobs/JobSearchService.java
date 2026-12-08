package com.jobtracker.jobs;

import com.jobtracker.common.JobSearchUnavailableException;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Searches the job site for a market and keeps each result page in memory for a while, so repeated searches are
 * fast and we stay well inside the job sites' free rate limits.
 */
@Service
public class JobSearchService {

    static final int MAX_PAGE = 25;
    static final int MAX_QUERY_LENGTH = 100;
    private static final int MAX_CACHED_PAGES = 500;
    private static final int MAX_REMEMBERED_JOBS = 5000;
    /** How long a job can still be analyzed after it was shown in search results. */
    private static final Duration JOB_MEMORY = Duration.ofHours(6);

    private static final Logger log = LoggerFactory.getLogger(JobSearchService.class);

    private final Map<JobMarket, JobSource> sources = new EnumMap<>(JobMarket.class);
    private final Duration cacheTtl;
    private final Map<String, CachedPage> cache = new ConcurrentHashMap<>();
    private final Map<String, RememberedJob> recentJobs = new ConcurrentHashMap<>();

    public JobSearchService(List<JobSource> sources, @Value("${app.jobs.cache-ttl:1h}") Duration cacheTtl) {
        sources.forEach(source -> this.sources.put(source.market(), source));
        this.cacheTtl = cacheTtl;
    }

    public JobSearchPage search(JobMarket market, String rawQuery, int rawPage) {
        String query = normalizeQuery(rawQuery);
        int page = Math.clamp(rawPage, 1, MAX_PAGE);

        JobSource source = sources.get(market);
        if (source == null || !source.isConfigured()) {
            throw new JobSearchUnavailableException(market.label() + " job search isn't set up on this server yet.");
        }

        String key = market + "|" + (query == null ? "" : query.toLowerCase(Locale.ROOT)) + "|" + page;
        CachedPage cached = cache.get(key);
        if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
            return cached.page();
        }

        JobSearchPage result;
        try {
            result = source.search(query, page);
        } catch (RestClientException e) {
            // Log only the status or error type: some messages contain the request URL, which can hold an API key.
            String reason = e instanceof RestClientResponseException response
                    ? "HTTP " + response.getStatusCode().value()
                    : e.getClass().getSimpleName();
            log.warn("Job search failed for {} (query '{}', page {}): {}", market, query, page, reason);
            throw new JobSearchUnavailableException("Job search is unavailable right now. Try again in a few minutes.");
        }

        if (cache.size() >= MAX_CACHED_PAGES) {
            cache.clear(); // simple size limit; the cache only exists to save repeat calls
        }
        cache.put(key, new CachedPage(result, Instant.now().plus(cacheTtl)));
        remember(result.jobs());
        return result;
    }

    /**
     * A job from recent search results, looked up by id. AI matching uses this so the job text always comes from
     * the job site, never from the browser. Empty when the job hasn't been shown recently (or the server restarted).
     */
    public Optional<JobPosting> findJob(String id) {
        RememberedJob remembered = id == null ? null : recentJobs.get(id);
        if (remembered == null || remembered.expiresAt().isBefore(Instant.now())) {
            return Optional.empty();
        }
        return Optional.of(remembered.job());
    }

    private void remember(List<JobPosting> jobs) {
        if (recentJobs.size() + jobs.size() > MAX_REMEMBERED_JOBS) {
            recentJobs.values().removeIf(r -> r.expiresAt().isBefore(Instant.now()));
            if (recentJobs.size() + jobs.size() > MAX_REMEMBERED_JOBS) {
                recentJobs.clear();
            }
        }
        Instant expiresAt = Instant.now().plus(JOB_MEMORY);
        jobs.forEach(job -> recentJobs.put(job.id(), new RememberedJob(job, expiresAt)));
    }

    /** Trims and shortens the search words. Blank means "no keywords" (newest jobs). */
    static String normalizeQuery(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String trimmed = query.trim().replaceAll("\\s+", " ");
        return trimmed.length() > MAX_QUERY_LENGTH ? trimmed.substring(0, MAX_QUERY_LENGTH).trim() : trimmed;
    }

    private record CachedPage(JobSearchPage page, Instant expiresAt) {
    }

    private record RememberedJob(JobPosting job, Instant expiresAt) {
    }
}
