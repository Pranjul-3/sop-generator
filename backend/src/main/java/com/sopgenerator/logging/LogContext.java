package com.sopgenerator.logging;

/** Keys added to every log line of a request (see logback-spring.xml). */
public final class LogContext {

    /** Correlates all log lines of one HTTP request; also returned as the {@code X-Request-Id} header. */
    public static final String REQUEST_ID = "requestId";
    /** Email of the signed-in user, when there is one. */
    public static final String USER = "user";
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    private LogContext() {}
}
