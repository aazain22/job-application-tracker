package com.jobtracker.match;

import com.jobtracker.jobs.JobPosting;

/**
 * Compares a job with a candidate's profile using an AI model. The rest of the app only knows this interface, so the
 * model behind it (a local Ollama model today, Claude later) can change without touching anything else.
 */
public interface JobMatcher {

    /** False when no AI provider is configured on this server. */
    boolean isAvailable();

    /** The model's name, shown next to results, e.g. "qwen3.5:4b". */
    String modelName();

    /** @throws RuntimeException when the model can't be reached or returns an unusable answer */
    MatchAnalysis analyze(String profile, JobPosting job);
}
