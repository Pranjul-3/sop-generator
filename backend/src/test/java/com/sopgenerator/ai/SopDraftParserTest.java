package com.sopgenerator.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.common.AppException;
import org.junit.jupiter.api.Test;

class SopDraftParserTest {

    private final SopDraftParser parser = new SopDraftParser(new ObjectMapper());

    @Test
    void parsesJsonWrappedInFencesAndProse() {
        String reply = """
                Here it is:
                ```json
                {"sopName":"Reset MFA","content":{"purpose":["P"],
                 "procedure":[{"title":"T","steps":[{"text":"Do it","caution":null}]}]}}
                ```
                """;
        AiSopDraft draft = parser.parse(reply);
        assertThat(draft.sopName()).isEqualTo("Reset MFA");
        assertThat(draft.content().procedure().get(0).steps().get(0).substeps()).isEmpty();
        assertThat(draft.content().scope().appliesTo()).isEmpty();
    }

    @Test
    void rejectsReplyWithoutProcedure() {
        assertThatThrownBy(() -> parser.parse("{\"sopName\":\"x\",\"content\":{\"purpose\":[]}}"))
                .isInstanceOf(AppException.class);
    }

    @Test
    void rejectsNonJsonReply() {
        assertThatThrownBy(() -> parser.parse("Sorry, I cannot help.")).isInstanceOf(AppException.class);
    }
}
