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
        SavedSopEntity entity = new SavedSopEntity(UUID.randomUUID(), ownerId, ownerId + "@x.com", "task", Instant.EPOCH);
        entity.setContent("12", "Reset MFA", "Contoso", DOCUMENT_JSON, Instant.EPOCH);
        entity.setReviewData("[]", "[]");
        return entity;
    }

    @Test
    void savesGeneratedSopForItsOwner() throws Exception {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        SavedSop saved = service.saveGenerated(
                new GeneratedSop(document(), List.of(new LearnSearchHit("Doc", "https://learn.microsoft.com/x", "")), List.of("check")),
                "Reset MFA methods", alice);

        assertThat(saved.ownerEmail()).isEqualTo("alice@malomatia.com");
        assertThat(saved.document().metadata().sopName()).isEqualTo("Reset MFA");
        assertThat(saved.sources()).hasSize(1);
        assertThat(saved.warnings()).containsExactly("check");
        assertThat(saved.createdAt()).isEqualTo(Instant.parse("2026-11-05T10:00:00Z"));
    }

    @Test
    void othersCannotSeeAnSopButAdminsCan() throws Exception {
        SavedSopEntity alicesSop = stored("alice-id");
        when(repository.findById(alicesSop.getId())).thenReturn(Optional.of(alicesSop));

        assertThat(service.get(alicesSop.getId(), alice).task()).isEqualTo("task");
        assertThat(service.get(alicesSop.getId(), admin).task()).isEqualTo("task");
        assertThatThrownBy(() -> service.get(alicesSop.getId(), bob))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.SOP_NOT_FOUND));
        assertThatThrownBy(() -> service.delete(alicesSop.getId(), bob)).isInstanceOf(AppException.class);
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
    void listsOwnSopsUnlessAdminAsksForEveryone() {
        when(repository.searchOwn(anyString(), anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(repository.searchAll(anyString(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        service.list(bob, " MFA ", 0, 10, true);
        verify(repository).searchOwn(eq("bob-id"), eq("mfa"), any(Pageable.class));

        service.list(admin, "", 0, 10, true);
        verify(repository).searchAll(eq(""), any(Pageable.class));
    }
}
