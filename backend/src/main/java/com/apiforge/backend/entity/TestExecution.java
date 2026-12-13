package com.apiforge.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "test_executions", indexes = {
        @Index(name = "idx_test_executions_owner_time", columnList = "owner_id, executed_at"),
        @Index(name = "idx_test_executions_request_time", columnList = "request_id, executed_at")
})
public class TestExecution {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private UUID executionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_test_executions_owner"))
    private ApiUser owner;

    // This is a historical snapshot, intentionally not a foreign key: deleting a request keeps its history.
    @Column(name = "request_id")
    private Long requestId;

    @Column(nullable = false, length = 120)
    private String requestName;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExecutionTrigger triggerType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExecutionStatus status;

    private Integer statusCode;
    private Long responseTimeMs;

    @Column(nullable = false)
    private boolean bodyTruncated;

    @Column(nullable = false)
    private boolean assertionsPassed;

    @Column(length = 2000)
    private String error;

    @Column(columnDefinition = "TEXT")
    private String responseHeaders;

    @Column(columnDefinition = "TEXT")
    private String responseBody;

    @Column(columnDefinition = "TEXT")
    private String assertionResults;

    @Column(nullable = false, updatable = false)
    private Instant executedAt;

    protected TestExecution() { }

    public TestExecution(ApiUser owner, Long requestId, String requestName, String method, String url,
                         ExecutionTrigger triggerType, ExecutionStatus status, Integer statusCode,
                         Long responseTimeMs, boolean bodyTruncated, boolean assertionsPassed,
                         String error, String responseHeaders, String responseBody, String assertionResults) {
        this.executionId = UUID.randomUUID();
        this.owner = owner;
        this.requestId = requestId;
        this.requestName = requestName;
        this.method = method;
        this.url = url;
        this.triggerType = triggerType;
        this.status = status;
        this.statusCode = statusCode;
        this.responseTimeMs = responseTimeMs;
        this.bodyTruncated = bodyTruncated;
        this.assertionsPassed = assertionsPassed;
        this.error = error;
        this.responseHeaders = responseHeaders;
        this.responseBody = responseBody;
        this.assertionResults = assertionResults;
        this.executedAt = Instant.now();
    }

    public Long getId() { return id; }
    public UUID getExecutionId() { return executionId; }
    public ApiUser getOwner() { return owner; }
    public Long getRequestId() { return requestId; }
    public String getRequestName() { return requestName; }
    public String getMethod() { return method; }
    public String getUrl() { return url; }
    public ExecutionTrigger getTriggerType() { return triggerType; }
    public ExecutionStatus getStatus() { return status; }
    public Integer getStatusCode() { return statusCode; }
    public Long getResponseTimeMs() { return responseTimeMs; }
    public boolean isBodyTruncated() { return bodyTruncated; }
    public boolean isAssertionsPassed() { return assertionsPassed; }
    public String getError() { return error; }
    public String getResponseHeaders() { return responseHeaders; }
    public String getResponseBody() { return responseBody; }
    public String getAssertionResults() { return assertionResults; }
    public Instant getExecutedAt() { return executedAt; }
}
