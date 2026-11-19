package com.sopgenerator.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.sopgenerator.api.dto.SopMetadataInput;
import com.sopgenerator.users.NewUserRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class InputPatternsTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private SopMetadataInput metadata(String sopNumber, String clientName, String ownerName) {
        return new SopMetadataInput("Reset User MFA Methods", sopNumber, clientName, "1.0", null, ownerName, null, null, null, null, null);
    }

    @Test
    void acceptsValidValues() {
        assertThat(validator.validate(metadata("101", "Ministry of Example (QA)", "Anne-Marie O'Neil"))).isEmpty();
        assertThat(validator.validate(new NewUserRequest("a@b.com", "José", "Al-Sayed", com.sopgenerator.users.UserRole.AUTHOR, null))).isEmpty();
    }

    @Test
    void rejectsLettersAndSymbolsInSopNumber() {
        assertThat(validator.validate(metadata("SOP-1", "Client", null))).isNotEmpty();
        assertThat(validator.validate(metadata("12#", "Client", null))).isNotEmpty();
    }

    @Test
    void rejectsDigitsAndSymbolsInNames() {
        assertThat(validator.validate(metadata("1", "Client", "Owner 2"))).isNotEmpty();
        assertThat(validator.validate(new NewUserRequest("a@b.com", "J0hn", "Doe", com.sopgenerator.users.UserRole.AUTHOR, null))).isNotEmpty();
        assertThat(validator.validate(new NewUserRequest("a@b.com", "John", "Doe!", com.sopgenerator.users.UserRole.AUTHOR, null))).isNotEmpty();
    }

    private SopMetadataInput withSettings(String classification, String category, String subcategory) {
        return new SopMetadataInput("Reset MFA", "1", "Client", "1.0", classification, null, null, null,
                category, subcategory, null);
    }

    @Test
    void acceptsOnlyKnownClassifications() {
        assertThat(validator.validate(withSettings(null, null, null))).isEmpty();
        for (String label : com.sopgenerator.domain.Classification.labels()) {
            assertThat(validator.validate(withSettings(label, null, null))).as(label).isEmpty();
        }
        assertThat(validator.validate(withSettings("C1-Restricted - Internal", null, null))).isNotEmpty();
        assertThat(validator.validate(withSettings("C5 (Ultra)", null, null))).isNotEmpty();
    }

    @Test
    void subcategoryNeedsCategory() {
        assertThat(validator.validate(withSettings(null, "Identity", "MFA"))).isEmpty();
        assertThat(validator.validate(withSettings(null, "Identity", null))).isEmpty();
        assertThat(validator.validate(withSettings(null, null, "MFA"))).isNotEmpty();
        assertThat(validator.validate(withSettings(null, " ", "MFA"))).isNotEmpty();
    }

    @Test
    void requiresSopName() {
        SopMetadataInput noName = new SopMetadataInput(" ", "1", "Client", "1.0", null, null, null, null, null, null, null);
        assertThat(validator.validate(noName)).isNotEmpty();
    }

    @Test
    void rejectsSymbolsInClientName() {
        assertThat(validator.validate(metadata("1", "Client <script>", null))).isNotEmpty();
    }
}
