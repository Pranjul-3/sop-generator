package com.sopgenerator.common;

import org.springframework.http.HttpStatus;

/** Stable error codes returned to clients, with their HTTP status and default message. */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "The request is invalid."),
    LEARN_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "Microsoft Learn could not be reached. Try again shortly."),
    NO_SOURCES_FOUND(HttpStatus.UNPROCESSABLE_ENTITY, "No Microsoft Learn content was found for this context. Try different wording."),
    AI_PROVIDER_FAILED(HttpStatus.BAD_GATEWAY, "The AI provider failed to generate the SOP. Try again."),
    AI_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "The AI service's usage limit was reached. Wait a minute and try again."),
    AI_RESPONSE_INVALID(HttpStatus.BAD_GATEWAY, "The AI returned content in an unexpected format. Try again."),
    AI_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "The AI provider is not configured on the server."),
    EXPORT_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "The document could not be created."),
    PDF_CONVERTER_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "The PDF converter is not running. DOCX export still works."),
    USER_ALREADY_EXISTS(HttpStatus.CONFLICT, "A user with this email already exists."),
    APPROVER_EXISTS(HttpStatus.CONFLICT, "There is already an approver. Delete the current approver first."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "This user no longer exists."),
    CANNOT_DELETE_SELF(HttpStatus.BAD_REQUEST, "You cannot delete your own account."),
    CANNOT_RESET_SELF(HttpStatus.BAD_REQUEST, "You cannot reset your own password here. Use Account Settings instead."),
    DATE_IN_PAST(HttpStatus.BAD_REQUEST, "Dates cannot be in the past. Choose today or a later date."),
    EFFECTIVE_NEEDS_APPROVAL(HttpStatus.BAD_REQUEST, "An SOP can only take effect once it is approved. Set the approval date first."),
    DATE_ORDER(HttpStatus.BAD_REQUEST, "Check the dates: the owner date must be on or before the approval date, and the effective date on or after it."),
    SOP_NOT_FOUND(HttpStatus.NOT_FOUND, "This SOP does not exist or was deleted."),
    SOP_READ_ONLY(HttpStatus.FORBIDDEN, "Only the owner can change this SOP. You can view and download it."),
    SOP_NAME_TAKEN(HttpStatus.CONFLICT, "You already have an SOP with this name. Choose another name."),
    SOP_LOCKED(HttpStatus.CONFLICT, "This SOP can't be edited now: it is waiting for approval or already approved. Clone it to make changes."),
    SOP_NOT_SUBMITTED(HttpStatus.CONFLICT, "This SOP is not waiting for approval (it may have been reviewed already). Reload to see its status."),
    SOP_NOT_APPROVED(HttpStatus.FORBIDDEN, "Download is available once the SOP is approved."),
    REVIEW_NOT_ALLOWED(HttpStatus.FORBIDDEN, "Only the approver can approve or reject SOPs."),
    REVIEW_NOTE_INVALID(HttpStatus.BAD_REQUEST, "Check the length of the reason or note."),
    COMMENTS_UNANSWERED(HttpStatus.CONFLICT, "Reply to every open comment before submitting the SOP again."),
    COMMENT_NOT_ALLOWED(HttpStatus.FORBIDDEN, "You can't comment on this SOP now."),
    COMMENT_INVALID(HttpStatus.BAD_REQUEST, "Write a comment (check its length)."),
    SUMMARY_NOT_NEEDED(HttpStatus.CONFLICT, "There are not enough comments yet for a summary."),
    THREAD_NOT_FOUND(HttpStatus.NOT_FOUND, "This comment thread no longer exists."),
    NO_CHANGES(HttpStatus.CONFLICT, "No changes found. Change the SOP before submitting it again."),
    CLONE_NOT_ALLOWED(HttpStatus.CONFLICT, "An SOP can be cloned once it is approved or rejected."),
    SOP_CHANGED(HttpStatus.CONFLICT, "This SOP was changed somewhere else (another tab?). Reload it to see the latest version."),
    USER_DIRECTORY_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "User management is not available. Check the login server."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus status() {
        return status;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
