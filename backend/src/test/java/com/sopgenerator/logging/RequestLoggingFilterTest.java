package com.sopgenerator.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Test
    void addsRequestIdToLogsAndResponseThenClearsIt() throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/sops"), response,
                (req, res) -> seen.set(MDC.get(LogContext.REQUEST_ID)));

        assertThat(seen.get()).matches("[a-f0-9]{12}");
        assertThat(response.getHeader(LogContext.REQUEST_ID_HEADER)).isEqualTo(seen.get());
        assertThat(MDC.get(LogContext.REQUEST_ID)).isNull();
    }

    @Test
    void keepsValidCallerIdAndReplacesUnsafeOne() throws Exception {
        MockHttpServletRequest valid = new MockHttpServletRequest("GET", "/api/x");
        valid.addHeader(LogContext.REQUEST_ID_HEADER, "abc-12345678");
        MockHttpServletResponse validResponse = new MockHttpServletResponse();
        filter.doFilter(valid, validResponse, (req, res) -> { });
        assertThat(validResponse.getHeader(LogContext.REQUEST_ID_HEADER)).isEqualTo("abc-12345678");

        MockHttpServletRequest unsafe = new MockHttpServletRequest("GET", "/api/x");
        unsafe.addHeader(LogContext.REQUEST_ID_HEADER, "bad\nid injected into logs");
        MockHttpServletResponse unsafeResponse = new MockHttpServletResponse();
        filter.doFilter(unsafe, unsafeResponse, (req, res) -> { });
        assertThat(unsafeResponse.getHeader(LogContext.REQUEST_ID_HEADER)).matches("[a-f0-9]{12}");
    }
}
