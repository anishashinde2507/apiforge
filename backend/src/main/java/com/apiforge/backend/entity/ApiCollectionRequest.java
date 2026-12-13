package com.apiforge.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "api_collection_requests",
        uniqueConstraints = @UniqueConstraint(name = "uk_api_collection_request_pair",
                columnNames = {"collection_id", "api_request_id"}),
        indexes = @Index(name = "idx_api_collection_requests_order", columnList = "collection_id, position"))
public class ApiCollectionRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_api_collection_requests_collection"))
    private ApiCollection collection;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "api_request_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_api_collection_requests_request"))
    private ApiRequest request;

    @Column(nullable = false)
    private int position;

    protected ApiCollectionRequest() { }

    public ApiCollectionRequest(ApiCollection collection, ApiRequest request, int position) {
        this.collection = collection;
        this.request = request;
        this.position = position;
    }

    public Long getId() { return id; }
    public ApiCollection getCollection() { return collection; }
    public ApiRequest getRequest() { return request; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
