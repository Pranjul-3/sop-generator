package com.sopgenerator.learn;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.CacheNames;
import com.sopgenerator.domain.LearnSearchHit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

/** {@link LearnClient} backed by the official Microsoft Learn MCP server. Results are cached. */
@Component
public class McpLearnClient implements LearnClient {

    private static final String SEARCH_TOOL = "microsoft_docs_search";
    private static final String FETCH_TOOL = "microsoft_docs_fetch";
    private static final int EXCERPT_LENGTH = 300;

    private final McpHttpClient mcp;
    private final ObjectMapper objectMapper;

    public McpLearnClient(McpHttpClient mcp, ObjectMapper objectMapper) {
        this.mcp = mcp;
        this.objectMapper = objectMapper;
    }

    @Override
    @Cacheable(cacheNames = CacheNames.LEARN_SEARCH)
    public List<LearnSearchHit> search(String query) {
        String text = mcp.callTool(SEARCH_TOOL, Map.of("query", query));
        try {
            List<LearnSearchHit> hits = new ArrayList<>();
            for (JsonNode node : objectMapper.readTree(text).path("results")) {
                String url = node.path("contentUrl").asText("");
                if (!url.isBlank()) {
                    hits.add(new LearnSearchHit(node.path("title").asText(url), url,
                            excerpt(node.path("content").asText(""))));
                }
            }
            return List.copyOf(hits);
        } catch (JsonProcessingException ex) {
            throw new AppException(ErrorCode.LEARN_UNAVAILABLE, "Unexpected search result format", ex);
        }
    }

    @Override
    @Cacheable(cacheNames = CacheNames.LEARN_FETCH)
    public String fetch(String url) {
        return mcp.callTool(FETCH_TOOL, Map.of("url", url));
    }

    private static String excerpt(String content) {
        String singleLine = content.replaceAll("\\s+", " ").strip();
        return singleLine.length() <= EXCERPT_LENGTH ? singleLine : singleLine.substring(0, EXCERPT_LENGTH) + "…";
    }
}
