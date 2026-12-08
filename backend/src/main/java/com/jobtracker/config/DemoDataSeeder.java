package com.jobtracker.config;

import static com.jobtracker.application.ApplicationStatus.APPLIED;
import static com.jobtracker.application.ApplicationStatus.INTERVIEW;
import static com.jobtracker.application.ApplicationStatus.OFFER;
import static com.jobtracker.application.ApplicationStatus.REJECTED;

import com.jobtracker.application.ApplicationRequest;
import com.jobtracker.application.ApplicationStatus;
import com.jobtracker.application.JobApplication;
import com.jobtracker.application.JobApplicationRepository;
import com.jobtracker.user.User;
import com.jobtracker.user.UserRepository;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps a public demo account so recruiters can try the app without signing up.
 * On every startup it creates the demo user if needed and RESETS its applications to the
 * sample data below, so changes made by one visitor don't stick around for the next.
 * (On Render's free plan the server restarts after each idle period.)
 * Turn off with APP_DEMO_ENABLED=false. Real users' data is never touched.
 */
@Component
@ConditionalOnBooleanProperty(name = "app.demo.enabled", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_EMAIL = "demo@jobtracker.dev";
    public static final String DEMO_PASSWORD = "demo1234"; // public on purpose: shown on the login page

    static final String DEMO_SKILLS = """
            Java developer with 1 year of experience (internship + projects).
            Skills: Java 21, Spring Boot, Spring Security, JPA/Hibernate, REST APIs, PostgreSQL, JUnit,
            React, TypeScript, Tailwind CSS, Git, Docker basics.
            Built and deployed a full-stack job tracker (Spring Boot on Render, React on Vercel).
            B.Tech in Computer Science. Looking for backend or full-stack roles.""";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    /** One sample application; appliedDate is "daysAgo" days before today so the data never looks stale. */
    record Sample(String company, String role, ApplicationStatus status, int daysAgo, String location, String notes) {
    }

    static final List<Sample> SAMPLES = List.of(
            new Sample("Zoho", "Full Stack Developer", APPLIED, 1, "Chennai", null),
            new Sample("Razorpay", "Backend Engineer (Java)", APPLIED, 2, "Bangalore", "Referred by a college senior"),
            new Sample("Google", "Software Engineer", APPLIED, 3, "Bangalore", null),
            new Sample("Swiggy", "SDE I", INTERVIEW, 5, "Bangalore", "Round 1 (DSA) cleared. System design round next week."),
            new Sample("Postman", "Software Engineer", APPLIED, 6, "Remote", null),
            new Sample("Microsoft", "Backend Developer", INTERVIEW, 9, "Hyderabad", "Recruiter call done. Online assessment scheduled."),
            new Sample("Atlassian", "Graduate Developer", APPLIED, 11, "Bangalore", null),
            new Sample("PhonePe", "Java Developer", REJECTED, 13, "Pune", "Rejected after the online test."),
            new Sample("Freshworks", "Software Engineer", APPLIED, 15, "Chennai", null),
            new Sample("Paytm", "Backend Developer", INTERVIEW, 18, "Noida", "HR round on Friday."),
            new Sample("Flipkart", "Java Developer", OFFER, 20, "Bangalore", "Offer received! Joining date to be confirmed."),
            new Sample("Infosys", "Systems Engineer", APPLIED, 22, "Mysore", null),
            new Sample("Amazon", "SDE I", REJECTED, 28, "Remote", "No response after the second round."),
            new Sample("TCS", "Java Developer", APPLIED, 31, "Mumbai", null),
            new Sample("Oracle", "Associate Software Engineer", INTERVIEW, 34, "Hyderabad", "Technical interview went well."),
            new Sample("Wipro", "Project Engineer", REJECTED, 38, "Bangalore", null),
            new Sample("Adobe", "Member of Technical Staff", APPLIED, 42, "Noida", null),
            new Sample("Accenture", "Associate Software Engineer", REJECTED, 47, "Pune", "Position filled internally."),
            new Sample("Cred", "Backend Engineer", APPLIED, 53, "Bangalore", null),
            new Sample("Thoughtworks", "Graduate Developer", REJECTED, 58, "Pune", null));

    private final UserRepository users;
    private final JobApplicationRepository applications;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserRepository users, JobApplicationRepository applications, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.applications = applications;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        User demo = users.findByEmail(DEMO_EMAIL)
                .orElseGet(() -> users.save(new User("Demo User", DEMO_EMAIL, passwordEncoder.encode(DEMO_PASSWORD))));
        demo.setSkills(DEMO_SKILLS); // so "Analyze match" works right away on the demo account

        applications.deleteAllByOwnerId(demo.getId()); // only the demo user's data
        LocalDate today = LocalDate.now();
        for (Sample s : SAMPLES) {
            ApplicationRequest request = new ApplicationRequest(
                    s.company(), s.role(), s.status(), today.minusDays(s.daysAgo()), s.location(), null, s.notes());
            applications.save(new JobApplication(demo, request));
        }
        log.info("Demo account {} reset with {} sample applications", DEMO_EMAIL, SAMPLES.size());
    }
}
