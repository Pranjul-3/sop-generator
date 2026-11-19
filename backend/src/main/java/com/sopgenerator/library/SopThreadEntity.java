package com.sopgenerator.library;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A review comment thread on one line of an SOP (see V5__sop_comments.sql). */
@Entity
@Table(name = "sop_thread")
public class SopThreadEntity {

    @Id
    private UUID id;

    @Column(name = "sop_id", nullable = false)
    private UUID sopId;

    @Column(name = "anchor", nullable = false, length = 100)
    private String anchor;

    @Column(name = "quote", nullable = false, length = 500)
    private String quote;

    @Column(name = "resolved", nullable = false)
    private boolean resolved;

    /** The newest comment is the approver's: the owner has to reply. */
    @Column(name = "awaiting_owner", nullable = false)
    private boolean awaitingOwner;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SopThreadEntity() {
        // for JPA
    }

    SopThreadEntity(UUID id, UUID sopId, String anchor, String quote, Instant now) {
        this.id = id;
        this.sopId = sopId;
        this.anchor = anchor;
        this.quote = quote;
        this.awaitingOwner = true;
        this.createdAt = now;
        this.updatedAt = now;
    }

    void commented(boolean byOwner, Instant now) {
        this.awaitingOwner = !byOwner;
        this.updatedAt = now;
    }

    void setResolved(boolean resolved, Instant now) {
        this.resolved = resolved;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getSopId() { return sopId; }
    public String getAnchor() { return anchor; }
    public String getQuote() { return quote; }
    public boolean isResolved() { return resolved; }
    public boolean isAwaitingOwner() { return awaitingOwner; }
    public Instant getCreatedAt() { return createdAt; }
}
