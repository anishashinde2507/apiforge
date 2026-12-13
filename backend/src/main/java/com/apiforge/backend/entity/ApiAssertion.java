package com.apiforge.backend.entity;

import com.apiforge.backend.dto.AssertionType;
import jakarta.persistence.*;

@Entity
@Table(name = "api_assertions", indexes = @Index(name = "idx_api_assertions_request_id", columnList = "request_id"))
public class ApiAssertion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AssertionType type;

    @Column(length = 500)
    private String path;

    @Column(nullable = false, length = 2000)
    private String expectedValue;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_api_assertions_request"))
    private ApiRequest request;

    protected ApiAssertion() { }

    public ApiAssertion(AssertionType type, String path, String expectedValue) {
        this.type = type;
        this.path = path;
        this.expectedValue = expectedValue;
    }

    public Long getId() { return id; }
    public AssertionType getType() { return type; }
    public String getPath() { return path; }
    public String getExpectedValue() { return expectedValue; }
    public ApiRequest getRequest() { return request; }
    public void setRequest(ApiRequest request) { this.request = request; }
}
