package com.sopgenerator.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs first on every request: gives it a request ID (kept from the caller's
 * {@code X-Request-Id} header when valid), puts the ID on every log line, returns it in the
 * response, and logs one summary line when the request finishes.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{8,64}");
    private static final int ID_LENGTH = 12;
    private static final int SERVER_ERROR = 500;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String requestId = requestId(request.getHeader(LogContext.REQUEST_ID_HEADER));
        MDC.put(LogContext.REQUEST_ID, requestId);
        response.setHeader(LogContext.REQUEST_ID_HEADER, requestId);
        long started = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            logSummary(request, response.getStatus(), (System.nanoTime() - started) / 1_000_000);
            MDC.clear();
        }
    }

    /** Health checks and API docs would flood the log. */
    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator") || path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }

    private static void logSummary(HttpServletRequest request, int status, long millis) {
        String line = "{} {} -> {} in {} ms";
        if (status >= SERVER_ERROR) {
            log.warn(line, request.getMethod(), request.getRequestURI(), status, millis);
        } else if ("OPTIONS".equals(request.getMethod())) {
            log.debug(line, request.getMethod(), request.getRequestURI(), status, millis);
        } else {
            log.info(line, request.getMethod(), request.getRequestURI(), status, millis);
        }
    }

    private static String requestId(String fromCaller) {
        if (fromCaller != null && SAFE_ID.matcher(fromCaller).matches()) {
            return fromCaller;
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, ID_LENGTH);
    }
}
