package com.sopgenerator.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import org.springframework.stereotype.Component;

/** Parses the AI's text reply into an {@link AiSopDraft}, tolerating code fences or surrounding prose. */
@Component
public class SopDraftParser {

    private static final Logger log = LoggerFactory.getLogger(SopDraftParser.class);

    private final ObjectMapper objectMapper;

    public SopDraftParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public AiSopDraft parse(String reply) {
        log.debug("Parsing AI reply ({} chars)", reply == null ? 0 : reply.length());
        String json = extractJsonObject(reply);
        try {
            AiSopDraft draft = objectMapper.readValue(json, AiSopDraft.class);
            if (draft.content() == null || draft.content().procedure().isEmpty()) {
                throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI reply has no procedure");
            }
            return draft;
        } catch (JsonProcessingException ex) {
            // Where the JSON broke; the reply itself is not logged (it can be long and holds SOP text).
            log.warn("AI reply is not valid SOP JSON at line {}, column {}: {}",
                    ex.getLocation() == null ? -1 : ex.getLocation().getLineNr(),
                    ex.getLocation() == null ? -1 : ex.getLocation().getColumnNr(), ex.getOriginalMessage());
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI reply is not valid SOP JSON", ex);
        }
    }

    private static String extractJsonObject(String reply) {
        if (reply == null) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "Empty AI reply");
        }
        int start = reply.indexOf('{');
        int end = reply.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI reply contains no JSON object");
        }
        return reply.substring(start, end + 1);
    }
}
