package com.sopgenerator.ai;

import com.sopgenerator.domain.LearnSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** Builds the prompt for SOP generation: a static system prompt plus the request-specific sources. */
@Component
public class SopPromptBuilder {

    private final String systemPrompt;

    public SopPromptBuilder(@Value("classpath:prompts/sop-system-prompt.md") Resource systemPromptResource) {
        try {
            this.systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("System prompt resource missing", ex);
        }
    }

    public AiRequest build(String context, String clientName, List<LearnSource> sources) {
        StringBuilder user = new StringBuilder()
                .append("CONTEXT: ").append(context.strip()).append('\n')
                .append("CLIENT: ").append(clientName.strip()).append("\n\n")
                .append("SOURCES:\n");
        for (LearnSource source : sources) {
            user.append("<source title=\"").append(escape(source.title()))
                    .append("\" url=\"").append(escape(source.url())).append("\">\n")
                    .append(source.markdown())
                    .append("\n</source>\n\n");
        }
        user.append("Write the SOP for the CONTEXT using the SOURCES. Return only the JSON object.");
        return new AiRequest(systemPrompt, user.toString());
    }

    private static String escape(String value) {
        return value.replace("\"", "'");
    }
}
