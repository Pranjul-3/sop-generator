package com.sopgenerator.ai.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.sopgenerator.ai.AiProvider;
import com.sopgenerator.ai.AiRequest;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.AiProperties;
import com.sopgenerator.config.HttpClientFactory;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Provider for any OpenAI-compatible chat-completions API. It lets the app run on free AI
 * services (Google Gemini free tier, a local Ollama, Groq, GitHub Models) until a paid key is
 * available. The service is chosen by configuration only.
 */
@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "openai-compatible")
public class OpenAiCompatibleProvider implements AiProvider {

    private static final String COMPLETIONS_PATH = "/chat/completions";
    private static final String FINISH_TRUNCATED = "length";
    private static final double TEMPERATURE = 0.2;
    /** Wait before going round the model list again (multiplied by the round number). */
    private static final Duration RETRY_BASE_DELAY = Duration.ofSeconds(3);
    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleProvider.class);

    private final AiProperties.OpenAiCompatible config;
    private final RestClient restClient;

    public OpenAiCompatibleProvider(AiProperties properties, RestClient.Builder builder) {
        this.config = properties.openaiCompatible();
        if (config == null || isBlank(config.baseUrl()) || isBlank(config.model())) {
            throw new IllegalStateException(
                    "ai.provider=openai-compatible requires OPENAI_COMPAT_BASE_URL and OPENAI_COMPAT_MODEL");
        }
        String baseUrl = config.baseUrl().replaceAll("/+$", "");
        this.restClient = HttpClientFactory.create(builder, baseUrl, properties.timeout());
    }

    @Override
    public String complete(AiRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("temperature", TEMPERATURE);
        body.put("max_tokens", request.quick() ? config.quickMaxTokens() : config.maxTokens());
        body.put("messages", List.of(
                Map.of("role", "system", "content", request.systemPrompt()),
                Map.of("role", "user", "content", request.userPrompt())));
        // Short answers are plain text; JSON mode is only for the full SOP.
        if (config.jsonMode() && !request.quick()) {
            body.put("response_format", Map.of("type", "json_object"));
        }
        List<String> models = request.quick() ? config.quickModelsInOrder() : config.modelsInOrder();
        // Quick requests try each model once; full requests may go round again (config.maxRetries()).
        int attempts = request.quick() ? models.size() : Math.max(config.maxRetries() + 1, models.size());
        HttpStatusCodeException lastBusy = null;
        for (int attempt = 0; attempt < attempts; attempt++) {
            // A busy model is replaced by the next one at once; wait only when every model has been
            // tried and the list starts again (waits grow with each round).
            String model = models.get(attempt % models.size());
            int round = attempt / models.size();
            if (round > 0 && attempt % models.size() == 0) {
                pause(RETRY_BASE_DELAY.multipliedBy(round));
            }
            try {
                body.put("model", model);
                return send(body);
            } catch (HttpStatusCodeException ex) {
                if (!isTemporary(ex)) {
                    throw new AppException(ErrorCode.AI_PROVIDER_FAILED,
                            "AI service returned " + ex.getStatusCode() + ": " + ex.getResponseBodyAsString(), ex);
                }
                lastBusy = ex;
                log.warn("AI model {} busy ({}), attempt {} of {}", model, ex.getStatusCode().value(), attempt + 1,
                        attempts);
            } catch (RestClientException ex) {
                throw new AppException(ErrorCode.AI_PROVIDER_FAILED, "AI service call failed: " + ex.getMessage(), ex);
            }
        }
        throw new AppException(ErrorCode.AI_RATE_LIMITED,
                "AI service still busy after retries: " + lastBusy.getStatusCode(), lastBusy);
    }

    private String send(Map<String, Object> body) {
        RestClient.RequestBodySpec spec = restClient.post()
                .uri(COMPLETIONS_PATH)
                .contentType(MediaType.APPLICATION_JSON);
        if (!isBlank(config.apiKey())) {
            spec = spec.header("Authorization", "Bearer " + config.apiKey());
        }
        return extractText(spec.body(body).retrieve().body(JsonNode.class));
    }

    /** 429 (rate limit) and 503 (overloaded) are temporary on free tiers and worth retrying. */
    private static boolean isTemporary(HttpStatusCodeException ex) {
        int status = ex.getStatusCode().value();
        return status == HttpStatus.TOO_MANY_REQUESTS.value() || status == HttpStatus.SERVICE_UNAVAILABLE.value();
    }

    private static void pause(Duration delay) {
        try {
            Thread.sleep(delay.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AppException(ErrorCode.AI_PROVIDER_FAILED, "Interrupted while waiting to retry", ex);
        }
    }

    private static String extractText(JsonNode response) {
        JsonNode choice = response == null ? null : response.path("choices").path(0);
        if (choice == null || choice.isMissingNode()) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI response has no choices");
        }
        if (FINISH_TRUNCATED.equals(choice.path("finish_reason").asText())) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI response was cut off (max_tokens reached)");
        }
        JsonNode content = choice.path("message").path("content");
        if (!content.isTextual() || content.asText().isBlank()) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI response has no text");
        }
        return content.asText();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
