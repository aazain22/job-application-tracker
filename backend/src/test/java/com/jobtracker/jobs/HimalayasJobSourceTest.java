package com.jobtracker.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Talks to a fake Himalayas server: checks the request we send and how the response is turned into JobPostings. */
class HimalayasJobSourceTest {

    private static final String RESPONSE = """
            {
              "totalCount": 45,
              "jobs": [
                {
                  "guid": "https://himalayas.app/companies/acme/jobs/java-dev",
                  "title": " Java Developer ",
                  "companyName": "Acme",
                  "companyLogo": "https://cdn.example/acme.png",
                  "employmentType": "Full Time",
                  "minSalary": 1500000,
                  "maxSalary": 2500000,
                  "currency": "INR",
                  "salaryPeriod": "annual",
                  "locationRestrictions": ["India"],
                  "pubDate": 1796639228,
                  "excerpt": "<p>Build &amp; ship <strong>APIs</strong></p>",
                  "description": "<div><h3>Full role:</h3><ul><li>Java, Spring &amp; SQL</li></ul></div>",
                  "applicationLink": "https://himalayas.app/companies/acme/jobs/java-dev?utm_source=api",
                  "someNewField": "ignored"
                },
                {
                  "guid": "g2", "title": "Backend Engineer", "companyName": "Globex",
                  "minSalary": null, "maxSalary": null, "currency": null, "salaryPeriod": "annual",
                  "locationRestrictions": [], "pubDate": 1796600000,
                  "applicationLink": "https://himalayas.app/companies/globex/jobs/backend"
                },
                {
                  "guid": "g3", "title": "No apply link, so skipped", "companyName": "Initech",
                  "locationRestrictions": ["India"]
                }
              ]
            }
            """;

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    @Test
    void searchesJobsOpenToIndiaAndMapsThem() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://himalayas.test/jobs/api/search?")))
                .andExpect(queryParam("country", "IN"))
                .andExpect(queryParam("sort", "relevant"))
                .andExpect(queryParam("page", "2"))
                .andExpect(queryParam("q", "java%20developer"))
                .andRespond(withSuccess(RESPONSE, MediaType.APPLICATION_JSON));
        HimalayasJobSource source = new HimalayasJobSource(builder, "https://himalayas.test", "");

        JobSearchPage page = source.search("java developer", 2);

        server.verify();
        assertThat(page.source()).isEqualTo("Himalayas");
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.hasMore()).isFalse(); // fewer than 20 jobs on the page
        assertThat(page.jobs()).hasSize(2);

        JobPosting first = page.jobs().getFirst();
        assertThat(first.title()).isEqualTo("Java Developer");
        assertThat(first.company()).isEqualTo("Acme");
        assertThat(first.location()).isEqualTo("India");
        assertThat(first.workMode()).isEqualTo("Remote");
        assertThat(first.salaryMin()).isEqualTo(1_500_000L);
        assertThat(first.salaryMax()).isEqualTo(2_500_000L);
        assertThat(first.salaryCurrency()).isEqualTo("INR");
        assertThat(first.salaryPeriod()).isEqualTo("year");
        assertThat(first.postedAt()).isEqualTo(Instant.ofEpochSecond(1796639228));
        assertThat(first.summary()).isEqualTo("Build & ship APIs");
        assertThat(first.applyUrl()).isEqualTo("https://himalayas.app/companies/acme/jobs/java-dev?utm_source=api");
        assertThat(first.description()).isEqualTo("Full role: Java, Spring & SQL");

        JobPosting second = page.jobs().get(1);
        assertThat(second.location()).isEqualTo("Anywhere");
        assertThat(second.salaryMin()).isNull();
        assertThat(second.salaryCurrency()).isNull();
        assertThat(second.salaryPeriod()).isNull();
        assertThat(second.summary()).isNull();
    }

    @Test
    void omitsKeywordsWhenThereAreNoneAndSendsApiKeyWhenSet() {
        server.expect(requestTo("https://himalayas.test/jobs/api/search?country=IN&sort=recent&page=1"))
                .andExpect(header("Authorization", "Bearer secret-key"))
                .andRespond(withSuccess("{\"totalCount\": 0, \"jobs\": []}", MediaType.APPLICATION_JSON));
        HimalayasJobSource source = new HimalayasJobSource(builder, "https://himalayas.test", "secret-key");

        JobSearchPage page = source.search(null, 1);

        server.verify();
        assertThat(page.jobs()).isEmpty();
        assertThat(page.hasMore()).isFalse();
    }

    @Test
    void errorsFromTheSiteAreThrownAsRestClientExceptions() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://himalayas.test/")))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        HimalayasJobSource source = new HimalayasJobSource(builder, "https://himalayas.test", "");

        assertThatThrownBy(() -> source.search(null, 1)).isInstanceOf(RestClientException.class);
    }

    @Test
    void describesWhereCandidatesMayLive() {
        assertThat(HimalayasJobSource.location(null)).isEqualTo("Anywhere");
        assertThat(HimalayasJobSource.location(List.of("India", "Nepal"))).isEqualTo("India, Nepal");
        assertThat(HimalayasJobSource.location(List.of("A", "B", "C", "D"))).isEqualTo("4 countries");
    }
}
