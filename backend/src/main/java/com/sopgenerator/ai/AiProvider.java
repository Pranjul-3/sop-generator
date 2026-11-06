package com.sopgenerator.ai;

/**
 * A text-completion backend. Exactly one implementation is active, selected by the
 * {@code ai.provider} property, so callers never depend on a specific vendor or credential.
 */
public interface AiProvider {

    /** Returns the model's text reply. */
    String complete(AiRequest request);
}
