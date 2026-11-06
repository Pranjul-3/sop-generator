package com.sopgenerator.logging;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.lang.NonNull;

/**
 * Logs every call the backend makes to another service (Keycloak, Microsoft Learn, AI APIs,
 * Gotenberg): method, host, path, status and time. Bodies, headers and query strings are never
 * logged, because they can hold API keys, tokens, passwords or user input.
 * Success is DEBUG (set LOG_LEVEL=DEBUG to see it); 4xx/5xx and network failures are WARN.
 */
public class OutboundCallLogger implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger("com.sopgenerator.outbound");
    private static final int CLIENT_ERROR = 400;

    @Override
    @NonNull
    public ClientHttpResponse intercept(@NonNull HttpRequest request, @NonNull byte[] body,
                                        @NonNull ClientHttpRequestExecution execution) throws IOException {
        String target = request.getMethod() + " " + request.getURI().getHost() + request.getURI().getPath();
        long started = System.nanoTime();
        try {
            ClientHttpResponse response = execution.execute(request, body);
            int status = response.getStatusCode().value();
            long millis = (System.nanoTime() - started) / 1_000_000;
            if (status >= CLIENT_ERROR) {
                log.warn("-> {} : {} in {} ms", target, status, millis);
            } else {
                log.debug("-> {} : {} in {} ms", target, status, millis);
            }
            return response;
        } catch (IOException ex) {
            log.warn("-> {} : failed after {} ms ({})", target, (System.nanoTime() - started) / 1_000_000, ex.toString());
            throw ex;
        }
    }
}
