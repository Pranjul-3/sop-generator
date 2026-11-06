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
        return new SopMetadataInput("Reset User MFA Methods", sopNumber, clientName, "1.0", null, null, ownerName, null, null, null, null);
    }

    @Test
    void acceptsValidValues() {
        assertThat(validator.validate(metadata("101", "Ministry of Example (QA)", "Anne-Marie O'Neil"))).isEmpty();
        assertThat(validator.validate(new NewUserRequest("a@b.com", "José", "Al-Sayed", false))).isEmpty();
    }

    @Test
    void rejectsLettersAndSymbolsInSopNumber() {
        assertThat(validator.validate(metadata("SOP-1", "Client", null))).isNotEmpty();
        assertThat(validator.validate(metadata("12#", "Client", null))).isNotEmpty();
    }

    @Test
    void rejectsDigitsAndSymbolsInNames() {
        assertThat(validator.validate(metadata("1", "Client", "Owner 2"))).isNotEmpty();
        assertThat(validator.validate(new NewUserRequest("a@b.com", "J0hn", "Doe", false))).isNotEmpty();
        assertThat(validator.validate(new NewUserRequest("a@b.com", "John", "Doe!", false))).isNotEmpty();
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
