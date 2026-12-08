package com.jobtracker.match;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobtracker.TestAuth;
import com.jobtracker.application.JobApplicationRepository;
import com.jobtracker.jobs.JobPosting;
import com.jobtracker.jobs.JobSearchService;
import com.jobtracker.user.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** POST /api/jobs/match with the AI model and job search replaced by mocks. Daily limit lowered to 2 for the test. */
@SpringBootTest(properties = "app.ai.daily-limit=2")
@AutoConfigureMockMvc
class JobMatchControllerTest {

    private static final MatchAnalysis ANALYSIS = new MatchAnalysis(List.of(
            new MatchAnalysis.Requirement("Java", true),
            new MatchAnalysis.Requirement("Spring Boot", true),
            new MatchAnalysis.Requirement("PostgreSQL", true),
            new MatchAnalysis.Requirement("Kafka", false),
            new MatchAnalysis.Requirement("3+ years of experience", false)),
            List.of("Builds payment APIs.", "Works with a small team."),
            "Apply, and mention your deployed project.");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobMatchRepository matches;

    @Autowired
    private JobApplicationRepository applications;

    @Autowired
    private UserRepository users;

    @MockitoBean
    private JobMatcher matcher;

    @MockitoBean
    private JobSearchService jobSearch;

    private String auth;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        auth = TestAuth.registerAndGetBearer(mockMvc, "match@example.com");
        when(matcher.isAvailable()).thenReturn(true);
        when(matcher.modelName()).thenReturn("test-model");
        when(matcher.analyze(anyString(), any())).thenReturn(ANALYSIS);
        when(jobSearch.findJob(anyString())).thenReturn(Optional.empty());
        for (String id : List.of("job-1", "job-2", "job-3")) {
            when(jobSearch.findJob(id)).thenReturn(Optional.of(job(id)));
        }
    }

    @AfterEach
    void cleanDatabase() {
        // job_matches rows point at users, so they go first (other test classes delete all users).
        matches.deleteAll();
        applications.deleteAll();
        users.deleteAll();
    }

    private static JobPosting job(String id) {
        return new JobPosting(id, "Backend Engineer", "Acme", null, "India", "Remote", "Full Time", null, null,
                null, null, null, "Summary", "https://example.test/" + id, "Himalayas", "Full description");
    }

    private void saveSkills(String skills) throws Exception {
        mockMvc.perform(put("/api/profile").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skills\": \"" + skills + "\"}"))
                .andExpect(status().isOk());
    }

    private ResultActions analyze(String jobId) throws Exception {
        return mockMvc.perform(post("/api/jobs/match").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"jobId\": \"" + jobId + "\"}"));
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(post("/api/jobs/match").contentType(MediaType.APPLICATION_JSON).content("{\"jobId\": \"job-1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void analyzesJobAndWorksOutScoreFromRequirements() throws Exception {
        saveSkills("Java, Spring Boot, PostgreSQL");

        analyze("job-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value("job-1"))
                .andExpect(jsonPath("$.score").value(60)) // 3 of 5 requirements met
                .andExpect(jsonPath("$.verdict").value("Good fit"))
                .andExpect(jsonPath("$.matchingSkills").value(org.hamcrest.Matchers.contains("Java", "Spring Boot", "PostgreSQL")))
                .andExpect(jsonPath("$.missingSkills").value(org.hamcrest.Matchers.contains("Kafka", "3+ years of experience")))
                .andExpect(jsonPath("$.summary.length()").value(2))
                .andExpect(jsonPath("$.advice").value("Apply, and mention your deployed project."))
                .andExpect(jsonPath("$.model").value("test-model"))
                .andExpect(jsonPath("$.analyzedAt").exists());

        verify(matcher).analyze(eq("Java, Spring Boot, PostgreSQL"), eq(job("job-1")));
    }

    @Test
    void sameJobAndProfileIsServedFromDatabase() throws Exception {
        saveSkills("Java");

        analyze("job-1").andExpect(status().isOk());
        analyze("job-1").andExpect(status().isOk()).andExpect(jsonPath("$.score").value(60));

        verify(matcher, times(1)).analyze(anyString(), any());
    }

    @Test
    void changedProfileGetsANewAnalysis() throws Exception {
        saveSkills("Java");
        analyze("job-1").andExpect(status().isOk());

        saveSkills("Java and Kafka");
        analyze("job-1").andExpect(status().isOk());

        verify(matcher, times(2)).analyze(anyString(), any());
    }

    @Test
    void stopsAtTheDailyLimit() throws Exception {
        saveSkills("Java");

        analyze("job-1").andExpect(status().isOk());
        analyze("job-2").andExpect(status().isOk());
        analyze("job-1").andExpect(status().isOk()); // already analyzed: doesn't count
        analyze("job-3")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value("You've used today's 2 AI analyses. Try again tomorrow."));
    }

    @Test
    void needsSkillsInProfile() throws Exception {
        analyze("job-1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Profile incomplete"));
        verify(matcher, times(0)).analyze(anyString(), any());
    }

    @Test
    void unknownJobIsNotFound() throws Exception {
        saveSkills("Java");

        analyze("job-from-the-browser")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(
                        "This job is no longer in recent search results. Search again, then analyze it."));
    }

    @Test
    void aiOffIsServiceUnavailable() throws Exception {
        when(matcher.isAvailable()).thenReturn(false);
        saveSkills("Java");

        analyze("job-1")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("AI matching isn't set up on this server."));
    }

    @Test
    void modelFailureIsServiceUnavailableAndNotSaved() throws Exception {
        when(matcher.analyze(anyString(), any())).thenThrow(new IllegalStateException("bad JSON"));
        saveSkills("Java");

        analyze("job-1")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("The AI model didn't give a usable answer. Try again in a moment."));
        org.assertj.core.api.Assertions.assertThat(matches.count()).isZero();
    }

    @Test
    void blankJobIdIsBadRequest() throws Exception {
        analyze("  ").andExpect(status().isBadRequest());
        verifyNoInteractions(jobSearch);
    }
}
