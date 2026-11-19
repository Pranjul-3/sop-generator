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
        this.clientName = clip(clientName, 200);
        this.documentJson = documentJson;
        this.updatedAt = now;
    }

    public void setVisibility(Visibility visibility, Instant now) {
        this.visibility = visibility;
        this.updatedAt = now;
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
