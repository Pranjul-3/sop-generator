package com.sopgenerator.ai;

/** A single-turn completion request. */
public record AiRequest(String systemPrompt, String userPrompt) {}
