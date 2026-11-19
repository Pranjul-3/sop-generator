package com.sopgenerator.library;

import com.sopgenerator.ai.AiProvider;
import com.sopgenerator.ai.AiRequest;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.ReviewProperties;
import com.sopgenerator.security.CurrentUser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * AI summary of an SOP's whole review discussion, offered once the SOP has more comments (all
 * threads together) than `review.summary-after-comments`. The summary is stored with the SOP and
 * made again only after new comments.
 */
@Service
public class CommentsSummaryService {

    private static final Logger log = LoggerFactory.getLogger(CommentsSummaryService.class);
    static final int MAX_LENGTH = 3000;

    private final SopCommentService comments;
    private final SavedSopRepository repository;
    private final ReviewProperties settings;
    private final AiProvider ai;
    private final String systemPrompt;

    public CommentsSummaryService(SopCommentService comments, SavedSopRepository repository, ReviewProperties settings,
                                  AiProvider ai, @Value("classpath:prompts/comments-summary-prompt.md") Resource prompt) {
        this.comments = comments;
        this.repository = repository;
        this.settings = settings;
        this.ai = ai;
        try {
            this.systemPrompt = prompt.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Comments summary prompt missing", ex);
        }
    }

    /** The stored summary and whether one is offered (no AI call). */
    public CommentsSummary get(UUID sopId, CurrentUser user) {
        SavedSopEntity sop = comments.sopWithVisibleComments(sopId, user);
        return describe(sop, count(comments.threadsOf(sopId)));
    }

    /** An up-to-date summary; the AI is called only when the stored one is outdated. */
    public CommentsSummary summarize(UUID sopId, CurrentUser user) {
        SavedSopEntity sop = comments.sopWithVisibleComments(sopId, user);
        List<CommentThread> threads = comments.threadsOf(sopId);
        int count = count(threads);
        CommentsSummary current = describe(sop, count);
        if (!current.offered()) {
            throw new AppException(ErrorCode.SUMMARY_NOT_NEEDED, "SOP " + sopId + " has " + count + " comments");
        }
        if (current.current()) {
            return current;
        }
        long started = System.nanoTime();
        String summary = clean(ai.complete(AiRequest.quick(systemPrompt, discussion(threads))));
        if (summary.isBlank()) {
            throw new AppException(ErrorCode.AI_RESPONSE_INVALID, "AI returned an empty comments summary");
        }
        sop.setCommentsSummary(summary, count);
        repository.save(sop);
        log.info("Comments of SOP {} summarised in {} ms ({} comments) for {}", sopId,
                (System.nanoTime() - started) / 1_000_000, count, user.email());
        return describe(sop, count);
    }

    private CommentsSummary describe(SavedSopEntity sop, int count) {
        String summary = sop.getCommentsSummary();
        return new CommentsSummary(summary, summary != null && sop.getCommentsSummaryCount() == count, count,
                count > settings.summaryAfterComments());
    }

    private static int count(List<CommentThread> threads) {
        return threads.stream().mapToInt(t -> t.comments().size()).sum();
    }

    /** The discussion as the AI reads it: each line, then its comments with the writer's role. */
    static String discussion(List<CommentThread> threads) {
        return threads.stream()
                .map(t -> "Line: " + (t.quote().isBlank() ? t.anchor() + " (whole section)" : t.quote())
                        + (t.resolved() ? " [resolved]" : "") + "\n"
                        + t.comments().stream()
                                .map(c -> "[" + (c.fromOwner() ? "Author" : "Approver") + "] " + c.body().strip())
                                .collect(Collectors.joining("\n")))
                .collect(Collectors.joining("\n\n"));
    }

    static String clean(String reply) {
        String text = reply == null ? "" : reply.strip().replaceAll("\\n{3,}", "\n\n");
        return text.length() <= MAX_LENGTH ? text : text.substring(0, MAX_LENGTH).strip() + "…";
    }
}
