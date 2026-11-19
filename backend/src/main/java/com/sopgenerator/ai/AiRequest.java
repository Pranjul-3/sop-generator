package com.sopgenerator.ai;

/**
 * A single-turn completion request.
 *
 * @param quick a short answer is expected (e.g. an SOP name): providers may use a faster, lighter
 *              model, a small token limit and fewer retries
 */
public record AiRequest(String systemPrompt, String userPrompt, boolean quick) {

    /** A normal (full-size) request. */
    public AiRequest(String systemPrompt, String userPrompt) {
        this(systemPrompt, userPrompt, false);
    }

    /** A request for a short answer. */
    public static AiRequest quick(String systemPrompt, String userPrompt) {
        return new AiRequest(systemPrompt, userPrompt, true);
    }
}
