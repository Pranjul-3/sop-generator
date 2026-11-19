package com.sopgenerator.library;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** One saved SOP. JSON columns hold the document, sources and warnings as text. */
@Entity
@Table(name = "saved_sop")
public class SavedSopEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, length = 64)
    private String ownerId;

    @Column(name = "owner_email", nullable = false, length = 320)
    private String ownerEmail;

    @Column(name = "sop_number", nullable = false, length = 20)
    private String sopNumber;

    @Column(name = "sop_name", nullable = false, length = 200)
    private String sopName;

    /** The name as compared for uniqueness per owner (see SopNames). */
    @Column(name = "name_key", nullable = false, length = 200)
    private String nameKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private SopStatus status = SopStatus.DRAFT;

    /** The approver's latest decision: approval note or rejection reason. */
    @Column(name = "review_note", columnDefinition = "text")
    private String reviewNote;

    @Column(name = "reviewed_by", length = 201)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    /** The document was changed after the latest review (needed to submit a rejected SOP again). */
    @Column(name = "changed_since_review", nullable = false)
    private boolean changedSinceReview;

    /** AI summary of the review discussion (all comment threads), or null. */
    @Column(name = "comments_summary", columnDefinition = "text")
    private String commentsSummary;

    /** How many comments the summary covers. */
    @Column(name = "comments_summary_count", nullable = false)
    private int commentsSummaryCount;

    @Column(name = "client_name", nullable = false, length = 200)
    private String clientName;

    @Column(name = "task", nullable = false, columnDefinition = "text")
    private String task;

    @Column(name = "document_json", nullable = false, columnDefinition = "text")
    private String documentJson;

    @Column(name = "sources_json", nullable = false, columnDefinition = "text")
    private String sourcesJson;

    @Column(name = "warnings_json", nullable = false, columnDefinition = "text")
    private String warningsJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 10)
    private Visibility visibility = Visibility.DEFAULT;

    /** The owner was an admin when the SOP was created (see Visibility). */
    @Column(name = "owner_is_admin", nullable = false)
    private boolean ownerAdmin;

    /** Optimistic locking: a save with an old version is rejected (e.g. two tabs editing). */
    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SavedSopEntity() {
        // for JPA
    }

    public SavedSopEntity(UUID id, String ownerId, String ownerEmail, boolean ownerAdmin, Visibility visibility,
                          String task, Instant now) {
        this.id = id;
        this.ownerId = ownerId;
        this.ownerEmail = ownerEmail;
        this.ownerAdmin = ownerAdmin;
        this.visibility = visibility == null ? Visibility.DEFAULT : visibility;
        this.task = task;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Copies the searchable summary fields and the JSON payload. */
    public void setContent(String sopNumber, String sopName, String clientName, String documentJson, Instant now) {
        this.sopNumber = clip(sopNumber, 20);
        this.sopName = clip(sopName, 200);
        this.nameKey = clip(SopNames.key(sopName), 200);
        this.clientName = clip(clientName, 200);
        this.documentJson = documentJson;
        this.updatedAt = now;
    }

    public void setVisibility(Visibility visibility, Instant now) {
        this.visibility = visibility;
        this.updatedAt = now;
    }

    /** The owner changed the document (counts only after a review). */
    public void markChanged() {
        this.changedSinceReview = true;
    }

    /** Sent for approval. */
    public void submit(Instant now) {
        this.status = SopStatus.SUBMITTED;
        this.submittedAt = now;
        this.updatedAt = now;
    }

    /** Approved or rejected by `reviewer`; `documentJson` is the document with any approval details applied. */
    public void review(SopStatus decision, String note, String reviewer, String documentJson, Instant now) {
        this.status = decision;
        this.reviewNote = note;
        this.reviewedBy = reviewer;
        this.reviewedAt = now;
        this.documentJson = documentJson;
        this.changedSinceReview = false;
        this.updatedAt = now;
    }

    /** Not a content change: `updatedAt` stays. */
    public void setCommentsSummary(String summary, int commentCount) {
        this.commentsSummary = summary;
        this.commentsSummaryCount = commentCount;
    }

    public void setReviewData(String sourcesJson, String warningsJson) {
        this.sourcesJson = sourcesJson;
        this.warningsJson = warningsJson;
    }

    private static String clip(String value, int max) {
        String text = value == null ? "" : value.strip();
        return text.length() <= max ? text : text.substring(0, max);
    }

    public UUID getId() { return id; }
    public String getOwnerId() { return ownerId; }
    public String getOwnerEmail() { return ownerEmail; }
    public String getSopNumber() { return sopNumber; }
    public String getSopName() { return sopName; }
    public String getNameKey() { return nameKey; }
    public SopStatus getStatus() { return status; }
    public String getReviewNote() { return reviewNote; }
    public String getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public boolean isChangedSinceReview() { return changedSinceReview; }
    public String getCommentsSummary() { return commentsSummary; }
    public int getCommentsSummaryCount() { return commentsSummaryCount; }
    public String getClientName() { return clientName; }
    public String getTask() { return task; }
    public String getDocumentJson() { return documentJson; }
    public String getSourcesJson() { return sourcesJson; }
    public String getWarningsJson() { return warningsJson; }
    public Visibility getVisibility() { return visibility; }
    public boolean isOwnerAdmin() { return ownerAdmin; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
