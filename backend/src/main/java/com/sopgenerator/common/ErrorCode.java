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
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "This user no longer exists."),
    CANNOT_DELETE_SELF(HttpStatus.BAD_REQUEST, "You cannot delete your own account."),
    CANNOT_RESET_SELF(HttpStatus.BAD_REQUEST, "You cannot reset your own password here. Use Account Settings instead."),
    DATE_IN_PAST(HttpStatus.BAD_REQUEST, "Dates cannot be in the past. Choose today or a later date."),
    EFFECTIVE_NEEDS_APPROVAL(HttpStatus.BAD_REQUEST, "An SOP can only take effect once it is approved. Set the approval date first."),
    DATE_ORDER(HttpStatus.BAD_REQUEST, "Check the dates: the owner date must be on or before the approval date, and the effective date on or after it."),
    SOP_NOT_FOUND(HttpStatus.NOT_FOUND, "This SOP does not exist or was deleted."),
    SOP_READ_ONLY(HttpStatus.FORBIDDEN, "Only the owner can change this SOP. You can view and download it."),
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
