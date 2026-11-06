package com.sopgenerator.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings for the AI provider. The active provider is chosen by {@code ai.provider}. */
@ConfigurationProperties(prefix = "ai")
public record AiProperties(
        String provider, Duration timeout, ClaudeCli claudeCli, Anthropic anthropic, OpenAiCompatible openaiCompatible) {

    public record ClaudeCli(String executable, String model) {}

    public record Anthropic(String apiKey, String baseUrl, String apiVersion, String model, int maxTokens) {}

    /**
     * Any service that speaks the OpenAI chat-completions API: Google Gemini, Ollama, Groq,
     * GitHub Models, OpenRouter and others.
     */
    public record OpenAiCompatible(
            String baseUrl,
            String apiKey,
            String model,
            List<String> fallbackModels,
            int maxTokens,
            boolean jsonMode,
            int maxRetries) {

        public OpenAiCompatible {
            fallbackModels = fallbackModels == null ? List.of()
                    : fallbackModels.stream().filter(m -> m != null && !m.isBlank()).map(String::strip).toList();
        }

        /** The main model first, then the fallbacks, without duplicates. */
        public List<String> modelsInOrder() {
            return java.util.stream.Stream.concat(java.util.stream.Stream.of(model), fallbackModels.stream())
                    .distinct()
                    .toList();
        }
    }
}
