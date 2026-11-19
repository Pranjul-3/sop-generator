package com.sopgenerator.library;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One comment in a thread. */
@Entity
@Table(name = "sop_comment")
public class SopCommentEntity {

    @Id
    private UUID id;

    @Column(name = "thread_id", nullable = false)
    private UUID threadId;

    @Column(name = "author_id", nullable = false, length = 64)
    private String authorId;

    @Column(name = "author_name", nullable = false, length = 201)
    private String authorName;

    /** Written by the SOP's owner (otherwise by the approver). */
    @Column(name = "from_owner", nullable = false)
    private boolean fromOwner;

    @Column(name = "body", nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SopCommentEntity() {
        // for JPA
    }

    SopCommentEntity(UUID id, UUID threadId, String authorId, String authorName, boolean fromOwner, String body, Instant now) {
        this.id = id;
        this.threadId = threadId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.fromOwner = fromOwner;
        this.body = body;
        this.createdAt = now;
    }

    public UUID getId() { return id; }
    public UUID getThreadId() { return threadId; }
    public String getAuthorName() { return authorName; }
    public boolean isFromOwner() { return fromOwner; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
