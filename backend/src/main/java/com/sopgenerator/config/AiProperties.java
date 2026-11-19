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
            int maxRetries,
            String quickModel,
            int quickMaxTokens) {

        /** Short answers (SOP names) fit easily; room is left for models that think before answering. */
        public static final int DEFAULT_QUICK_MAX_TOKENS = 1024;

        public OpenAiCompatible {
            fallbackModels = fallbackModels == null ? List.of()
                    : fallbackModels.stream().filter(m -> m != null && !m.isBlank()).map(String::strip).toList();
            quickMaxTokens = quickMaxTokens > 0 ? quickMaxTokens : DEFAULT_QUICK_MAX_TOKENS;
        }

        /** Models for short answers: the quick model first (when set), then the normal order. */
        public List<String> quickModelsInOrder() {
            return java.util.stream.Stream.concat(
                            quickModel == null || quickModel.isBlank() ? java.util.stream.Stream.empty()
                                    : java.util.stream.Stream.of(quickModel.strip()),
                            modelsInOrder().stream())
                    .distinct()
                    .toList();
        }

        /** The main model first, then the fallbacks, without duplicates. */
        public List<String> modelsInOrder() {
            return java.util.stream.Stream.concat(java.util.stream.Stream.of(model), fallbackModels.stream())
                    .distinct()
                    .toList();
        }
    }
}
