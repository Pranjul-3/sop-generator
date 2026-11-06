package com.sopgenerator.ai;

import com.sopgenerator.domain.SopContent;

/** What the AI returns: a suggested SOP name and the section content. */
public record AiSopDraft(String sopName, SopContent content) {}
