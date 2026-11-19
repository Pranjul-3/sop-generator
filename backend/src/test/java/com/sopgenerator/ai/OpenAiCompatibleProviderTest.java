package com.sopgenerator.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sopgenerator.ai.providers.OpenAiCompatibleProvider;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.AiProperties;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Runs the provider against a fake OpenAI-compatible server. */
class OpenAiCompatibleProviderTest {

    private HttpServer server;
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final AtomicReference<String> lastAuth = new AtomicReference<>();
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String reply = "";

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            lastPath.set(exchange.getRequestURI().getPath());
            lastAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private OpenAiCompatibleProvider provider(String apiKey) {
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta/openai/";
        AiProperties properties = new AiProperties("openai-compatible", Duration.ofSeconds(5), null, null,
                new AiProperties.OpenAiCompatible(baseUrl, apiKey, "test-model", java.util.List.of(), 1000, true, 0, "quick-model", 200));
        return new OpenAiCompatibleProvider(properties, RestClient.builder());
    }

    @Test
    void sendsChatCompletionAndReturnsText() {
        reply = "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"{\\\"ok\\\":true}\"}}]}";
        String text = provider("secret-key").complete(new AiRequest("SYSTEM", "USER"));

        assertThat(text).isEqualTo("{\"ok\":true}");
        assertThat(lastPath.get()).isEqualTo("/v1beta/openai/chat/completions");
        assertThat(lastAuth.get()).isEqualTo("Bearer secret-key");
        assertThat(lastBody.get()).contains("\"model\":\"test-model\"", "\"role\":\"system\"", "SYSTEM",
                "\"role\":\"user\"", "USER", "json_object");
    }

    @Test
    void omitsAuthHeaderWhenNoKey() {
        reply = "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"hi\"}}]}";
        provider("").complete(new AiRequest("S", "U"));
        assertThat(lastAuth.get()).isNull();
    }

    @Test
    void mapsRateLimitTo429Error() {
        status = 429;
        reply = "{\"error\":{\"message\":\"quota\"}}";
        assertThatThrownBy(() -> provider("k").complete(new AiRequest("S", "U")))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.AI_RATE_LIMITED));
    }

    @Test
    void retriesBusyModelWithFallbackModel() {
        java.util.List<String> models = new java.util.concurrent.CopyOnWriteArrayList<>();
        server.removeContext("/");
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            models.add(body.contains("\"backup-model\"") ? "backup-model" : "test-model");
            boolean busy = models.size() == 1;
            byte[] bytes = (busy ? "{\"error\":{\"code\":503}}"
                    : "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"done\"}}]}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(busy ? 503 : 200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        AiProperties properties = new AiProperties("openai-compatible", Duration.ofSeconds(5), null, null,
                new AiProperties.OpenAiCompatible(baseUrl, "k", "test-model", java.util.List.of("backup-model"),
                        1000, false, 1, null, 0));

        String text = new OpenAiCompatibleProvider(properties, RestClient.builder()).complete(new AiRequest("S", "U"));

        assertThat(text).isEqualTo("done");
        assertThat(models).containsExactly("test-model", "backup-model");
    }

    @Test
    void quickRequestUsesQuickModelSmallLimitAndNoJsonMode() {
        reply = "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"Reset MFA\"}}]}";
        String text = provider("k").complete(AiRequest.quick("S", "U"));

        assertThat(text).isEqualTo("Reset MFA");
        assertThat(lastBody.get()).contains("\"model\":\"quick-model\"", "\"max_tokens\":200").doesNotContain("json_object");
    }

    @Test
    void switchesToNextModelWithoutWaiting() {
        java.util.List<String> models = new java.util.concurrent.CopyOnWriteArrayList<>();
        server.removeContext("/");
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            models.add(body.contains("\"backup-model\"") ? "backup-model" : "test-model");
            boolean busy = models.size() == 1;
            byte[] bytes = (busy ? "{\"error\":{\"code\":503}}"
                    : "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"done\"}}]}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(busy ? 503 : 200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        AiProperties properties = new AiProperties("openai-compatible", Duration.ofSeconds(5), null, null,
                new AiProperties.OpenAiCompatible(baseUrl, "k", "test-model", java.util.List.of("backup-model"),
                        1000, false, 3, null, 0));

        long started = System.nanoTime();
        String text = new OpenAiCompatibleProvider(properties, RestClient.builder()).complete(new AiRequest("S", "U"));

        assertThat(text).isEqualTo("done");
        assertThat(models).containsExactly("test-model", "backup-model");
        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    void rejectsTruncatedReply() {
        reply = "{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"{partial\"}}]}";
        assertThatThrownBy(() -> provider("k").complete(new AiRequest("S", "U")))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.AI_RESPONSE_INVALID));
    }
}
