package com.sopgenerator.config;

import com.sopgenerator.logging.OutboundCallLogger;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Builds {@link RestClient}s with explicit connect and read timeouts; every call is logged. */
public final class HttpClientFactory {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private HttpClientFactory() {}

    public static RestClient create(RestClient.Builder builder, String baseUrl, Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(readTimeout);
        return builder.clone().baseUrl(baseUrl).requestFactory(factory)
                .requestInterceptor(new OutboundCallLogger())
                .build();
    }
}
