package com.sopgenerator.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.validation.FieldError;

class ValidationMessagesTest {

    private static FieldError error(String field, String constraint, Object[] args, String defaultMessage) {
        return new FieldError("request", field, "x", false, new String[] {constraint + ".request." + field, constraint},
                args, defaultMessage);
    }

    @Test
    void explainsEachConstraintWithAFriendlyFieldName() {
        assertThat(ValidationMessages.of(error("metadata.sopName", "Size", new Object[] {null, 200, 0}, "size must be between 0 and 200")))
                .isEqualTo("SOP name must be at most 200 characters.");
        assertThat(ValidationMessages.of(error("name", "Size", new Object[] {null, 200, 10}, "")))
                .isEqualTo("SOP name must be between 10 and 200 characters.");
        assertThat(ValidationMessages.of(error("clientName", "NotBlank", new Object[] {null}, "must not be blank")))
                .isEqualTo("Client name is required.");
        assertThat(ValidationMessages.of(error("sopNumber", "Pattern", new Object[] {null}, "")))
                .isEqualTo("SOP number contains characters that are not allowed.");
        assertThat(ValidationMessages.of(error("size", "Max", new Object[] {null, 100L}, "")))
                .isEqualTo("Page size must be at most 100.");
        assertThat(ValidationMessages.of(error("metadata.subcategoryWithCategory", "AssertTrue", new Object[] {null}, "subcategory needs a category")))
                .isEqualTo("Subcategory needs a category.");
    }

    @Test
    void parameterErrorsUseTheParameterName() {
        var resolvable = new DefaultMessageSourceResolvable(new String[] {"Size.name", "Size"}, new Object[] {null, 200, 0}, "");
        assertThat(ValidationMessages.of("name", resolvable)).isEqualTo("SOP name must be at most 200 characters.");
    }

    @Test
    void joinsUpToThreeDistinctMessages() {
        assertThat(ValidationMessages.join(List.of("A.", "A.", "B.", "C.", "D."))).isEqualTo("A. B. C.");
        assertThat(ValidationMessages.join(List.of())).isNull();
    }
}
