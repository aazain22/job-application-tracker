package com.jobtracker.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Talks to a fake Adzuna server, using the response format from Adzuna's API docs. */
class AdzunaJobSourceTest {

    private static final String RESPONSE = """
            {
              "count": 1234,
              "results": [
                {
                  "id": "4901234567",
                  "title": "<strong>Java</strong> Developer",
                  "description": "Hybrid role in our Pune office. Spring Boot &amp; AWS.",
                  "created": "2026-12-05T08:30:00Z",
                  "redirect_url": "https://www.adzuna.in/land/ad/4901234567",
                  "company": { "display_name": "Infosys" },
                  "location": { "display_name": "Pune, Maharashtra" },
                  "salary_min": 800000,
                  "salary_max": 1200000,
                  "salary_is_predicted": "0",
                  "contract_time": "full_time"
                },
                {
                  "id": "4907654321",
                  "title": "QA Engineer",
                  "description": "Join our team in Bengaluru.",
                  "created": "not a date",
                  "redirect_url": "https://www.adzuna.in/land/ad/4907654321",
                  "location": { "display_name": "Bengaluru, Karnataka" },
                  "salary_min": 600000,
                  "salary_max": 600000,
                  "salary_is_predicted": "1"
                }
              ]
            }
            """;

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    @Test
    void searchesIndiaAndMapsJobs() {
        server.expect(requestTo(startsWith("https://adzuna.test/v1/api/jobs/in/search/3?")))
                .andExpect(queryParam("app_id", "my-id"))
                .andExpect(queryParam("app_key", "my-key"))
                .andExpect(queryParam("results_per_page", "20"))
                .andExpect(queryParam("what", "java"))
                .andExpect(request -> assertThat(request.getURI().getQuery()).doesNotContain("sort_by"))
                .andRespond(withSuccess(RESPONSE, MediaType.APPLICATION_JSON));
        AdzunaJobSource source = new AdzunaJobSource(builder, "https://adzuna.test", "my-id", "my-key");

        JobSearchPage page = source.search("java", 3);

        server.verify();
        assertThat(page.source()).isEqualTo("Adzuna");
        assertThat(page.jobs()).hasSize(2);

        JobPosting first = page.jobs().getFirst();
        assertThat(first.id()).isEqualTo("4901234567");
        assertThat(first.title()).isEqualTo("Java Developer"); // <strong> removed
        assertThat(first.company()).isEqualTo("Infosys");
        assertThat(first.location()).isEqualTo("Pune, Maharashtra");
        assertThat(first.workMode()).isEqualTo("Hybrid");
        assertThat(first.employmentType()).isEqualTo("Full Time");
        assertThat(first.salaryMin()).isEqualTo(800_000L);
        assertThat(first.salaryCurrency()).isEqualTo("INR");
        assertThat(first.postedAt()).isEqualTo(Instant.parse("2026-12-05T08:30:00Z"));
        assertThat(first.summary()).isEqualTo("Hybrid role in our Pune office. Spring Boot & AWS.");
        assertThat(first.applyUrl()).isEqualTo("https://www.adzuna.in/land/ad/4901234567");

        JobPosting second = page.jobs().get(1);
        assertThat(second.company()).isEqualTo("Company not listed");
        assertThat(second.workMode()).isEqualTo("On-site");
        assertThat(second.salaryMin()).as("estimated salaries are hidden").isNull();
        assertThat(second.postedAt()).isNull();
    }

    @Test
    void browsingWithoutKeywordsShowsNewestFirst() {
        server.expect(requestTo("https://adzuna.test/v1/api/jobs/in/search/1"
                        + "?app_id=my-id&app_key=my-key&results_per_page=20&sort_by=date"))
                .andRespond(withSuccess("{\"count\": 0, \"results\": []}", MediaType.APPLICATION_JSON));
        AdzunaJobSource source = new AdzunaJobSource(builder, "https://adzuna.test", "my-id", "my-key");

        assertThat(source.search(null, 1).jobs()).isEmpty();
        server.verify();
    }

    @Test
    void isOnlyConfiguredWithBothKeys() {
        assertThat(new AdzunaJobSource(builder, "https://adzuna.test", "id", "key").isConfigured()).isTrue();
        assertThat(new AdzunaJobSource(builder, "https://adzuna.test", "id", "").isConfigured()).isFalse();
        assertThat(new AdzunaJobSource(builder, "https://adzuna.test", null, "key").isConfigured()).isFalse();
    }

    @Test
    void guessesWorkModeFromText() {
        assertThat(AdzunaJobSource.workMode("Java Developer", "Work from home")).isEqualTo("Remote");
        assertThat(AdzunaJobSource.workMode("Remote/Hybrid SRE", null)).isEqualTo("Hybrid");
        assertThat(AdzunaJobSource.workMode("Accountant", "Office in Delhi")).isEqualTo("On-site");
    }
}
