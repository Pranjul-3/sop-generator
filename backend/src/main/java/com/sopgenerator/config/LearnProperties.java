package com.sopgenerator.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings for the Microsoft Learn MCP server. */
@ConfigurationProperties(prefix = "learn")
public record LearnProperties(
        String mcpUrl,
        Duration timeout,
        int maxSources,
        int maxCharsPerSource,
        List<String> excludedUrlFragments) {

    public LearnProperties {
        excludedUrlFragments = excludedUrlFragments == null ? List.of() : List.copyOf(excludedUrlFragments);
    }
}
