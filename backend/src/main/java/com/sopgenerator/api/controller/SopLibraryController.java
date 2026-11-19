package com.sopgenerator.api.controller;

import com.sopgenerator.export.ExportFormat;
import com.sopgenerator.library.CloneRequest;
import com.sopgenerator.library.CommentRequests;
import com.sopgenerator.library.CommentThread;
import com.sopgenerator.library.SopCommentService;
import com.sopgenerator.library.CommentsSummary;
import com.sopgenerator.library.CommentsSummaryService;
import com.sopgenerator.library.NameCheck;
import com.sopgenerator.library.ReviewDecision;
import com.sopgenerator.library.SavedSop;
import com.sopgenerator.library.SavedSopPage;
import com.sopgenerator.library.SavedVersion;
import com.sopgenerator.library.SopLibraryService;
import com.sopgenerator.library.SopReviewService;
import com.sopgenerator.library.SopStatus;
import com.sopgenerator.library.SubmitRequest;
import com.sopgenerator.library.UpdateSopRequest;
import com.sopgenerator.library.VisibilityRequest;
import com.sopgenerator.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sops")
@Tag(name = "Saved SOPs", description = "List, open, edit, submit, approve, clone, download and delete saved SOPs")
public class SopLibraryController {

    private final SopLibraryService library;
    private final SopReviewService review;
    private final SopCommentService comments;
    private final CommentsSummaryService summaries;

    public SopLibraryController(SopLibraryService library, SopReviewService review, SopCommentService comments,
                                CommentsSummaryService summaries) {
        this.library = library;
        this.review = review;
        this.comments = comments;
        this.summaries = summaries;
    }

    @GetMapping
    @Operation(summary = "List saved SOPs",
            description = "Newest first. Search matches name, number, client or owner; `status` filters by workflow status. "
                    + "Approver: every submitted, rejected and approved SOP. Others: `everyone=false` your own SOPs; "
                    + "`everyone=true` other people's approved SOPs shared with you.")
    public SavedSopPage list(
            @RequestParam(defaultValue = "") @Size(max = 100) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "false") boolean everyone,
            @RequestParam(required = false) SopStatus status,
            Authentication authentication) {
        return library.list(CurrentUser.from(authentication), search, page, size, everyone, status);
    }

    @GetMapping("/name-check")
    @Operation(summary = "Is this SOP name free?",
            description = "Names are unique per user (case and extra spaces ignored). `exceptId`: the SOP being renamed.")
    public NameCheck nameCheck(@RequestParam @Size(max = 200) String name, @RequestParam(required = false) UUID exceptId,
                               Authentication authentication) {
        return new NameCheck(library.isNameAvailable(name, exceptId, CurrentUser.from(authentication)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Open a saved SOP", description = "Includes its status, the latest review and what you may do with it.")
    public SavedSop get(@PathVariable UUID id, Authentication authentication) {
        return library.get(id, CurrentUser.from(authentication));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Save edits", description = "Drafts and rejected SOPs only. Send the version you loaded; a newer saved version returns 409.")
    public SavedVersion update(@PathVariable UUID id, @Valid @RequestBody UpdateSopRequest request, Authentication authentication) {
        return library.update(id, request, CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit for approval", description = "Owner only, drafts and rejected SOPs. Locks the SOP until it is reviewed.")
    public SavedSop submit(@PathVariable UUID id, @Valid @RequestBody SubmitRequest request, Authentication authentication) {
        return library.submit(id, request.version(), CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve", description = "Approver only. The note is optional. Prints the approver and today's date in the SOP.")
    public SavedSop approve(@PathVariable UUID id, @RequestBody ReviewDecision decision, Authentication authentication) {
        return review.approve(id, decision.note(), CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject", description = "Approver only. The reason is required; the owner can edit and submit again.")
    public SavedSop reject(@PathVariable UUID id, @RequestBody ReviewDecision decision, Authentication authentication) {
        return review.reject(id, decision.note(), CurrentUser.from(authentication));
    }

    @GetMapping("/{id}/threads")
    @Operation(summary = "Review comments", description = "Owner and approver only (others get an empty list). Oldest first.")
    public List<CommentThread> threads(@PathVariable UUID id, Authentication authentication) {
        return comments.list(id, CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/threads")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Comment on a line", description = "Approver only, while the SOP is submitted.")
    public CommentThread startThread(@PathVariable UUID id, @Valid @RequestBody CommentRequests.NewThread request,
                                     Authentication authentication) {
        return comments.start(id, request.anchor(), request.quote(), request.body(), CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/threads/{threadId}/comments")
    @Operation(summary = "Reply in a thread", description = "Owner or approver, while the SOP is submitted or rejected.")
    public CommentThread reply(@PathVariable UUID id, @PathVariable UUID threadId, @RequestBody CommentRequests.Reply request,
                               Authentication authentication) {
        return comments.reply(id, threadId, request.body(), CurrentUser.from(authentication));
    }

    @GetMapping("/{id}/comments-summary")
    @Operation(summary = "AI summary of the review comments (stored)",
            description = "Owner or approver. `offered`: the SOP has more comments than review.summary-after-comments.")
    public CommentsSummary commentsSummary(@PathVariable UUID id, Authentication authentication) {
        return summaries.get(id, CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/comments-summary")
    @Operation(summary = "Summarise the review comments with AI",
            description = "Owner or approver, once offered. The summary is kept and made again only after new comments.")
    public CommentsSummary summarizeComments(@PathVariable UUID id, Authentication authentication) {
        return summaries.summarize(id, CurrentUser.from(authentication));
    }

    @PatchMapping("/{id}/threads/{threadId}")
    @Operation(summary = "Resolve or reopen a thread",
            description = "Resolve: owner or approver (a resolved thread needs no reply). Reopen: approver only.")
    public CommentThread resolve(@PathVariable UUID id, @PathVariable UUID threadId, @RequestBody CommentRequests.Resolve request,
                                 Authentication authentication) {
        return comments.resolve(id, threadId, request.resolved(), CurrentUser.from(authentication));
    }

    @PostMapping("/{id}/clone")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Clone", description = "Owner only, once approved or rejected. Creates a new draft with a new, unique name.")
    public SavedSop cloneSop(@PathVariable UUID id, @Valid @RequestBody CloneRequest request, Authentication authentication) {
        return library.cloneSop(id, request.sopName(), CurrentUser.from(authentication));
    }

    @GetMapping("/{id}/export/{format}")
    @Operation(summary = "Download (docx or pdf)", description = "Approved SOPs only. PDF needs the Gotenberg service.")
    public ResponseEntity<byte[]> export(@PathVariable UUID id, @PathVariable String format, Authentication authentication) {
        return Downloads.of(library.export(id, ExportFormat.from(format), CurrentUser.from(authentication)));
    }

    @PatchMapping("/{id}/visibility")
    @Operation(summary = "Make an SOP public or private", description = "Owner only. Others see it only once approved. Returns the new version.")
    public SavedVersion changeVisibility(@PathVariable UUID id, @Valid @RequestBody VisibilityRequest request,
                                        Authentication authentication) {
        return library.changeVisibility(id, request.visibility(), CurrentUser.from(authentication));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a saved SOP")
    public void delete(@PathVariable UUID id, Authentication authentication) {
        library.delete(id, CurrentUser.from(authentication));
    }
}
