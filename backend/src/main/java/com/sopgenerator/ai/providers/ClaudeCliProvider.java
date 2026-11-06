package com.sopgenerator.ai.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.ai.AiProvider;
import com.sopgenerator.ai.AiRequest;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.AiProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * LOCAL DEVELOPMENT ONLY. Runs the Claude Code CLI in print mode using the developer's own
 * Claude subscription login. Do not deploy this provider to a shared server; use
 * {@link AnthropicApiProvider} with an API key instead.
 */
@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "claude-cli", matchIfMissing = true)
public class ClaudeCliProvider implements AiProvider {

    private static final Logger log = LoggerFactory.getLogger(ClaudeCliProvider.class);
    private static final int MAX_ERROR_CHARS = 500;

    private final AiProperties properties;
    private final ObjectMapper objectMapper;

    public ClaudeCliProvider(AiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        log.warn("AI provider 'claude-cli' is active. This is for local development only.");
    }

    @Override
    public String complete(AiRequest request) {
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("sopgen-claude-");
            // The system prompt goes in a file: long multi-line arguments are fragile on Windows.
            Path systemPromptFile = workDir.resolve("system-prompt.md");
            Files.writeString(systemPromptFile, request.systemPrompt(), StandardCharsets.UTF_8);
            long started = System.nanoTime();
            Process process = new ProcessBuilder(command(systemPromptFile)).directory(workDir.toFile()).start();
            CompletableFuture<String> stdout = readAsync(process.getInputStream());
            CompletableFuture<String> stderr = readAsync(process.getErrorStream());
            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write(request.userPrompt().getBytes(StandardCharsets.UTF_8));
            }
            if (!process.waitFor(properties.timeout().toSeconds(), TimeUnit.SECONDS)) {
                process.destroyForcibly();
                log.warn("Claude CLI timed out after {} s", properties.timeout().toSeconds());
                throw new AppException(ErrorCode.AI_PROVIDER_FAILED, "Claude CLI timed out");
            }
            if (process.exitValue() != 0) {
                throw new AppException(ErrorCode.AI_PROVIDER_FAILED,
                        "Claude CLI exited with " + process.exitValue() + ": " + clip(stderr.join() + stdout.join()));
            }
            String output = stdout.join();
            log.info("Claude CLI finished in {} ms ({} chars in, {} chars out)",
                    (System.nanoTime() - started) / 1_000_000, request.userPrompt().length(), output.length());
            return extractResult(output);
        } catch (IOException ex) {
            throw new AppException(ErrorCode.AI_NOT_CONFIGURED,
                    "Could not start Claude CLI (set CLAUDE_CLI_PATH): " + ex.getMessage(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AppException(ErrorCode.AI_PROVIDER_FAILED, "Interrupted while waiting for Claude CLI", ex);
        } finally {
            deleteQuietly(workDir);
        }
    }

    private List<String> command(Path systemPromptFile) {
        AiProperties.ClaudeCli cli = properties.claudeCli();
        return List.of(
                cli.executable(),
                "-p",
                "--output-format", "json",
                "--model", cli.model(),
                "--system-prompt-file", systemPromptFile.toString(),
                "--tools", "",
                "--strict-mcp-config",
                "--no-session-persistence");
    }

    private String extractResult(String output) throws IOException {
        JsonNode json = objectMapper.readTree(output);
        if (json.path("is_error").asBoolean(false)) {
            throw new AppException(ErrorCode.AI_PROVIDER_FAILED, "Claude CLI error: " + clip(json.path("result").asText()));
        }
        JsonNode result = json.path("result");
        if (!result.isTextual()) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "Claude CLI output has no result text");
        }
        return result.asText();
    }

    private static CompletableFuture<String> readAsync(InputStream stream) {
        return CompletableFuture.supplyAsync(() -> {
            try (stream) {
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                return "";
            }
        });
    }

    private static String clip(String text) {
        return text.length() <= MAX_ERROR_CHARS ? text : text.substring(0, MAX_ERROR_CHARS);
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (var paths = Files.walk(dir)) {
            paths.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(path -> path.toFile().delete());
        } catch (IOException ex) {
            log.debug("Could not delete temp dir {}", dir);
        }
    }
}
