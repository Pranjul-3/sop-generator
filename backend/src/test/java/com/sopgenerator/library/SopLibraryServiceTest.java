package com.sopgenerator.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.config.ReviewProperties;
import com.sopgenerator.export.SopExportService;
import com.sopgenerator.security.SecurityProperties;
import com.sopgenerator.users.Approver;
import com.sopgenerator.users.ApproverRegistry;
import java.time.LocalDate;
import java.util.EnumSet;
import com.sopgenerator.sop.GeneratedSop;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

class SopLibraryServiceTest {

    private static final String DOCUMENT_JSON = """
            {"metadata":{"sopName":"Reset MFA","sopNumber":"12","clientName":"Contoso","issue":"1.0",
             "effectiveDate":"2026-11-05","classification":"Internal",
             "owner":{"name":"","title":"","date":null},"approver":{"name":"","title":"","date":null},"revisions":[]},
             "content":{"purpose":["Why"],"scope":{"appliesTo":[],"doesNotApplyTo":[]},"definitions":[],"responsibilities":[],
             "healthSafety":[],"equipment":[],"training":[],"access":[],"timeframe":[],
             "procedure":[{"title":"Steps","steps":[{"text":"Do it","substeps":[],"caution":null}]}],
             "qualityControl":[],"deviations":[],"metrics":[],"forms":[],"references":[]}}
            """;

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final SavedSopRepository repository = mock(SavedSopRepository.class);
    private final SopExportService exportService = mock(SopExportService.class);
    private final ApproverRegistry approvers = mock(ApproverRegistry.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-05T10:00:00Z"), ZoneOffset.UTC);
    private final SopAccess access = new SopAccess(new SecurityProperties(true, "realm_access.roles",
            List.of("sop-author", "sop-admin", "sop-approver"), "client", "sop-admin", List.of("sop-author", "sop-admin"),
            "sop-approver"));
    private final SopThreadRepository threads = mock(SopThreadRepository.class);
    private final SopCommentRepository comments = mock(SopCommentRepository.class);
    private final SopLibraryService service = new SopLibraryService(repository, mapper, access, exportService, threads, clock);
    private final SopCommentService commentService = new SopCommentService(service, access, threads, comments,
            new ReviewProperties(10, 1000, 1000, 2000, 10), clock);
    private final SopReviewService review = new SopReviewService(service, repository, access, approvers,
            new ReviewProperties(10, 1000, 1000, 2000, 10), clock);

    private final CurrentUser alice = new CurrentUser("alice-id", "alice@malomatia.com", "Alice", List.of("sop-author"));
    private final CurrentUser bob = new CurrentUser("bob-id", "bob@malomatia.com", "Bob", List.of("sop-author"));
    private final CurrentUser admin = new CurrentUser("admin-id", "admin@malomatia.com", "Admin", List.of("sop-author", "sop-admin"));
    private final CurrentUser sara = new CurrentUser("sara-id", "sara@malomatia.com", "Sara", List.of("sop-approver"));

    private SopDocument document() throws Exception {
        return mapper.readValue(DOCUMENT_JSON, SopDocument.class);
    }

    private SavedSopEntity stored(String ownerId, boolean ownerAdmin, Visibility visibility, SopStatus status) {
        SavedSopEntity entity = new SavedSopEntity(UUID.randomUUID(), ownerId, ownerId + "@x.com", ownerAdmin, visibility,
                "task", Instant.EPOCH);
        entity.setContent("12", "Reset MFA", "Contoso", canonicalJson(), Instant.EPOCH);
        entity.setReviewData("[]", "[]");
        if (status != SopStatus.DRAFT) {
            entity.submit(Instant.EPOCH);
        }
        if (status == SopStatus.APPROVED || status == SopStatus.REJECTED) {
            entity.review(status, "note", "Sara Khan", canonicalJson(), Instant.EPOCH);
        }
        when(repository.findById(entity.getId())).thenReturn(Optional.of(entity));
        return entity;
    }

    /** The document as the app stores it (serialised by the app itself). */
    private String canonicalJson() {
        try {
            SopDocument doc = document();
            return mapper.writeValueAsString(doc.withMetadata(doc.metadata().unapproved())); // not approved yet
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private SavedSopEntity draft(String ownerId) {
        return stored(ownerId, false, Visibility.PRIVATE, SopStatus.DRAFT);
    }

    private static void fails(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(code));
    }

    private void saveReturnsEntity() {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void savesGeneratedSopAsPrivateDraft() throws Exception {
        saveReturnsEntity();
        SavedSop saved = service.saveGenerated(
                new GeneratedSop(document(), List.of(new LearnSearchHit("Doc", "https://learn.microsoft.com/x", "")), List.of("check")),
                "Reset MFA methods", null, alice);

        assertThat(saved.ownerEmail()).isEqualTo("alice@malomatia.com");
        assertThat(saved.sources()).hasSize(1);
        assertThat(saved.warnings()).containsExactly("check");
        assertThat(saved.visibility()).isEqualTo(Visibility.PRIVATE);
        assertThat(saved.status()).isEqualTo(SopStatus.DRAFT);
        assertThat(saved.permissions()).isEqualTo(new SopAccess.Permissions(true, true, false, false, false, true, true, false, false));
    }

    @Test
    void whoSeesWhat() {
        // [owner, approver, other author, admin]
        assertThat(view(false, Visibility.PUBLIC, SopStatus.DRAFT)).containsExactly(true, false, false, false);
        assertThat(view(false, Visibility.PUBLIC, SopStatus.SUBMITTED)).containsExactly(true, true, false, false);
        assertThat(view(false, Visibility.PRIVATE, SopStatus.REJECTED)).containsExactly(true, true, false, false);
        assertThat(view(false, Visibility.PRIVATE, SopStatus.APPROVED)).containsExactly(true, true, false, false);
        assertThat(view(false, Visibility.PUBLIC, SopStatus.APPROVED)).containsExactly(true, true, true, true);
        assertThat(view(true, Visibility.PUBLIC, SopStatus.APPROVED)).containsExactly(true, true, false, true);
    }

    private List<Boolean> view(boolean ownerAdmin, Visibility visibility, SopStatus status) {
        SavedSopEntity sop = stored("alice-id", ownerAdmin, visibility, status);
        CurrentUser owner = ownerAdmin ? new CurrentUser("alice-id", "a@x.com", "A", List.of("sop-author", "sop-admin")) : alice;
        return List.of(access.canView(sop, owner), access.canView(sop, sara), access.canView(sop, bob), access.canView(sop, admin));
    }

    @Test
    void othersMayViewApprovedButNotChange() throws Exception {
        SavedSopEntity sop = stored("alice-id", false, Visibility.PUBLIC, SopStatus.APPROVED);

        assertThat(service.get(sop.getId(), bob).mine()).isFalse();
        fails(() -> service.delete(sop.getId(), bob), ErrorCode.SOP_READ_ONLY);
        fails(() -> service.update(sop.getId(), new UpdateSopRequest(document(), 0), admin), ErrorCode.SOP_READ_ONLY);
        fails(() -> service.changeVisibility(sop.getId(), Visibility.PRIVATE, admin), ErrorCode.SOP_READ_ONLY);
        fails(() -> service.cloneSop(sop.getId(), "Copy", bob), ErrorCode.SOP_READ_ONLY);
    }

    @Test
    void onlyDraftsAndRejectedSopsCanBeEditedOrSubmitted() throws Exception {
        saveReturnsEntity();
        SavedSopEntity submitted = stored("alice-id", false, Visibility.PRIVATE, SopStatus.SUBMITTED);
        SavedSopEntity approved = stored("alice-id", false, Visibility.PRIVATE, SopStatus.APPROVED);
        fails(() -> service.update(submitted.getId(), new UpdateSopRequest(document(), submitted.getVersion()), alice), ErrorCode.SOP_LOCKED);
        fails(() -> service.update(approved.getId(), new UpdateSopRequest(document(), approved.getVersion()), alice), ErrorCode.SOP_LOCKED);
        fails(() -> service.submit(approved.getId(), approved.getVersion(), alice), ErrorCode.SOP_LOCKED);

        // A rejected SOP goes back only after a change.
        SavedSopEntity rejected = stored("alice-id", false, Visibility.PRIVATE, SopStatus.REJECTED);
        fails(() -> service.submit(rejected.getId(), rejected.getVersion(), alice), ErrorCode.NO_CHANGES);
        SavedVersion unchanged = service.update(rejected.getId(), new UpdateSopRequest(document(), rejected.getVersion()), alice);
        assertThat(unchanged.canSubmit()).as("saving the same content is not a change").isFalse();
        SopDocument edited = document().withMetadata(document().metadata().renamed("Reset MFA v2"));
        assertThat(service.update(rejected.getId(), new UpdateSopRequest(edited, rejected.getVersion()), alice).canSubmit()).isTrue();
        assertThat(service.submit(rejected.getId(), rejected.getVersion(), alice).status()).isEqualTo(SopStatus.SUBMITTED);
    }

    @Test
    void savedEditsCannotSetApprovalDetails() throws Exception {
        saveReturnsEntity();
        SavedSopEntity sop = draft("alice-id");
        SopDocument forged = document().withMetadata(document().metadata()
                .approved(new com.sopgenerator.domain.SopMetadata.Signatory("Me", "Boss", null), LocalDate.of(2026, 11, 6)));
        service.update(sop.getId(), new UpdateSopRequest(forged, sop.getVersion()), alice);

        SopDocument stored = mapper.readValue(sop.getDocumentJson(), SopDocument.class);
        assertThat(stored.metadata().approver().name()).isEmpty();
        assertThat(stored.metadata().effectiveDate()).isNull();
    }

    @Test
    void rejectsEditsBasedOnAnOldVersion() throws Exception {
        SavedSopEntity sop = draft("alice-id");
        fails(() -> service.update(sop.getId(), new UpdateSopRequest(document(), 5), alice), ErrorCode.SOP_CHANGED);
        fails(() -> service.submit(sop.getId(), 5, alice), ErrorCode.SOP_CHANGED);
    }

    @Test
    void approverApprovesWithOptionalNoteAndPrintsTheApproval() throws Exception {
        saveReturnsEntity();
        when(approvers.current()).thenReturn(Optional.of(new Approver("sara-id", "sara@malomatia.com", "Sara Khan", "Quality Manager")));
        SavedSopEntity sop = stored("alice-id", false, Visibility.PRIVATE, SopStatus.SUBMITTED);

        SavedSop approved = review.approve(sop.getId(), null, sara);

        assertThat(approved.status()).isEqualTo(SopStatus.APPROVED);
        assertThat(approved.review().note()).isEmpty();
        assertThat(approved.review().reviewedBy()).isEqualTo("Sara Khan");
        assertThat(approved.document().metadata().approver().name()).isEqualTo("Sara Khan");
        assertThat(approved.document().metadata().approver().title()).isEqualTo("Quality Manager");
        assertThat(approved.document().metadata().approver().date()).isEqualTo(LocalDate.of(2026, 11, 5));
        assertThat(approved.document().metadata().effectiveDate()).isEqualTo(LocalDate.of(2026, 11, 5));
        assertThat(approved.permissions().download()).isTrue();
        fails(() -> review.approve(sop.getId(), "again", sara), ErrorCode.SOP_NOT_SUBMITTED);
    }

    @Test
    void rejectionNeedsAReasonOfTheConfiguredLength() {
        saveReturnsEntity();
        when(approvers.current()).thenReturn(Optional.of(new Approver("sara-id", "sara@malomatia.com", "Sara Khan", "QA")));
        SavedSopEntity sop = stored("alice-id", false, Visibility.PRIVATE, SopStatus.SUBMITTED);

        fails(() -> review.reject(sop.getId(), "  ", sara), ErrorCode.REVIEW_NOTE_INVALID);
        fails(() -> review.reject(sop.getId(), "too short", sara), ErrorCode.REVIEW_NOTE_INVALID);
        SavedSop rejected = review.reject(sop.getId(), "Step 3 is missing the admin portal link.", sara);
        assertThat(rejected.status()).isEqualTo(SopStatus.REJECTED);
        assertThat(rejected.review().note()).isEqualTo("Step 3 is missing the admin portal link.");
    }

    @Test
    void onlyTheApproverReviews() {
        SavedSopEntity sop = stored("alice-id", false, Visibility.PUBLIC, SopStatus.SUBMITTED);
        fails(() -> review.approve(sop.getId(), null, admin), ErrorCode.REVIEW_NOT_ALLOWED);
        // The approver role without the registered profile is not enough either.
        when(approvers.current()).thenReturn(Optional.empty());
        fails(() -> review.approve(sop.getId(), null, sara), ErrorCode.REVIEW_NOT_ALLOWED);
    }

    @Test
    void downloadOnlyOnceApproved() {
        SavedSopEntity sop = draft("alice-id");
        fails(() -> service.export(sop.getId(), com.sopgenerator.export.ExportFormat.PDF, alice), ErrorCode.SOP_NOT_APPROVED);
        verify(exportService, never()).export(any(), any());

        SavedSopEntity approved = stored("alice-id", false, Visibility.PRIVATE, SopStatus.APPROVED);
        service.export(approved.getId(), com.sopgenerator.export.ExportFormat.PDF, sara);
        verify(exportService).export(any(), eq(com.sopgenerator.export.ExportFormat.PDF));
    }

    @Test
    void cloneOnlyOnceApprovedOrRejected() {
        SavedSopEntity draft = draft("alice-id");
        SavedSopEntity submitted = stored("alice-id", false, Visibility.PRIVATE, SopStatus.SUBMITTED);
        fails(() -> service.cloneSop(draft.getId(), "Copy", alice), ErrorCode.CLONE_NOT_ALLOWED);
        fails(() -> service.cloneSop(submitted.getId(), "Copy", alice), ErrorCode.CLONE_NOT_ALLOWED);
        saveReturnsEntity();
        SavedSopEntity rejected = stored("alice-id", false, Visibility.PRIVATE, SopStatus.REJECTED);
        assertThat(service.cloneSop(rejected.getId(), "Copy", alice).status()).isEqualTo(SopStatus.DRAFT);
    }

    @Test
    void cloneIsANewDraftWithTheNewName() throws Exception {
        saveReturnsEntity();
        SavedSopEntity approved = stored("alice-id", false, Visibility.PUBLIC, SopStatus.APPROVED);

        SavedSop copy = service.cloneSop(approved.getId(), " Reset MFA (Copy) ", alice);

        assertThat(copy.id()).isNotEqualTo(approved.getId());
        assertThat(copy.status()).isEqualTo(SopStatus.DRAFT);
        assertThat(copy.review()).isNull();
        assertThat(copy.document().metadata().sopName()).isEqualTo("Reset MFA (Copy)");
        assertThat(copy.document().metadata().approver().name()).isEmpty();
        assertThat(copy.visibility()).isEqualTo(Visibility.PUBLIC);
    }

    @Test
    void namesAreUniquePerOwnerIgnoringCaseAndSpaces() {
        when(repository.existsByOwnerIdAndNameKey("alice-id", "reset mfa")).thenReturn(true);
        assertThat(service.isNameAvailable("  Reset   MFA ", null, alice)).isFalse();
        assertThat(service.isNameAvailable("Reset MFA 2", null, alice)).isTrue();
        assertThat(service.isNameAvailable(" ", null, alice)).isFalse();
        fails(() -> service.requireNameAvailable("RESET MFA", alice), ErrorCode.SOP_NAME_TAKEN);
        assertThat(SopNames.key("  Reset \t MFA ")).isEqualTo("reset mfa");
    }

    @Test
    void duplicateNameRaceIsReportedAsNameTaken() throws Exception {
        when(repository.saveAndFlush(any())).thenThrow(new org.springframework.dao.DataIntegrityViolationException("saved_sop_owner_name"));
        fails(() -> service.saveGenerated(new GeneratedSop(document(), List.of(), List.of()), "task", null, alice), ErrorCode.SOP_NAME_TAKEN);
    }

    @Test
    void listsFollowTheRoles() {
        when(repository.searchOwn(anyString(), any(), anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(repository.searchShared(anyString(), anyBoolean(), anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(repository.searchForApprover(any(), anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        service.list(bob, " MFA ", 0, 10, false, SopStatus.REJECTED);
        verify(repository).searchOwn(eq("bob-id"), eq(EnumSet.of(SopStatus.REJECTED)), eq("mfa"), any(Pageable.class));

        service.list(admin, "", 0, 10, true, null);
        verify(repository).searchShared(eq("admin-id"), eq(true), eq(""), any(Pageable.class));

        service.list(sara, "", 0, 10, false, null);
        verify(repository).searchForApprover(eq(EnumSet.of(SopStatus.SUBMITTED, SopStatus.REJECTED, SopStatus.APPROVED)), eq(""), any(Pageable.class));
        // The approver never sees drafts, even when asking for them.
        service.list(sara, "", 0, 10, false, SopStatus.DRAFT);
        verify(repository).searchForApprover(eq(EnumSet.noneOf(SopStatus.class)), eq(""), any(Pageable.class));
    }

    @Test
    void listIncludesAShortTaskPreviewAndStatus() {
        SavedSopEntity sop = draft("alice-id");
        when(repository.searchOwn(anyString(), any(), anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(sop)));
        SavedSopSummary row = service.list(alice, "", 0, 10, false, null).items().get(0);
        assertThat(row.task()).isEqualTo("task");
        assertThat(row.status()).isEqualTo(SopStatus.DRAFT);
        assertThat(SavedSopSummary.preview("x".repeat(400))).hasSize(SavedSopSummary.TASK_PREVIEW_LENGTH + 1).endsWith("…");
    }

    private void threadsSave() {
        when(threads.save(any())).thenAnswer(call -> call.getArgument(0));
        when(comments.save(any())).thenAnswer(call -> call.getArgument(0));
        when(comments.findByThreadIdInOrderByCreatedAt(any())).thenReturn(List.of());
    }

    @Test
    void approverCommentsOnSubmittedSopsOnly() {
        threadsSave();
        SavedSopEntity submitted = stored("alice-id", false, Visibility.PRIVATE, SopStatus.SUBMITTED);
        CommentThread thread = commentService.start(submitted.getId(), "procedure:0:2", "Open the portal", "Which portal?", sara);
        assertThat(thread.anchor()).isEqualTo("procedure:0:2");
        assertThat(thread.awaitingOwner()).isTrue();

        // The owner cannot start threads; nobody comments on drafts or approved SOPs; others never see comments.
        fails(() -> commentService.start(submitted.getId(), "purpose", "", "Note", alice), ErrorCode.COMMENT_NOT_ALLOWED);
        SavedSopEntity approved = stored("alice-id", false, Visibility.PUBLIC, SopStatus.APPROVED);
        fails(() -> commentService.start(approved.getId(), "purpose", "", "Note", sara), ErrorCode.COMMENT_NOT_ALLOWED);
        assertThat(commentService.list(approved.getId(), bob)).isEmpty();
        fails(() -> commentService.start(submitted.getId(), "purpose", "", " ", sara), ErrorCode.COMMENT_INVALID);
        fails(() -> commentService.start(submitted.getId(), "purpose", "", "x".repeat(2001), sara), ErrorCode.COMMENT_INVALID);
    }

    @Test
    void ownerRepliesWhileRejectedAndThatUnblocksSubmit() {
        threadsSave();
        SavedSopEntity rejected = stored("alice-id", false, Visibility.PRIVATE, SopStatus.REJECTED);
        SopThreadEntity thread = new SopThreadEntity(UUID.randomUUID(), rejected.getId(), "purpose:1", "Why", Instant.EPOCH);
        when(threads.findById(thread.getId())).thenReturn(Optional.of(thread));
        when(threads.countBySopIdAndResolvedFalseAndAwaitingOwnerTrue(rejected.getId())).thenReturn(1L);
        fails(() -> service.submit(rejected.getId(), rejected.getVersion(), alice), ErrorCode.COMMENTS_UNANSWERED);

        CommentThread answered = commentService.reply(rejected.getId(), thread.getId(), "Added the portal link.", alice);
        assertThat(answered.awaitingOwner()).isFalse();
        // The approver answers back: the owner has to reply again.
        assertThat(commentService.reply(rejected.getId(), thread.getId(), "Thanks, and step 4?", sara).awaitingOwner()).isTrue();

        // Bob (not the owner, not the approver) cannot even see this SOP.
        fails(() -> commentService.reply(rejected.getId(), thread.getId(), "Hi", bob), ErrorCode.SOP_NOT_FOUND);
    }

    @Test
    void resolvedThreadsTakeNoReplies() {
        threadsSave();
        SavedSopEntity submitted = stored("alice-id", false, Visibility.PRIVATE, SopStatus.SUBMITTED);
        SopThreadEntity thread = new SopThreadEntity(UUID.randomUUID(), submitted.getId(), "purpose", "", Instant.EPOCH);
        when(threads.findById(thread.getId())).thenReturn(Optional.of(thread));

        // Both sides may resolve; only the approver may reopen.
        assertThat(commentService.resolve(submitted.getId(), thread.getId(), true, alice).resolved()).isTrue();
        fails(() -> commentService.reply(submitted.getId(), thread.getId(), "More", sara), ErrorCode.COMMENT_NOT_ALLOWED);
        fails(() -> commentService.resolve(submitted.getId(), thread.getId(), false, alice), ErrorCode.COMMENT_NOT_ALLOWED);
        assertThat(commentService.resolve(submitted.getId(), thread.getId(), false, sara).resolved()).isFalse();
        assertThat(commentService.resolve(submitted.getId(), thread.getId(), true, sara).resolved()).isTrue();
    }

    private CommentsSummaryService summaries(java.util.concurrent.atomic.AtomicInteger calls) {
        com.sopgenerator.ai.AiProvider ai = request -> {
            calls.incrementAndGet();
            assertThat(request.userPrompt()).contains("Line: Why").contains("[Approver] Q0").contains("[Author] A0");
            return "- The approver asked for the portal link.\n- The author added it.";
        };
        return new CommentsSummaryService(commentService, repository, new ReviewProperties(10, 1000, 1000, 2000, 3), ai,
                new org.springframework.core.io.ByteArrayResource("prompt".getBytes()));
    }

    /** `pairs` approver/author comment pairs, spread over two threads. */
    private void commentsOn(SavedSopEntity sop, int pairs) {
        SopThreadEntity first = new SopThreadEntity(UUID.randomUUID(), sop.getId(), "purpose:0", "Why", Instant.EPOCH);
        SopThreadEntity second = new SopThreadEntity(UUID.randomUUID(), sop.getId(), "scope", "", Instant.EPOCH);
        when(threads.findBySopIdOrderByCreatedAt(sop.getId())).thenReturn(List.of(first, second));
        List<SopCommentEntity> list = new java.util.ArrayList<>();
        for (int i = 0; i < pairs; i++) {
            UUID thread = i % 2 == 0 ? first.getId() : second.getId();
            list.add(new SopCommentEntity(UUID.randomUUID(), thread, "sara-id", "Sara", false, "Q" + i, Instant.EPOCH));
            list.add(new SopCommentEntity(UUID.randomUUID(), thread, "alice-id", "Alice", true, "A" + i, Instant.EPOCH));
        }
        when(comments.findByThreadIdInOrderByCreatedAt(any())).thenAnswer(call -> List.copyOf(list));
    }

    @Test
    void summarisesAllCommentsOfAnSopOnceTheyAreManyAndOnlyAgainAfterNewOnes() {
        saveReturnsEntity();
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        SavedSopEntity sop = stored("alice-id", false, Visibility.PRIVATE, SopStatus.REJECTED);
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        CommentsSummaryService service = summaries(calls);

        commentsOn(sop, 1); // 2 comments, limit 3: not offered yet
        assertThat(service.get(sop.getId(), alice).offered()).isFalse();
        fails(() -> service.summarize(sop.getId(), alice), ErrorCode.SUMMARY_NOT_NEEDED);

        commentsOn(sop, 2); // 4 comments across two threads
        CommentsSummary summary = service.summarize(sop.getId(), sara);
        assertThat(summary.summary()).startsWith("- The approver");
        assertThat(summary.current()).isTrue();
        assertThat(summary.commentCount()).isEqualTo(4);
        service.summarize(sop.getId(), alice);
        assertThat(calls.get()).isEqualTo(1); // stored summary reused

        commentsOn(sop, 3); // new comments: outdated until summarised again
        assertThat(service.get(sop.getId(), alice).current()).isFalse();

        fails(() -> service.get(sop.getId(), bob), ErrorCode.SOP_NOT_FOUND);
    }
}
