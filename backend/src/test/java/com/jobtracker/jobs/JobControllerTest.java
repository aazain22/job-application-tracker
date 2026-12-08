package com.jobtracker.jobs;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobtracker.TestAuth;
import com.jobtracker.application.JobApplicationRepository;
import com.jobtracker.common.JobSearchUnavailableException;
import com.jobtracker.user.UserRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** The /api/jobs endpoint, with the job search itself replaced by a mock (no real job sites are called). */
@SpringBootTest
@AutoConfigureMockMvc
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobApplicationRepository applications;

    @Autowired
    private UserRepository users;

    @MockitoBean
    private JobSearchService jobSearchService;

    private String auth;

    @BeforeEach
    void setUp() throws Exception {
        applications.deleteAll();
        users.deleteAll();
        auth = TestAuth.registerAndGetBearer(mockMvc, "jobs@example.com");
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(get("/api/jobs")).andExpect(status().isUnauthorized());
        verifyNoInteractions(jobSearchService);
    }

    @Test
    void returnsSearchResults() throws Exception {
        JobPosting job = new JobPosting("g1", "Java Developer", "Acme", null, "India", "Remote", "Full Time",
                1_500_000L, 2_500_000L, "INR", "year", Instant.parse("2026-12-05T08:30:00Z"),
                "Build APIs", "https://himalayas.app/companies/acme/jobs/java-dev", "Himalayas",
                "Full description kept on the server");
        when(jobSearchService.search(JobMarket.REMOTE, "java", 2))
                .thenReturn(new JobSearchPage(List.of(job), 2, true, "Himalayas", "https://himalayas.app"));

        mockMvc.perform(get("/api/jobs").param("market", "REMOTE").param("q", "java").param("page", "2")
                        .header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.hasMore").value(true))
                .andExpect(jsonPath("$.source").value("Himalayas"))
                .andExpect(jsonPath("$.jobs[0].title").value("Java Developer"))
                .andExpect(jsonPath("$.jobs[0].salaryMin").value(1_500_000))
                .andExpect(jsonPath("$.jobs[0].postedAt").value("2026-12-05T08:30:00Z"))
                .andExpect(jsonPath("$.jobs[0].applyUrl").value("https://himalayas.app/companies/acme/jobs/java-dev"))
                .andExpect(jsonPath("$.jobs[0].description").doesNotExist()); // server-side only
    }

    @Test
    void defaultsToRemoteFirstPage() throws Exception {
        when(jobSearchService.search(any(), any(), anyInt()))
                .thenReturn(new JobSearchPage(List.of(), 1, false, "Himalayas", "https://himalayas.app"));

        mockMvc.perform(get("/api/jobs").header(HttpHeaders.AUTHORIZATION, auth)).andExpect(status().isOk());

        verify(jobSearchService).search(JobMarket.REMOTE, null, 1);
    }

    @Test
    void unknownMarketIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/jobs").param("market", "MARS").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value for 'market'"));
    }

    @Test
    void unavailableSearchIs503WithMessage() throws Exception {
        when(jobSearchService.search(any(), any(), anyInt()))
                .thenThrow(new JobSearchUnavailableException("India job search isn't set up on this server yet."));

        mockMvc.perform(get("/api/jobs").param("market", "INDIA").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Job search unavailable"))
                .andExpect(jsonPath("$.detail").value("India job search isn't set up on this server yet."));
    }
}
