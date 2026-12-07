package com.jobtracker.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jobtracker.common.JobSearchUnavailableException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class JobSearchServiceTest {

    /** Records every call and returns an empty page, or fails when told to. */
    private static class FakeSource implements JobSource {
        final List<String> calls = new ArrayList<>();
        final JobMarket market;
        boolean configured = true;
        boolean fail = false;

        FakeSource(JobMarket market) {
            this.market = market;
        }

        @Override
        public JobMarket market() {
            return market;
        }

        @Override
        public boolean isConfigured() {
            return configured;
        }

        @Override
        public JobSearchPage search(String query, int page) {
            calls.add(query + "|" + page);
            if (fail) {
                throw new ResourceAccessException("I/O error on GET request for https://example.test/?app_key=SECRET");
            }
            return new JobSearchPage(List.of(), page, false, "Fake", "https://example.test");
        }
    }

    private final FakeSource remote = new FakeSource(JobMarket.REMOTE);
    private final FakeSource india = new FakeSource(JobMarket.INDIA);
    private final JobSearchService service = new JobSearchService(List.of(remote, india), Duration.ofHours(1));

    @Test
    void routesEachMarketToItsSource() {
        service.search(JobMarket.REMOTE, "java", 1);
        service.search(JobMarket.INDIA, "java", 1);

        assertThat(remote.calls).containsExactly("java|1");
        assertThat(india.calls).containsExactly("java|1");
    }

    @Test
    void reusesCachedPagesForTheSameSearch() {
        service.search(JobMarket.REMOTE, "Java", 1);
        service.search(JobMarket.REMOTE, "  java  ", 1); // same words, different case and spaces
        service.search(JobMarket.REMOTE, "java", 2);     // different page

        assertThat(remote.calls).containsExactly("Java|1", "java|2");
    }

    @Test
    void cleansUpQueryAndPage() {
        service.search(JobMarket.REMOTE, "   ", 0);
        service.search(JobMarket.REMOTE, "spring   boot", 999);

        assertThat(remote.calls).containsExactly("null|1", "spring boot|" + JobSearchService.MAX_PAGE);
        assertThat(JobSearchService.normalizeQuery("x".repeat(150))).hasSize(JobSearchService.MAX_QUERY_LENGTH);
    }

    @Test
    void unconfiguredSourceIsReportedAsUnavailable() {
        india.configured = false;

        assertThatThrownBy(() -> service.search(JobMarket.INDIA, null, 1))
                .isInstanceOf(JobSearchUnavailableException.class)
                .hasMessage("India job search isn't set up on this server yet.");
        assertThat(india.calls).isEmpty();
    }

    @Test
    void siteErrorsBecomeUnavailableAndAreNotCached() {
        remote.fail = true;
        assertThatThrownBy(() -> service.search(JobMarket.REMOTE, "java", 1))
                .isInstanceOf(JobSearchUnavailableException.class)
                .hasMessageNotContaining("SECRET");

        remote.fail = false;
        service.search(JobMarket.REMOTE, "java", 1); // tries again instead of reusing the failure

        assertThat(remote.calls).hasSize(2);
    }
}
