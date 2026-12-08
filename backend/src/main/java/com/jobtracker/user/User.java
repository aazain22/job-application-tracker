package com.jobtracker.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "users") // "user" is a reserved word in PostgreSQL
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, unique = true, length = 255)
    private String email; // always stored lower-case

    @Column(nullable = false, length = 100)
    private String passwordHash; // BCrypt hash, never the plain password

    /** Free text from the Profile page: skills and experience. AI job matching compares jobs with this. */
    @Column(length = MAX_SKILLS_LENGTH)
    private String skills;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public static final int MAX_SKILLS_LENGTH = 2000;

    protected User() {
        // required by JPA
    }

    public User(String name, String email, String passwordHash) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getSkills() { return skills; }

    public void setSkills(String skills) {
        this.skills = skills == null || skills.isBlank() ? null : skills.trim();
    }
    public Instant getCreatedAt() { return createdAt; }
}
