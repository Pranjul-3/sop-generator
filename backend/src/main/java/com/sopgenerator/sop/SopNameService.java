package com.sopgenerator.sop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sopgenerator.ai.AiProvider;
import com.sopgenerator.ai.AiRequest;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/** Suggests a short SOP title from the task description, using the configured AI provider. */
@Service
public class SopNameService {

    private static final Logger log = LoggerFactory.getLogger(SopNameService.class);

    static final int MAX_LENGTH = 120;
    /** Characters not allowed in SOP names (same rule as InputPatterns.TEXT). */
    private static final String DISALLOWED = "[<>@#$%^*_=+{}\\[\\]|\\\\~`\"]";

    private final AiProvider aiProvider;
    private final String systemPrompt;

    public SopNameService(AiProvider aiProvider, @Value("classpath:prompts/sop-name-prompt.md") Resource prompt) {
        this.aiProvider = aiProvider;
        try {
            this.systemPrompt = prompt.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("SOP name prompt missing", ex);
        }
    }

    public String suggest(String context) {
        long started = System.nanoTime();
        String reply = aiProvider.complete(AiRequest.quick(systemPrompt, "Task: " + context.strip()));
        String name = clean(reply);
        log.info("SOP name suggested in {} ms ({} chars)", (System.nanoTime() - started) / 1_000_000, name.length());
        if (name.isBlank()) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI returned an empty SOP name");
        }
        return name;
    }

    /** First non-empty line, without quotes, numbering, symbols or a trailing period, cut to MAX_LENGTH. */
    static String clean(String reply) {
        String line = reply == null ? "" : reply.strip().lines()
                .map(String::strip)
                .filter(l -> !l.isEmpty())
                .findFirst()
                .orElse("");
        String name = line
                .replaceFirst("^(?i)(title|sop name|name)\\s*:\\s*", "")
                .replaceFirst("^\\d+[.)]\\s*", "")
                .replaceAll("^[\"'“”‘’]+|[\"'“”‘’]+$", "")
                .replaceAll(DISALLOWED, "")
                .replaceAll("\\s+", " ")
                .replaceAll("[.\\s]+$", "")
                .strip();
        return name.length() <= MAX_LENGTH ? name : name.substring(0, MAX_LENGTH).strip();
    }
}
