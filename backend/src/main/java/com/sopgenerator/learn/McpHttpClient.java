package com.sopgenerator.learn;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.HttpClientFactory;
import com.sopgenerator.config.LearnProperties;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Minimal MCP client (JSON-RPC over the Streamable HTTP transport) that calls tools on a
 * remote MCP server. It handles plain JSON and single-event SSE responses.
 */
@Component
public class McpHttpClient {

    private static final String PROTOCOL_VERSION = "2025-06-18";
    private static final String SESSION_HEADER = "Mcp-Session-Id";
    private static final String SSE_DATA_PREFIX = "data:";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AtomicLong requestIds = new AtomicLong();
    private final AtomicReference<String> sessionId = new AtomicReference<>();

    public McpHttpClient(RestClient.Builder builder, LearnProperties properties, ObjectMapper objectMapper) {
        this.restClient = HttpClientFactory.create(builder, properties.mcpUrl(), properties.timeout());
        this.objectMapper = objectMapper;
    }

    /** Calls a tool and returns the text of its first content block. */
    public String callTool(String toolName, Map<String, Object> arguments) {
        ensureSession();
        try {
            return extractToolText(post(toolCall(toolName, arguments)));
        } catch (HttpClientErrorException ex) {
            // The session may have expired on the server: start a new one and retry once.
            sessionId.set(null);
            ensureSession();
            return extractToolText(post(toolCall(toolName, arguments)));
        }
    }

    private void ensureSession() {
        if (sessionId.get() != null) {
            return;
        }
        ObjectNode params = objectMapper.createObjectNode()
                .put("protocolVersion", PROTOCOL_VERSION)
                .set("capabilities", objectMapper.createObjectNode());
        params.set("clientInfo", objectMapper.createObjectNode().put("name", "sop-generator").put("version", "1"));
        try {
            ResponseEntity<String> response = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                    .body(request("initialize", params))
                    .retrieve()
                    .toEntity(String.class);
            String id = response.getHeaders().getFirst(SESSION_HEADER);
            if (id != null) {
                sessionId.set(id);
                notifyInitialized();
            }
        } catch (RestClientException ex) {
            throw new AppException(ErrorCode.LEARN_UNAVAILABLE, "MCP initialize failed: " + ex.getMessage(), ex);
        }
    }

    private void notifyInitialized() {
        ObjectNode notification = objectMapper.createObjectNode()
                .put("jsonrpc", "2.0")
                .put("method", "notifications/initialized");
        restClient.post()
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .header(SESSION_HEADER, sessionId.get())
                .body(notification)
                .retrieve()
                .toBodilessEntity();
    }

    private ObjectNode toolCall(String toolName, Map<String, Object> arguments) {
        ObjectNode params = objectMapper.createObjectNode().put("name", toolName);
        params.set("arguments", objectMapper.valueToTree(arguments));
        return request("tools/call", params);
    }

    private ObjectNode request(String method, ObjectNode params) {
        ObjectNode node = objectMapper.createObjectNode()
                .put("jsonrpc", "2.0")
                .put("id", requestIds.incrementAndGet())
                .put("method", method);
        node.set("params", params);
        return node;
    }

    private String post(ObjectNode body) {
        try {
            RestClient.RequestBodySpec spec = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM);
            String id = sessionId.get();
            if (id != null) {
                spec = spec.header(SESSION_HEADER, id);
            }
            return spec.body(body).retrieve().body(String.class);
        } catch (HttpClientErrorException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new AppException(ErrorCode.LEARN_UNAVAILABLE, "MCP request failed: " + ex.getMessage(), ex);
        }
    }

    private String extractToolText(String rawBody) {
        JsonNode message = parseMessage(rawBody);
        if (message.has("error")) {
            throw new AppException(ErrorCode.LEARN_UNAVAILABLE, "MCP error: " + message.get("error"));
        }
        JsonNode result = message.path("result");
        if (result.path("isError").asBoolean(false)) {
            throw new AppException(ErrorCode.LEARN_UNAVAILABLE, "MCP tool error: " + result);
        }
        JsonNode text = result.path("content").path(0).path("text");
        if (!text.isTextual()) {
            throw new AppException(ErrorCode.LEARN_UNAVAILABLE, "MCP response has no text content");
        }
        return text.asText();
    }

    private JsonNode parseMessage(String rawBody) {
        String json = rawBody == null ? "" : rawBody.strip();
        if (!json.startsWith("{")) {
            json = json.lines()
                    .filter(line -> line.startsWith(SSE_DATA_PREFIX))
                    .map(line -> line.substring(SSE_DATA_PREFIX.length()).strip())
                    .reduce("", String::concat);
        }
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException ex) {
            throw new AppException(ErrorCode.LEARN_UNAVAILABLE, "Unparseable MCP response", ex);
        }
    }
}
