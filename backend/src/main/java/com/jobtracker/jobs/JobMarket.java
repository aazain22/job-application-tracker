package com.jobtracker.jobs;

/** Which kind of job openings to search. Each market is served by one {@link JobSource}. */
public enum JobMarket {
    /** Remote jobs that candidates living in India can apply to (including "anywhere in the world" jobs). */
    REMOTE("Remote"),
    /** On-site and hybrid jobs located in India. */
    INDIA("India");

    private final String label;

    JobMarket(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
