package com.apiforge.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "scheduled_tests", indexes = {
        @Index(name = "idx_scheduled_tests_due", columnList = "enabled, next_run_at"),
        @Index(name = "idx_scheduled_tests_owner", columnList = "owner_id")
})
public class ScheduledTest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_scheduled_tests_owner"))
    private ApiUser owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_scheduled_tests_request"))
    private ApiRequest request;

    @Column(nullable = false)
    private int intervalMinutes;

    @Column(nullable = false)
    private boolean enabled;

    @Column(nullable = false)
    private Instant nextRunAt;

    private Instant lastRunAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ScheduledTest() { }

    public ScheduledTest(ApiUser owner, ApiRequest request, int intervalMinutes, boolean enabled, Instant firstRunAt) {
        this.owner = owner;
        this.request = request;
        this.intervalMinutes = intervalMinutes;
        this.enabled = enabled;
        this.nextRunAt = firstRunAt;
    }

    @PrePersist
    void onCreate() { createdAt = updatedAt = Instant.now(); }

    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public void update(int intervalMinutes, boolean enabled, Instant nextRunAt) {
        this.intervalMinutes = intervalMinutes;
        this.enabled = enabled;
        this.nextRunAt = nextRunAt;
    }

    public void claimRun(Instant now) {
        lastRunAt = now;
        nextRunAt = now.plusSeconds(intervalMinutes * 60L);
    }

    public Long getId() { return id; }
    public ApiUser getOwner() { return owner; }
    public ApiRequest getRequest() { return request; }
    public int getIntervalMinutes() { return intervalMinutes; }
    public boolean isEnabled() { return enabled; }
    public Instant getNextRunAt() { return nextRunAt; }
    public Instant getLastRunAt() { return lastRunAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
