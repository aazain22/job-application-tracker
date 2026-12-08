package com.jobtracker.profile;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobtracker.TestAuth;
import com.jobtracker.application.JobApplicationRepository;
import com.jobtracker.match.JobMatchRepository;
import com.jobtracker.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Real context with the default settings, so AI matching is off (spring.ai.model.chat=none). */
@SpringBootTest
@AutoConfigureMockMvc
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobMatchRepository matches;

    @Autowired
    private JobApplicationRepository applications;

    @Autowired
    private UserRepository users;

    private String auth;

    @BeforeEach
    void setUp() throws Exception {
        matches.deleteAll();
        applications.deleteAll();
        users.deleteAll();
        auth = TestAuth.registerAndGetBearer(mockMvc, "profile@example.com");
    }

    private ResultActions putSkills(String json) throws Exception {
        return mockMvc.perform(put("/api/profile").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void newUserHasNoSkillsAndAiIsOffByDefault() throws Exception {
        mockMvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("profile@example.com"))
                .andExpect(jsonPath("$.skills").isEmpty())
                .andExpect(jsonPath("$.aiMatching").value(false))
                .andExpect(jsonPath("$.aiModel").isEmpty());
    }

    @Test
    void savesTrimmedSkills() throws Exception {
        putSkills("{\"skills\": \"  Java, Spring Boot  \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills").value("Java, Spring Boot"));

        mockMvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(jsonPath("$.skills").value("Java, Spring Boot"));
    }

    @Test
    void blankSkillsAreCleared() throws Exception {
        putSkills("{\"skills\": \"Java\"}").andExpect(status().isOk());

        putSkills("{\"skills\": \"   \"}").andExpect(status().isOk()).andExpect(jsonPath("$.skills").isEmpty());
    }

    @Test
    void rejectsTooLongSkills() throws Exception {
        putSkills("{\"skills\": \"" + "x".repeat(2001) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.skills").value("Skills must be at most 2000 characters"));
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
    }
}
