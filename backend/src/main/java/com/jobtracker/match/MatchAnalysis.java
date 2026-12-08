package com.jobtracker.match;

import java.util.List;

/**
 * What the AI model returns for one job, as structured JSON. Spring AI turns this record into a JSON schema, and the
 * model is forced to answer in exactly this shape.
 *
 * @param requirements the job's most important requirements, each marked as shown in the profile or not
 * @param summary      2-3 short points about the role
 * @param advice       one sentence of advice for the candidate
 */
public record MatchAnalysis(List<Requirement> requirements, List<String> summary, String advice) {

    public record Requirement(String skill, boolean candidateHas) {
    }
}
