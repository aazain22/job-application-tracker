package com.jobtracker;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Test helper: signs up a user through the real API and returns the "Bearer ..." header value. */
public final class TestAuth {

    private TestAuth() {
    }

    public static String registerAndGetBearer(MockMvc mockMvc, String email) throws Exception {
        String body = """
                { "name": "Test User", "email": "%s", "password": "password123" }
                """.formatted(email);
        String json = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }
}
