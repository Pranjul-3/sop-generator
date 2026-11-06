package com.sopgenerator.ai.providers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.sopgenerator.ai.AiProvider;
import com.sopgenerator.ai.AiRequest;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.AiProperties;
import com.sopgenerator.config.HttpClientFactory;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Production provider: calls the Anthropic Messages API with the server's API key.
 * The system prompt is marked for prompt caching because it is identical on every call.
 */
@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "anthropic-api")
public class AnthropicApiProvider implements AiProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicApiProvider.class);

    private final AiProperties.Anthropic config;
    private final RestClient restClient;

    public AnthropicApiProvider(AiProperties properties, RestClient.Builder builder) {
        this.config = properties.anthropic();
        if (config.apiKey() == null || config.apiKey().isBlank()) {
            throw new IllegalStateException("ai.provider=anthropic-api requires ANTHROPIC_API_KEY");
        }
        this.restClient = HttpClientFactory.create(builder, config.baseUrl(), properties.timeout());
    }

    @Override
    public String complete(AiRequest request) {
        Map<String, Object> body = Map.of(
                "model", config.model(),
                "max_tokens", config.maxTokens(),
                "system", List.of(Map.of(
                        "type", "text",
                        "text", request.systemPrompt(),
                        "cache_control", Map.of("type", "ephemeral"))),
                "messages", List.of(Map.of("role", "user", "content", request.userPrompt())));
        try {
            JsonNode response = restClient.post()
                    .uri("/v1/messages")
                    .header("x-api-key", config.apiKey())
                    .header("anthropic-version", config.apiVersion())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            logUsage(response);
            return extractText(response);
        } catch (RestClientException ex) {
            throw new AppException(ErrorCode.AI_PROVIDER_FAILED, "Anthropic API call failed: " + ex.getMessage(), ex);
        }
    }

    /** Token counts help explain slow or costly calls; no prompt or reply text is logged. */
    private void logUsage(JsonNode response) {
        if (response == null) {
            return;
        }
        JsonNode usage = response.path("usage");
        log.info("Anthropic {}: {} input / {} output tokens (cache read {}), stop={}", config.model(),
                usage.path("input_tokens").asLong(), usage.path("output_tokens").asLong(),
                usage.path("cache_read_input_tokens").asLong(), response.path("stop_reason").asText());
    }

    private static String extractText(JsonNode response) {
        if (response == null) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "Empty Anthropic response");
        }
        if ("max_tokens".equals(response.path("stop_reason").asText())) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "Anthropic response hit max_tokens");
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode block : response.path("content")) {
            if ("text".equals(block.path("type").asText())) {
                text.append(block.path("text").asText());
            }
        }
        return text.toString();
    }
}
