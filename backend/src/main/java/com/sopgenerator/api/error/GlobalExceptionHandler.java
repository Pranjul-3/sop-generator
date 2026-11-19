package com.sopgenerator.api.error;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import com.sopgenerator.logging.LogContext;
import org.slf4j.MDC;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps exceptions to RFC 7807 problem responses with a stable {@code code} property. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AppException.class)
    public ProblemDetail handleApp(AppException ex) {
        ErrorCode code = ex.errorCode();
        if (code.status().is5xxServerError()) {
            log.error("{}: {}", code, ex.getMessage(), ex);
        } else {
            log.warn("{}: {}", code, ex.getMessage());
        }
        return problem(code, code.defaultMessage());
    }

    /** A request body field failed validation: say which field and why. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> errors.add(ValidationMessages.of(error)));
        ex.getBindingResult().getGlobalErrors().forEach(error -> errors.add(ValidationMessages.of(error.getObjectName(), error)));
        log.warn("Invalid request body: {}", errors);
        return validationProblem(errors);
    }

    /** A query or path parameter failed validation (e.g. ?name= too long). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleParameterValidation(HandlerMethodValidationException ex) {
        List<String> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String name = result.getMethodParameter().getParameterName();
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                errors.add(error instanceof FieldError field ? ValidationMessages.of(field) : ValidationMessages.of(name, error));
            }
        }
        log.warn("Invalid request parameters: {}", errors);
        return validationProblem(errors);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingParameter(MissingServletRequestParameterException ex) {
        log.warn("Missing request parameter: {}", ex.getParameterName());
        return validationProblem(List.of(FieldLabels.of(ex.getParameterName()) + " is required."));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Invalid request parameter {}: {}", ex.getName(), ex.getValue());
        return validationProblem(List.of(FieldLabels.of(ex.getName()) + " has an invalid value."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadable(HttpMessageNotReadableException ex) {
        log.warn("Unreadable request body: {}", ex.getMessage());
        String detail = ex.getCause() instanceof InvalidFormatException invalid && !invalid.getPath().isEmpty()
                ? FieldLabels.of(invalid.getPath().get(invalid.getPath().size() - 1).getFieldName()) + " has an invalid value."
                : "The request could not be read. Reload the page and try again.";
        return validationProblem(List.of(detail));
    }

    /** VALIDATION_FAILED with the reasons: the first ones as `detail` (shown to the user), all in `errors`. */
    private static ProblemDetail validationProblem(List<String> errors) {
        String detail = ValidationMessages.join(errors);
        ProblemDetail problem = problem(ErrorCode.VALIDATION_FAILED, detail == null ? ErrorCode.VALIDATION_FAILED.defaultMessage() : detail);
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return problem(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.defaultMessage());
    }

    private static ProblemDetail problem(ErrorCode code, String message) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), message);
        problem.setProperty("code", code.name());
        String requestId = MDC.get(LogContext.REQUEST_ID);
        if (requestId != null) {
            problem.setProperty("requestId", requestId);
        }
        return problem;
    }
}
