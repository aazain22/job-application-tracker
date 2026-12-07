package com.jobtracker.application;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.jobtracker.TestAuth;
import com.jobtracker.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Integration tests: real Spring context + in-memory H2 database, HTTP calls through MockMvc. */
@SpringBootTest
@AutoConfigureMockMvc
class JobApplicationControllerTest {

    private static final String VALID_BODY = """
            {
              "company": "  Google  ",
              "role": "Software Engineer",
              "status": "APPLIED",
              "appliedDate": "2026-11-20",
              "location": "Bangalore",
              "jobUrl": "https://careers.google.com/jobs/123",
              "notes": ""
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobApplicationRepository applications;

    @Autowired
    private UserRepository users;

    private String auth; // "Bearer <token>" for the user created before each test

    @BeforeEach
    void setUp() throws Exception {
        applications.deleteAll();
        users.deleteAll();
        auth = TestAuth.registerAndGetBearer(mockMvc, "alice@example.com");
    }

    private long createApplication(String bearer) throws Exception {
        String json = mockMvc.perform(post("/api/applications")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    @Test
    void createReturns201AndTrimsAndCleansFields() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.company").value("Google"))
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.appliedDate").value("2026-11-20"))
                .andExpect(jsonPath("$.notes").doesNotExist());
    }

    @Test
    void listReturnsNewestFirst() throws Exception {
        createApplication(auth);
        mockMvc.perform(post("/api/applications")
                        .header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("2026-11-20", "2026-12-01").replace("Google", "Microsoft")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].company").value("Microsoft"))
                .andExpect(jsonPath("$[1].company").value("Google"));
    }

    @Test
    void createWithInvalidBodyReturns400WithFieldErrors() throws Exception {
        String invalid = """
                { "company": "", "role": "Dev", "status": "APPLIED", "jobUrl": "not a url" }
                """;
        mockMvc.perform(post("/api/applications")
                        .header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.company").value("Company is required"))
                .andExpect(jsonPath("$.errors.appliedDate").value("Applied date is required"))
                .andExpect(jsonPath("$.errors.jobUrl").value("Enter a valid URL"));
    }

    @Test
    void createWithUnknownStatusReturns400() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("APPLIED", "HIRED")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Test
    void updateChangesFields() throws Exception {
        long id = createApplication(auth);

        mockMvc.perform(put("/api/applications/" + id)
                        .header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("APPLIED", "INTERVIEW")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("INTERVIEW"));

        mockMvc.perform(get("/api/applications/" + id).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(jsonPath("$.status").value("INTERVIEW"));
    }

    @Test
    void deleteRemovesApplication() throws Exception {
        long id = createApplication(auth);

        mockMvc.perform(delete("/api/applications/" + id).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/applications/" + id).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingApplicationReturns404() throws Exception {
        mockMvc.perform(get("/api/applications/999999").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Application 999999 not found"));
    }

    // ---- Security ----

    @Test
    void requestsWithoutTokenReturn401() throws Exception {
        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Content-Type", "application/problem+json;charset=UTF-8"))
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void requestsWithInvalidTokenReturn401() throws Exception {
        mockMvc.perform(get("/api/applications").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usersCannotSeeOrChangeEachOthersApplications() throws Exception {
        long aliceAppId = createApplication(auth);
        String bob = TestAuth.registerAndGetBearer(mockMvc, "bob@example.com");

        mockMvc.perform(get("/api/applications").header(HttpHeaders.AUTHORIZATION, bob))
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/applications/" + aliceAppId).header(HttpHeaders.AUTHORIZATION, bob))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/applications/" + aliceAppId)
                        .header(HttpHeaders.AUTHORIZATION, bob)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/applications/" + aliceAppId).header(HttpHeaders.AUTHORIZATION, bob))
                .andExpect(status().isNotFound());

        // Alice's application is untouched.
        mockMvc.perform(get("/api/applications/" + aliceAppId).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company").value("Google"));
    }

    // ---- CORS ----

    @Test
    void corsAllowsTheFrontendOrigin() throws Exception {
        mockMvc.perform(options("/api/applications")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void corsRejectsUnknownOrigin() throws Exception {
        mockMvc.perform(options("/api/applications")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
