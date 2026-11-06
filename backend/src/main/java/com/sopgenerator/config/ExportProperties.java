package com.sopgenerator.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

/** Settings for DOCX rendering and PDF conversion. */
@ConfigurationProperties(prefix = "export")
public record ExportProperties(
        Resource template,
        String gotenbergUrl,
        Duration timeout,
        List<String> standardReferences) {

    public ExportProperties {
        standardReferences = standardReferences == null ? List.of() : List.copyOf(standardReferences);
    }
}
