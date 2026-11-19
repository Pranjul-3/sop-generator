package com.sopgenerator.library;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.security.SecurityProperties;
import com.sopgenerator.sop.GeneratedSop;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saved SOPs. The owner sees, edits, deletes and shares (public/private) their own SOPs. Others
 * may only open and download the SOPs shared with them (see {@link Visibility}). An SOP someone
 * may not see is reported as "not found", so IDs reveal nothing.
 */
@Service
public class SopLibraryService {

    private static final Logger log = LoggerFactory.getLogger(SopLibraryService.class);
    private static final TypeReference<List<LearnSearchHit>> SOURCES = new TypeReference<>() {};
    private static final TypeReference<List<String>> WARNINGS = new TypeReference<>() {};
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "updatedAt");

    private final SavedSopRepository repository;
    private final ObjectMapper objectMapper;
    private final SecurityProperties security;
    private final Clock clock;

    @Autowired
    public SopLibraryService(SavedSopRepository repository, ObjectMapper objectMapper, SecurityProperties security) {
        this(repository, objectMapper, security, Clock.systemUTC());
    }

    SopLibraryService(SavedSopRepository repository, ObjectMapper objectMapper, SecurityProperties security, Clock clock) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.security = security;
        this.clock = clock;
    }

    /** Saves a freshly generated SOP as the user's draft. */
    @Transactional
    public SavedSop saveGenerated(GeneratedSop generated, String task, Visibility visibility, CurrentUser user) {
        Instant now = clock.instant();
        SavedSopEntity entity = new SavedSopEntity(UUID.randomUUID(), user.id(), user.email(), isAdmin(user),
                visibility == null ? Visibility.DEFAULT : visibility, task, now);
        applyDocument(entity, generated.document(), now);
        entity.setReviewData(toJson(generated.sources()), toJson(generated.warnings()));
        SavedSopEntity saved = repository.saveAndFlush(entity);
        log.info("SOP {} saved for {} ({})", saved.getId(), user.email(), saved.getVisibility());
        return toSavedSop(saved, user);
    }

    /**
     * One page, newest first. `everyone=false`: the user's own SOPs. `everyone=true`: other people's
     * SOPs shared with the user, never their own.
     */
    @Transactional(readOnly = true)
    public SavedSopPage list(CurrentUser user, String search, int page, int size, boolean everyone) {
        String query = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        PageRequest pageRequest = PageRequest.of(page, size, NEWEST_FIRST);
        Page<SavedSopEntity> result = everyone
                ? repository.searchShared(user.id(), isAdmin(user), query, pageRequest)
                : repository.searchOwn(user.id(), query, pageRequest);
        List<SavedSopSummary> items = result.getContent().stream()
                .map(e -> new SavedSopSummary(e.getId(), e.getSopNumber(), e.getSopName(), e.getClientName(),
                        SavedSopSummary.preview(e.getTask()), e.getOwnerEmail(), e.getVisibility(), isOwner(e, user),
                        e.getCreatedAt(), e.getUpdatedAt()))
                .toList();
        return new SavedSopPage(items, result.getTotalElements(), page, size);
    }

    @Transactional(readOnly = true)
    public SavedSop get(UUID id, CurrentUser user) {
        return toSavedSop(findVisible(id, user), user);
    }

    /** Saves edits. Fails with SOP_CHANGED when the SOP was saved elsewhere since `version`. */
    @Transactional
    public SavedVersion update(UUID id, UpdateSopRequest request, CurrentUser user) {
        SavedSopEntity entity = findOwned(id, user);
        if (entity.getVersion() != request.version()) {
            throw new AppException(ErrorCode.SOP_CHANGED,
                    "SOP " + id + " is at version " + entity.getVersion() + ", edit was based on " + request.version());
        }
        applyDocument(entity, request.document(), clock.instant());
        try {
            SavedSopEntity saved = repository.saveAndFlush(entity);
            return new SavedVersion(saved.getVersion(), saved.getUpdatedAt());
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new AppException(ErrorCode.SOP_CHANGED, "Concurrent save of SOP " + id, ex);
        }
    }

    /** Public or private; owner only. */
    @Transactional
    public SavedVersion changeVisibility(UUID id, Visibility visibility, CurrentUser user) {
        SavedSopEntity entity = findOwned(id, user);
        entity.setVisibility(visibility, clock.instant());
        SavedSopEntity saved = repository.saveAndFlush(entity);
        log.info("SOP {} is now {} (by {})", id, visibility, user.email());
        return new SavedVersion(saved.getVersion(), saved.getUpdatedAt());
    }

    @Transactional
    public void delete(UUID id, CurrentUser user) {
        SavedSopEntity entity = findOwned(id, user);
        repository.delete(entity);
        log.info("SOP {} deleted by {}", id, user.email());
    }

    private SavedSopEntity findVisible(UUID id, CurrentUser user) {
        return repository.findById(id)
                .filter(entity -> canView(entity, user))
                .orElseThrow(() -> new AppException(ErrorCode.SOP_NOT_FOUND, "SOP " + id + " not visible to " + user.email()));
    }

    /** For changes: not visible = not found; visible but someone else's = read-only. */
    private SavedSopEntity findOwned(UUID id, CurrentUser user) {
        SavedSopEntity entity = findVisible(id, user);
        if (!isOwner(entity, user)) {
            throw new AppException(ErrorCode.SOP_READ_ONLY, "SOP " + id + " belongs to " + entity.getOwnerEmail()
                    + "; " + user.email() + " may only view it");
        }
        return entity;
    }

    /** The rules in {@link Visibility}; must match SavedSopRepository.SHARED_WITH_VIEWER. */
    static boolean canView(SavedSopEntity sop, String viewerId, boolean viewerAdmin) {
        if (sop.getOwnerId().equals(viewerId)) {
            return true;
        }
        boolean shared = sop.getVisibility() == Visibility.PUBLIC;
        return sop.isOwnerAdmin() ? shared && viewerAdmin : shared || viewerAdmin;
    }

    private boolean canView(SavedSopEntity sop, CurrentUser user) {
        return canView(sop, user.id(), isAdmin(user));
    }

    private static boolean isOwner(SavedSopEntity sop, CurrentUser user) {
        return sop.getOwnerId().equals(user.id());
    }

    private boolean isAdmin(CurrentUser user) {
        return user.roles().contains(security.adminRole());
    }

    private void applyDocument(SavedSopEntity entity, SopDocument document, Instant now) {
        var metadata = document.metadata();
        entity.setContent(metadata.sopNumber(), metadata.sopName(), metadata.clientName(), toJson(document), now);
    }

    private SavedSop toSavedSop(SavedSopEntity e, CurrentUser user) {
        return new SavedSop(e.getId(), e.getVersion(), e.getTask(),
                fromJson(e.getDocumentJson(), SopDocument.class),
                fromJson(e.getSourcesJson(), SOURCES),
                fromJson(e.getWarningsJson(), WARNINGS),
                e.getOwnerEmail(), e.getVisibility(), isOwner(e, user), e.getCreatedAt(), e.getUpdatedAt());
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialise SOP data", ex);
        }
    }

    private <T> T fromJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Stored SOP data is unreadable", ex);
        }
    }

    private <T> T fromJson(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Stored SOP data is unreadable", ex);
        }
    }
}
