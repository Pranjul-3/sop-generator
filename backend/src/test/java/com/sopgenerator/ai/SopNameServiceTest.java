package com.sopgenerator.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sopgenerator.common.AppException;
import com.sopgenerator.sop.SopNameService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

class SopNameServiceTest {

    private SopNameService serviceReplying(String reply) {
        AiProvider ai = request -> reply;
        return new SopNameService(ai, new ByteArrayResource("prompt".getBytes()));
    }

    @Test
    void cleansQuotesLabelsSymbolsAndTrailingPeriod() {
        assertThat(serviceReplying("Title: \"Reset User MFA Methods in Microsoft Entra ID.\"\nExtra line").suggest("x"))
                .isEqualTo("Reset User MFA Methods in Microsoft Entra ID");
        assertThat(serviceReplying("1. Restore #Deleted Mailbox <Exchange>").suggest("x"))
                .isEqualTo("Restore Deleted Mailbox Exchange");
    }

    @Test
    void cutsVeryLongNames() {
        assertThat(serviceReplying("A".repeat(300)).suggest("x")).hasSize(120);
    }

    @Test
    void rejectsEmptyReply() {
        assertThatThrownBy(() -> serviceReplying("  \n \"\" ").suggest("x")).isInstanceOf(AppException.class);
    }
}
