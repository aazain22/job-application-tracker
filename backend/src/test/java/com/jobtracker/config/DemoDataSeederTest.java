package com.jobtracker.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.jobtracker.application.ApplicationRequest;
import com.jobtracker.application.ApplicationStatus;
import com.jobtracker.application.JobApplication;
import com.jobtracker.application.JobApplicationRepository;
import com.jobtracker.user.User;
import com.jobtracker.user.UserRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DemoDataSeederTest {

    @Autowired
    private DemoDataSeeder seeder;

    @Autowired
    private UserRepository users;

    @Autowired
    private JobApplicationRepository applications;

    @BeforeEach
    void cleanDatabase() {
        applications.deleteAll();
        users.deleteAll();
    }

    private int countFor(User user) {
        return applications.findAllByOwnerIdOrderByAppliedDateDescIdDesc(user.getId()).size();
    }

    @Test
    void createsDemoUserWithAllSamples() {
        seeder.run(null);

        User demo = users.findByEmail(DemoDataSeeder.DEMO_EMAIL).orElseThrow();
        assertThat(users.count()).isEqualTo(1);
        assertThat(countFor(demo)).isEqualTo(DemoDataSeeder.SAMPLES.size()).isEqualTo(20);
        assertThat(demo.getSkills()).startsWith("Java developer"); // so AI matching works on the demo account
    }

    @Test
    void restartResetsDemoDataButNeverTouchesOtherUsers() {
        seeder.run(null);
        User demo = users.findByEmail(DemoDataSeeder.DEMO_EMAIL).orElseThrow();

        // A visitor deletes most of the demo data...
        applications.findAllByOwnerIdOrderByAppliedDateDescIdDesc(demo.getId()).stream()
                .skip(1).forEach(applications::delete);
        // ...and a real user has their own application.
        User real = users.save(new User("Real User", "real@example.com", "hash"));
        applications.save(new JobApplication(real, new ApplicationRequest(
                "Acme", "Dev", ApplicationStatus.APPLIED, LocalDate.now(), null, null, null)));

        seeder.run(null); // app restart

        assertThat(countFor(demo)).isEqualTo(20); // demo restored, no duplicates
        assertThat(countFor(real)).isEqualTo(1);  // real user's data untouched
        assertThat(users.count()).isEqualTo(2);   // no second demo user
    }
}
