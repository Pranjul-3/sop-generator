package com.sopgenerator.safety;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.domain.SopContent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Flags content that SOPs must not contain (credentials, IP addresses, emails, network paths).
 * It returns warnings for the user to review and never changes the content.
 */
@Component
public class SensitiveDataScanner {

    private static final Map<String, Pattern> RULES = Map.of(
            "IPv4 address", Pattern.compile("\\b(?:(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)\\b"),
            "email address", Pattern.compile("\\b[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b"),
            // Only values that look like secrets (contain a digit or symbol), not UI labels like "Password: keep...".
            "password or secret value", Pattern.compile(
                    "(?i)\\b(password|passwd|pwd|secret|api[_ -]?key|token)\\s*[:=]\\s*(?=\\S*[\\d!@#$%^&*])\\S{6,}"),
            "network (UNC) path", Pattern.compile("\\\\\\\\[\\w.$-]+\\\\[\\w.$-]+"),
            "private key", Pattern.compile("-----BEGIN [A-Z ]*PRIVATE KEY-----"));

    private static final String URL_FIELD = "url";

    private final ObjectMapper objectMapper;

    public SensitiveDataScanner(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<String> scan(SopContent content) {
        List<String> texts = new ArrayList<>();
        collectTexts(objectMapper.valueToTree(content), null, texts);
        Set<String> warnings = new LinkedHashSet<>();
        for (String text : texts) {
            RULES.forEach((label, pattern) -> {
                if (pattern.matcher(text).find()) {
                    warnings.add("Possible " + label + " found. Review and remove it before sharing: \""
                            + preview(text) + "\"");
                }
            });
        }
        return List.copyOf(warnings);
    }

    private static void collectTexts(JsonNode node, String fieldName, List<String> out) {
        if (node.isTextual() && !URL_FIELD.equals(fieldName)) {
            out.add(node.asText());
        } else if (node.isArray()) {
            node.forEach(child -> collectTexts(child, fieldName, out));
        } else if (node.isObject()) {
            node.properties().forEach(entry -> collectTexts(entry.getValue(), entry.getKey(), out));
        }
    }

    private static String preview(String text) {
        return text.length() <= 80 ? text : text.substring(0, 80) + "…";
    }
}
