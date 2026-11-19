package com.sopgenerator.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.security.SecurityProperties;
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
    private final SopLibraryService service = new SopLibraryService(repository, mapper,
            new SecurityProperties(true, "realm_access.roles", List.of("sop-author", "sop-admin"), "client", "sop-admin"),
            Clock.fixed(Instant.parse("2026-11-05T10:00:00Z"), ZoneOffset.UTC));

    private final CurrentUser alice = new CurrentUser("alice-id", "alice@malomatia.com", "Alice", List.of("sop-author"));
    private final CurrentUser bob = new CurrentUser("bob-id", "bob@malomatia.com", "Bob", List.of("sop-author"));
    private final CurrentUser admin = new CurrentUser("admin-id", "admin@malomatia.com", "Admin", List.of("sop-author", "sop-admin"));

    private SopDocument document() throws Exception {
        return mapper.readValue(DOCUMENT_JSON, SopDocument.class);
    }

    private SavedSopEntity stored(String ownerId) throws Exception {
        return stored(ownerId, false, Visibility.PRIVATE);
    }

    private SavedSopEntity stored(String ownerId, boolean ownerAdmin, Visibility visibility) throws Exception {
        SavedSopEntity entity = new SavedSopEntity(UUID.randomUUID(), ownerId, ownerId + "@x.com", ownerAdmin, visibility,
                "task", Instant.EPOCH);
        entity.setContent("12", "Reset MFA", "Contoso", DOCUMENT_JSON, Instant.EPOCH);
        entity.setReviewData("[]", "[]");
        return entity;
    }

    @Test
    void savesGeneratedSopForItsOwner() throws Exception {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        SavedSop saved = service.saveGenerated(
                new GeneratedSop(document(), List.of(new LearnSearchHit("Doc", "https://learn.microsoft.com/x", "")), List.of("check")),
                "Reset MFA methods", null, alice);

        assertThat(saved.ownerEmail()).isEqualTo("alice@malomatia.com");
        assertThat(saved.document().metadata().sopName()).isEqualTo("Reset MFA");
        assertThat(saved.sources()).hasSize(1);
        assertThat(saved.warnings()).containsExactly("check");
        assertThat(saved.createdAt()).isEqualTo(Instant.parse("2026-11-05T10:00:00Z"));
        assertThat(saved.visibility()).isEqualTo(Visibility.PRIVATE);
        assertThat(saved.mine()).isTrue();
    }

    @Test
    void visibilityRules() throws Exception {
        // owner type, visibility -> [other author, admin]
        assertThat(view(false, Visibility.PRIVATE)).containsExactly(false, true);
        assertThat(view(false, Visibility.PUBLIC)).containsExactly(true, true);
        assertThat(view(true, Visibility.PRIVATE)).containsExactly(false, false);
        assertThat(view(true, Visibility.PUBLIC)).containsExactly(false, true);
        // the owner always sees their own
        SavedSopEntity own = stored("me", true, Visibility.PRIVATE);
        assertThat(SopLibraryService.canView(own, "me", true)).isTrue();
    }

    private java.util.List<Boolean> view(boolean ownerAdmin, Visibility visibility) throws Exception {
        SavedSopEntity sop = stored("owner", ownerAdmin, visibility);
        return java.util.List.of(SopLibraryService.canView(sop, "other-author", false), SopLibraryService.canView(sop, "other-admin", true));
    }

    @Test
    void othersMayViewButNotChange() throws Exception {
        SavedSopEntity alicesSop = stored("alice-id", false, Visibility.PUBLIC);
        when(repository.findById(alicesSop.getId())).thenReturn(Optional.of(alicesSop));

        assertThat(service.get(alicesSop.getId(), bob).mine()).isFalse();
        assertThat(service.get(alicesSop.getId(), alice).mine()).isTrue();
        assertThatThrownBy(() -> service.delete(alicesSop.getId(), bob))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.SOP_READ_ONLY));
        assertThatThrownBy(() -> service.update(alicesSop.getId(), new UpdateSopRequest(document(), 0), admin))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.SOP_READ_ONLY));
        assertThatThrownBy(() -> service.changeVisibility(alicesSop.getId(), Visibility.PRIVATE, admin))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.SOP_READ_ONLY));
    }

    @Test
    void privateSopIsNotFoundForOthers() throws Exception {
        SavedSopEntity adminsPrivate = stored("admin-id", true, Visibility.PRIVATE);
        when(repository.findById(adminsPrivate.getId())).thenReturn(Optional.of(adminsPrivate));
        CurrentUser otherAdmin = new CurrentUser("admin2-id", "a2@x.com", "A2", List.of("sop-author", "sop-admin"));
        assertThatThrownBy(() -> service.get(adminsPrivate.getId(), otherAdmin))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.SOP_NOT_FOUND));
    }

    @Test
    void ownerCanChangeVisibility() throws Exception {
        SavedSopEntity sop = stored("alice-id");
        when(repository.findById(sop.getId())).thenReturn(Optional.of(sop));
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        service.changeVisibility(sop.getId(), Visibility.PUBLIC, alice);
        assertThat(sop.getVisibility()).isEqualTo(Visibility.PUBLIC);
    }

    @Test
    void rejectsEditsBasedOnAnOldVersion() throws Exception {
        SavedSopEntity sop = stored("alice-id");
        when(repository.findById(sop.getId())).thenReturn(Optional.of(sop));

        assertThatThrownBy(() -> service.update(sop.getId(), new UpdateSopRequest(document(), 5), alice))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.SOP_CHANGED));
    }

    @Test
    void listIncludesAShortTaskPreview() throws Exception {
        SavedSopEntity sop = stored("alice-id");
        when(repository.searchOwn(anyString(), anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(sop)));
        assertThat(service.list(alice, "", 0, 10, false).items().get(0).task()).isEqualTo("task");
        assertThat(SavedSopSummary.preview("x".repeat(400))).hasSize(SavedSopSummary.TASK_PREVIEW_LENGTH + 1).endsWith("…");
    }

    @Test
    void mineListsOwnAndEveryoneListsOthersSharedSops() {
        when(repository.searchOwn(anyString(), anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(repository.searchShared(anyString(), org.mockito.ArgumentMatchers.anyBoolean(), anyString(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.list(bob, " MFA ", 0, 10, false);
        verify(repository).searchOwn(eq("bob-id"), eq("mfa"), any(Pageable.class));

        service.list(bob, "", 0, 10, true);
        verify(repository).searchShared(eq("bob-id"), eq(false), eq(""), any(Pageable.class));

        service.list(admin, "", 0, 10, true);
        verify(repository).searchShared(eq("admin-id"), eq(true), eq(""), any(Pageable.class));
    }
}
