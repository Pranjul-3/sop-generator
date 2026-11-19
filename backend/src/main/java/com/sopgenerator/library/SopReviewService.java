package com.sopgenerator.library;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.ReviewProperties;
import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.domain.SopMetadata;
import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.users.Approver;
import com.sopgenerator.users.ApproverRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The approver's side of the workflow. Approving prints the approver's name, designation and the
 * approval date in the SOP (also its effective date); rejecting needs a reason.
 */
@Service
public class SopReviewService {

    private static final Logger log = LoggerFactory.getLogger(SopReviewService.class);

    private final SopLibraryService library;
    private final SavedSopRepository repository;
    private final SopAccess access;
    private final ApproverRegistry approvers;
    private final ReviewProperties settings;
    private final Clock clock;

    @Autowired
    public SopReviewService(SopLibraryService library, SavedSopRepository repository, SopAccess access,
                            ApproverRegistry approvers, ReviewProperties settings) {
        this(library, repository, access, approvers, settings, Clock.systemDefaultZone());
    }

    SopReviewService(SopLibraryService library, SavedSopRepository repository, SopAccess access,
                     ApproverRegistry approvers, ReviewProperties settings, Clock clock) {
        this.library = library;
        this.repository = repository;
        this.access = access;
        this.approvers = approvers;
        this.settings = settings;
        this.clock = clock;
    }

    /** `note` is optional. */
    @Transactional
    public SavedSop approve(UUID id, String note, CurrentUser user) {
        String text = clean(note);
        requireLength(text, 0, settings.approvalNoteMaxChars());
        Approver approver = requireApprover(user);
        SavedSopEntity entity = findSubmitted(id, user);
        SopDocument document = library.fromJson(entity.getDocumentJson(), SopDocument.class);
        SopMetadata approved = document.metadata().approved(
                new SopMetadata.Signatory(approver.fullName(), approver.designation(), null), LocalDate.now(clock));
        entity.review(SopStatus.APPROVED, text, approver.fullName(), library.toJson(document.withMetadata(approved)), Instant.now(clock));
        log.info("SOP {} approved by {}", id, user.email());
        return library.toSavedSop(repository.saveAndFlush(entity), user);
    }

    /** `reason` is required. The owner can then edit and submit again. */
    @Transactional
    public SavedSop reject(UUID id, String reason, CurrentUser user) {
        String text = clean(reason);
        requireLength(text, settings.rejectionReasonMinChars(), settings.rejectionReasonMaxChars());
        Approver approver = requireApprover(user);
        SavedSopEntity entity = findSubmitted(id, user);
        entity.review(SopStatus.REJECTED, text, approver.fullName(), entity.getDocumentJson(), Instant.now(clock));
        log.info("SOP {} rejected by {}", id, user.email());
        return library.toSavedSop(repository.saveAndFlush(entity), user);
    }

    /** The signed-in user must be the registered approver (role and profile). */
    private Approver requireApprover(CurrentUser user) {
        if (!access.isApprover(user)) {
            throw new AppException(ErrorCode.REVIEW_NOT_ALLOWED, user.email() + " is not the approver");
        }
        return approvers.current()
                .filter(approver -> approver.userId().equals(user.id()))
                .orElseThrow(() -> new AppException(ErrorCode.REVIEW_NOT_ALLOWED, user.email() + " has no approver profile"));
    }

    private SavedSopEntity findSubmitted(UUID id, CurrentUser user) {
        SavedSopEntity entity = library.findVisible(id, user);
        if (entity.getStatus() != SopStatus.SUBMITTED) {
            throw new AppException(ErrorCode.SOP_NOT_SUBMITTED, "SOP " + id + " is " + entity.getStatus());
        }
        return entity;
    }

    private static String clean(String text) {
        return text == null ? "" : text.strip();
    }

    private static void requireLength(String text, int min, int max) {
        if (text.length() < min || text.length() > max) {
            throw new AppException(ErrorCode.REVIEW_NOTE_INVALID, "Note length " + text.length() + " not in " + min + ".." + max);
        }
    }
}
