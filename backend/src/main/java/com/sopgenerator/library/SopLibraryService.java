package com.sopgenerator.library;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.export.ExportFormat;
import com.sopgenerator.export.ExportedFile;
import com.sopgenerator.export.SopExportService;
import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.sop.GeneratedSop;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saved SOPs and the owner's side of the approval workflow (edit, submit, clone, share, delete,
 * download). Who may do what is decided by {@link SopAccess}; the approver's side is in
 * {@link SopReviewService}. An SOP someone may not see is reported as "not found", so IDs reveal nothing.
 */
@Service
public class SopLibraryService {

    private static final Logger log = LoggerFactory.getLogger(SopLibraryService.class);
    private static final TypeReference<List<LearnSearchHit>> SOURCES = new TypeReference<>() {};
    private static final TypeReference<List<String>> WARNINGS = new TypeReference<>() {};
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "updatedAt");
    private static final Set<SopStatus> APPROVER_STATUSES = EnumSet.of(SopStatus.SUBMITTED, SopStatus.REJECTED, SopStatus.APPROVED);

    private final SavedSopRepository repository;
    private final ObjectMapper objectMapper;
    private final SopAccess access;
    private final SopExportService exportService;
    private final SopThreadRepository threads;
    private final Clock clock;

    @Autowired
    public SopLibraryService(SavedSopRepository repository, ObjectMapper objectMapper, SopAccess access,
                             SopExportService exportService, SopThreadRepository threads) {
        this(repository, objectMapper, access, exportService, threads, Clock.systemUTC());
    }

    SopLibraryService(SavedSopRepository repository, ObjectMapper objectMapper, SopAccess access,
                      SopExportService exportService, SopThreadRepository threads, Clock clock) {
        this.threads = threads;
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.access = access;
        this.exportService = exportService;
        this.clock = clock;
    }

    /** Whether the user can give an SOP this name. `exceptId` = the SOP being renamed (its own name is fine). */
    @Transactional(readOnly = true)
    public boolean isNameAvailable(String name, UUID exceptId, CurrentUser user) {
        String key = SopNames.key(name);
        if (key.isEmpty()) {
            return false;
        }
        return exceptId == null
                ? !repository.existsByOwnerIdAndNameKey(user.id(), key)
                : !repository.existsByOwnerIdAndNameKeyAndIdNot(user.id(), key, exceptId);
    }

    /** Fails with SOP_NAME_TAKEN. Called before generating, so the AI is not used for a name that would be refused. */
    public void requireNameAvailable(String name, CurrentUser user) {
        if (!isNameAvailable(name, null, user)) {
            throw new AppException(ErrorCode.SOP_NAME_TAKEN, user.email() + " already has an SOP named '" + name + "'");
        }
    }

    /** Saves a freshly generated SOP as the user's draft. */
    @Transactional
    public SavedSop saveGenerated(GeneratedSop generated, String task, Visibility visibility, CurrentUser user) {
        Instant now = clock.instant();
        SavedSopEntity entity = new SavedSopEntity(UUID.randomUUID(), user.id(), user.email(), access.isAdmin(user),
                visibility == null ? Visibility.DEFAULT : visibility, task, now);
        applyDocument(entity, generated.document(), now);
        entity.setReviewData(toJson(generated.sources()), toJson(generated.warnings()));
        SavedSopEntity saved = saveUniqueName(() -> repository.saveAndFlush(entity), entity.getSopName(), user);
        log.info("SOP {} saved for {} ({})", saved.getId(), user.email(), saved.getVisibility());
        return toSavedSop(saved, user);
    }

    /**
     * One page, newest first, optionally only one status.
     * Approver: every submitted, rejected and approved SOP. Others: `everyone=false` their own SOPs;
     * `everyone=true` other people's approved SOPs shared with them.
     */
    @Transactional(readOnly = true)
    public SavedSopPage list(CurrentUser user, String search, int page, int size, boolean everyone, SopStatus status) {
        String query = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        PageRequest pageRequest = PageRequest.of(page, size, NEWEST_FIRST);
        Page<SavedSopEntity> result;
        if (access.isApprover(user)) {
            result = repository.searchForApprover(only(status, APPROVER_STATUSES), query, pageRequest);
        } else if (everyone) {
            result = repository.searchShared(user.id(), access.isAdmin(user), query, pageRequest);
        } else {
            result = repository.searchOwn(user.id(), only(status, EnumSet.allOf(SopStatus.class)), query, pageRequest);
        }
        Map<UUID, SavedSopSummary.CommentCounts> counts = commentCounts(result.getContent());
        List<SavedSopSummary> items = result.getContent().stream()
                .map(e -> new SavedSopSummary(e.getId(), e.getSopNumber(), e.getSopName(), e.getClientName(),
                        SavedSopSummary.preview(e.getTask()), e.getOwnerEmail(), e.getVisibility(), e.getStatus(),
                        access.isOwner(e, user), review(e), e.getSubmittedAt(),
                        access.canSeeComments(e, user) ? counts.getOrDefault(e.getId(), SavedSopSummary.CommentCounts.NONE) : null,
                        access.permissions(e, user), e.getCreatedAt(), e.getUpdatedAt()))
                .toList();
        return new SavedSopPage(items, result.getTotalElements(), page, size);
    }

    /** Comment counts for one page of SOPs, in one query. */
    private Map<UUID, SavedSopSummary.CommentCounts> commentCounts(List<SavedSopEntity> page) {
        if (page.isEmpty()) {
            return Map.of();
        }
        Map<UUID, SavedSopSummary.CommentCounts> counts = new HashMap<>();
        for (Object[] row : threads.countsBySop(page.stream().map(SavedSopEntity::getId).toList())) {
            counts.put((UUID) row[0], new SavedSopSummary.CommentCounts(number(row[1]), number(row[2]), number(row[3])));
        }
        return counts;
    }

    private static long number(Object value) {
        return value instanceof Number n ? n.longValue() : 0;
    }

    private static SavedSop.Review review(SavedSopEntity e) {
        return e.getReviewedAt() == null ? null
                : new SavedSop.Review(e.getReviewNote() == null ? "" : e.getReviewNote(), e.getReviewedBy(), e.getReviewedAt());
    }

    @Transactional(readOnly = true)
    public SavedSop get(UUID id, CurrentUser user) {
        return toSavedSop(findVisible(id, user), user);
    }

    /**
     * Saves edits to a draft or rejected SOP. Approval details in the document are ignored (only
     * approving sets them). Fails with SOP_CHANGED when the SOP was saved elsewhere since `version`.
     */
    @Transactional
    public SavedVersion update(UUID id, UpdateSopRequest request, CurrentUser user) {
        SavedSopEntity entity = findEditable(id, user);
        requireVersion(entity, request.version());
        SopDocument document = request.document().withMetadata(request.document().metadata().unapproved());
        String before = entity.getDocumentJson();
        applyDocument(entity, document, clock.instant());
        if (!sameJson(before, entity.getDocumentJson())) {
            entity.markChanged();
        }
        try {
            SavedSopEntity saved = saveUniqueName(() -> repository.saveAndFlush(entity), entity.getSopName(), user);
            return new SavedVersion(saved.getVersion(), saved.getUpdatedAt(), access.permissions(saved, user).submit());
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new AppException(ErrorCode.SOP_CHANGED, "Concurrent save of SOP " + id, ex);
        }
    }

    /**
     * Sends a draft or rejected SOP to the approver; it is locked until reviewed. Every open review
     * comment needs the owner's reply first.
     */
    @Transactional
    public SavedSop submit(UUID id, long version, CurrentUser user) {
        SavedSopEntity entity = findEditable(id, user);
        requireVersion(entity, version);
        long unanswered = threads.countBySopIdAndResolvedFalseAndAwaitingOwnerTrue(id);
        if (unanswered > 0) {
            throw new AppException(ErrorCode.COMMENTS_UNANSWERED, "SOP " + id + " has " + unanswered + " unanswered threads");
        }
        if (!access.permissions(entity, user).submit()) {
            throw new AppException(ErrorCode.NO_CHANGES, "SOP " + id + " was not changed since it was rejected");
        }
        entity.submit(clock.instant());
        SavedSopEntity saved = repository.saveAndFlush(entity);
        log.info("SOP {} submitted for approval by {}", id, user.email());
        return toSavedSop(saved, user);
    }

    /** A new draft copy of the user's approved or rejected SOP under a new, unique name, without the review. */
    @Transactional
    public SavedSop cloneSop(UUID id, String name, CurrentUser user) {
        SavedSopEntity source = findOwned(id, user);
        if (!access.permissions(source, user).cloneSop()) {
            throw new AppException(ErrorCode.CLONE_NOT_ALLOWED, "SOP " + id + " is " + source.getStatus());
        }
        requireNameAvailable(name, user);
        SopDocument original = fromJson(source.getDocumentJson(), SopDocument.class);
        SopDocument copy = original.withMetadata(original.metadata().unapproved().renamed(name.strip()));
        Instant now = clock.instant();
        SavedSopEntity entity = new SavedSopEntity(UUID.randomUUID(), user.id(), user.email(), access.isAdmin(user),
                source.getVisibility(), source.getTask(), now);
        applyDocument(entity, copy, now);
        entity.setReviewData(source.getSourcesJson(), source.getWarningsJson());
        SavedSopEntity saved = saveUniqueName(() -> repository.saveAndFlush(entity), name, user);
        log.info("SOP {} cloned to {} by {}", id, saved.getId(), user.email());
        return toSavedSop(saved, user);
    }

    /** Public or private; owner only, any status. */
    @Transactional
    public SavedVersion changeVisibility(UUID id, Visibility visibility, CurrentUser user) {
        SavedSopEntity entity = findOwned(id, user);
        entity.setVisibility(visibility, clock.instant());
        SavedSopEntity saved = repository.saveAndFlush(entity);
        log.info("SOP {} is now {} (by {})", id, visibility, user.email());
        return new SavedVersion(saved.getVersion(), saved.getUpdatedAt(), access.permissions(saved, user).submit());
    }

    @Transactional
    public void delete(UUID id, CurrentUser user) {
        SavedSopEntity entity = findOwned(id, user);
        repository.delete(entity);
        log.info("SOP {} deleted by {}", id, user.email());
    }

    /** The approved SOP in the company template. Not approved = SOP_NOT_APPROVED, for everyone. */
    @Transactional(readOnly = true)
    public ExportedFile export(UUID id, ExportFormat format, CurrentUser user) {
        SavedSopEntity entity = findVisible(id, user);
        if (!access.permissions(entity, user).download()) {
            throw new AppException(ErrorCode.SOP_NOT_APPROVED, "SOP " + id + " is " + entity.getStatus());
        }
        log.info("{} export of SOP {} by {}", format, id, user.email());
        return exportService.export(fromJson(entity.getDocumentJson(), SopDocument.class), format);
    }

    SavedSopEntity findVisible(UUID id, CurrentUser user) {
        return repository.findById(id)
                .filter(entity -> access.canView(entity, user))
                .orElseThrow(() -> new AppException(ErrorCode.SOP_NOT_FOUND, "SOP " + id + " not visible to " + user.email()));
    }

    /** For changes: not visible = not found; visible but someone else's = read-only. */
    private SavedSopEntity findOwned(UUID id, CurrentUser user) {
        SavedSopEntity entity = findVisible(id, user);
        if (!access.isOwner(entity, user)) {
            throw new AppException(ErrorCode.SOP_READ_ONLY, "SOP " + id + " belongs to " + entity.getOwnerEmail()
                    + "; " + user.email() + " may only view it");
        }
        return entity;
    }

    private SavedSopEntity findEditable(UUID id, CurrentUser user) {
        SavedSopEntity entity = findOwned(id, user);
        if (!entity.getStatus().editable()) {
            throw new AppException(ErrorCode.SOP_LOCKED, "SOP " + id + " is " + entity.getStatus());
        }
        return entity;
    }

    private static void requireVersion(SavedSopEntity entity, long version) {
        if (entity.getVersion() != version) {
            throw new AppException(ErrorCode.SOP_CHANGED,
                    "SOP " + entity.getId() + " is at version " + entity.getVersion() + ", request was based on " + version);
        }
    }

    /** Runs a save; the unique (owner, name) index turns a duplicate name into SOP_NAME_TAKEN, even under races. */
    private static SavedSopEntity saveUniqueName(Supplier<SavedSopEntity> save, String name, CurrentUser user) {
        try {
            return save.get();
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.SOP_NAME_TAKEN, user.email() + " already has an SOP named '" + name + "'", ex);
        }
    }

    private static Set<SopStatus> only(SopStatus status, Set<SopStatus> allowed) {
        if (status == null) {
            return allowed;
        }
        return allowed.contains(status) ? EnumSet.of(status) : EnumSet.noneOf(SopStatus.class);
    }

    private void applyDocument(SavedSopEntity entity, SopDocument document, Instant now) {
        var metadata = document.metadata();
        entity.setContent(metadata.sopNumber(), metadata.sopName(), metadata.clientName(), toJson(document), now);
    }

    SavedSop toSavedSop(SavedSopEntity e, CurrentUser user) {
        SavedSop.Review review = review(e);
        return new SavedSop(e.getId(), e.getVersion(), e.getTask(),
                fromJson(e.getDocumentJson(), SopDocument.class),
                fromJson(e.getSourcesJson(), SOURCES),
                fromJson(e.getWarningsJson(), WARNINGS),
                e.getOwnerEmail(), e.getVisibility(), access.isOwner(e, user), e.getStatus(), review, e.getSubmittedAt(),
                access.permissions(e, user),
                access.canSeeComments(e, user) ? threads.countBySopIdAndResolvedFalseAndAwaitingOwnerTrue(e.getId()) : 0,
                e.getCreatedAt(), e.getUpdatedAt());
    }

    /** Same content, ignoring formatting and key order. */
    private boolean sameJson(String a, String b) {
        try {
            return objectMapper.readTree(a).equals(objectMapper.readTree(b));
        } catch (JsonProcessingException ex) {
            return false;
        }
    }

    String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialise SOP data", ex);
        }
    }

    <T> T fromJson(String json, Class<T> type) {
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
