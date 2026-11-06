package com.sopgenerator.learn;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.LearnProperties;
import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.LearnSource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Finds and loads the Microsoft Learn pages used as source material for an SOP. */
@Service
public class LearnSourceService {

    private static final Logger log = LoggerFactory.getLogger(LearnSourceService.class);
    private static final String TRUNCATION_NOTE = "\n\n[...content truncated...]";

    private final LearnClient learnClient;
    private final LearnProperties properties;

    public LearnSourceService(LearnClient learnClient, LearnProperties properties) {
        this.learnClient = learnClient;
        this.properties = properties;
    }

    /** Search results, filtered and de-duplicated by URL. */
    public List<LearnSearchHit> search(String query) {
        Map<String, LearnSearchHit> unique = new LinkedHashMap<>();
        for (LearnSearchHit hit : learnClient.search(query)) {
            String url = normalize(hit.url());
            if (!isExcluded(url)) {
                unique.putIfAbsent(url, new LearnSearchHit(hit.title(), url, hit.excerpt()));
            }
        }
        return List.copyOf(unique.values());
    }

    /**
     * Loads full pages. It uses the given URLs, or searches with the context when none are given.
     */
    public List<LearnSource> loadSources(String context, List<String> requestedUrls) {
        List<LearnSearchHit> candidates = requestedUrls.isEmpty()
                ? search(context).stream().limit(properties.maxSources()).toList()
                : requestedUrls.stream().map(url -> new LearnSearchHit(url, normalize(url), "")).toList();

        List<LearnSource> sources = candidates.stream()
                .map(this::load)
                .filter(source -> !source.markdown().isBlank())
                .toList();
        if (sources.isEmpty()) {
            throw new AppException(ErrorCode.NO_SOURCES_FOUND, "No usable sources for context");
        }
        log.info("Loaded {} Learn source(s)", sources.size());
        return sources;
    }

    private LearnSource load(LearnSearchHit hit) {
        String markdown = learnClient.fetch(hit.url());
        return new LearnSource(titleOf(hit, markdown), hit.url(), truncate(markdown));
    }

    private String truncate(String markdown) {
        String text = markdown == null ? "" : markdown.strip();
        int max = properties.maxCharsPerSource();
        return text.length() <= max ? text : text.substring(0, max) + TRUNCATION_NOTE;
    }

    private boolean isExcluded(String url) {
        return properties.excludedUrlFragments().stream().anyMatch(url::contains);
    }

    private static String titleOf(LearnSearchHit hit, String markdown) {
        if (!hit.title().equals(hit.url())) {
            return hit.title();
        }
        return markdown == null ? hit.url() : markdown.lines()
                .filter(line -> line.startsWith("# "))
                .map(line -> line.substring(2).strip())
                .findFirst()
                .orElse(hit.url());
    }

    private static String normalize(String url) {
        int cut = url.indexOf('#');
        String base = cut >= 0 ? url.substring(0, cut) : url;
        cut = base.indexOf('?');
        return cut >= 0 ? base.substring(0, cut) : base;
    }
}
