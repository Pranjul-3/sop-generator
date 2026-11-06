package com.sopgenerator.safety;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.SampleSop;
import com.sopgenerator.domain.SopContent;
import java.util.List;
import org.junit.jupiter.api.Test;

class SensitiveDataScannerTest {

    private final SensitiveDataScanner scanner = new SensitiveDataScanner(new ObjectMapper());

    @Test
    void cleanContentHasNoWarnings() {
        assertThat(scanner.scan(SampleSop.create().content())).isEmpty();
    }

    @Test
    void flagsIpEmailAndPassword() {
        SopContent content = new SopContent(
                List.of("Connect to 10.0.0.12", "Mail admin@example.com", "Use password: Hunter2"),
                null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        assertThat(scanner.scan(content)).hasSize(3);
    }

    @Test
    void ignoresPasswordFieldLabelsInInstructions() {
        SopContent content = new SopContent(
                List.of("Password: keep Auto-generate password checked."),
                null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        assertThat(scanner.scan(content)).isEmpty();
    }
}
