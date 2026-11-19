package com.sopgenerator.library;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.ReviewProperties;
import com.sopgenerator.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Review comments, like a code review: the approver comments on a line of a submitted SOP, the
 * owner replies, and they can go back and forth. A thread waits for the owner while the newest
 * comment is the approver's; the owner can submit again only when no open thread waits.
 * Only the owner and the approver see comments (see {@link SopAccess}).
 */
@Service
public class SopCommentService {

    private static final Logger log = LoggerFactory.getLogger(SopCommentService.class);
    private static final int QUOTE_MAX = 500;

    private final SopLibraryService library;
    private final SopAccess access;
    private final SopThreadRepository threads;
    private final SopCommentRepository comments;
    private final ReviewProperties settings;
    private final Clock clock;

    @Autowired
    public SopCommentService(SopLibraryService library, SopAccess access, SopThreadRepository threads,
                             SopCommentRepository comments, ReviewProperties settings) {
        this(library, access, threads, comments, settings, Clock.systemUTC());
    }

    SopCommentService(SopLibraryService library, SopAccess access, SopThreadRepository threads,
                      SopCommentRepository comments, ReviewProperties settings, Clock clock) {
        this.library = library;
        this.access = access;
        this.threads = threads;
        this.comments = comments;
        this.settings = settings;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CommentThread> list(UUID sopId, CurrentUser user) {
        SavedSopEntity sop = library.findVisible(sopId, user);
        if (!access.canSeeComments(sop, user)) {
            return List.of();
        }
        return toThreads(threads.findBySopIdOrderByCreatedAt(sopId));
    }

    /** Approver only, while the SOP is submitted. */
    @Transactional
    public CommentThread start(UUID sopId, String anchor, String quote, String body, CurrentUser user) {
        SavedSopEntity sop = library.findVisible(sopId, user);
        require(access.permissions(sop, user).startThread(), sop, user);
        String text = validBody(body);
        Instant now = clock.instant();
        SopThreadEntity thread = threads.save(new SopThreadEntity(UUID.randomUUID(), sopId, anchor, clip(quote), now));
        comments.save(new SopCommentEntity(UUID.randomUUID(), thread.getId(), user.id(), user.name(), false, text, now));
        log.info("Comment thread {} started on SOP {} ({}) by {}", thread.getId(), sopId, anchor, user.email());
        return toThreads(List.of(thread)).get(0);
    }

    /** Owner or approver, while the SOP is submitted or rejected and the thread is open. */
    @Transactional
    public CommentThread reply(UUID sopId, UUID threadId, String body, CurrentUser user) {
        SavedSopEntity sop = library.findVisible(sopId, user);
        require(access.permissions(sop, user).reply(), sop, user);
        SopThreadEntity thread = findThread(sopId, threadId);
        if (thread.isResolved()) {
            throw new AppException(ErrorCode.COMMENT_NOT_ALLOWED, "Thread " + threadId + " is resolved");
        }
        String text = validBody(body);
        Instant now = clock.instant();
        boolean byOwner = access.isOwner(sop, user);
        comments.save(new SopCommentEntity(UUID.randomUUID(), threadId, user.id(), user.name(), byOwner, text, now));
        thread.commented(byOwner, now);
        threads.save(thread);
        log.info("Reply in thread {} of SOP {} by {}", threadId, sopId, user.email());
        return toThreads(List.of(thread)).get(0);
    }

    /**
     * Resolving: the owner or the approver, while they may reply. A resolved thread needs no reply.
     * Reopening (it counts again): the approver only.
     */
    @Transactional
    public CommentThread resolve(UUID sopId, UUID threadId, boolean resolved, CurrentUser user) {
        SavedSopEntity sop = library.findVisible(sopId, user);
        require(access.permissions(sop, user).reply() && (resolved || access.isApprover(user)), sop, user);
        SopThreadEntity thread = findThread(sopId, threadId);
        thread.setResolved(resolved, clock.instant());
        threads.save(thread);
        return toThreads(List.of(thread)).get(0);
    }

    /** An SOP whose comments the user may see (COMMENT_NOT_ALLOWED otherwise). */
    SavedSopEntity sopWithVisibleComments(UUID sopId, CurrentUser user) {
        SavedSopEntity sop = library.findVisible(sopId, user);
        require(access.canSeeComments(sop, user), sop, user);
        return sop;
    }

    /** Every thread of an SOP with its comments, oldest first. */
    List<CommentThread> threadsOf(UUID sopId) {
        return toThreads(threads.findBySopIdOrderByCreatedAt(sopId));
    }

    private SopThreadEntity findThread(UUID sopId, UUID threadId) {
        return threads.findById(threadId)
                .filter(thread -> thread.getSopId().equals(sopId))
                .orElseThrow(() -> new AppException(ErrorCode.THREAD_NOT_FOUND, "No thread " + threadId + " on SOP " + sopId));
    }

    private static void require(boolean allowed, SavedSopEntity sop, CurrentUser user) {
        if (!allowed) {
            throw new AppException(ErrorCode.COMMENT_NOT_ALLOWED,
                    user.email() + " may not comment on SOP " + sop.getId() + " (" + sop.getStatus() + ")");
        }
    }

    private String validBody(String body) {
        String text = body == null ? "" : body.strip();
        if (text.isEmpty() || text.length() > settings.commentMaxChars()) {
            throw new AppException(ErrorCode.COMMENT_INVALID, "Comment length " + text.length());
        }
        return text;
    }

    private static String clip(String quote) {
        String text = quote == null ? "" : quote.strip();
        return text.length() <= QUOTE_MAX ? text : text.substring(0, QUOTE_MAX - 1).strip() + "…";
    }

    private List<CommentThread> toThreads(List<SopThreadEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<CommentThread.Comment>> byThread = comments
                .findByThreadIdInOrderByCreatedAt(entities.stream().map(SopThreadEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(SopCommentEntity::getThreadId,
                        Collectors.mapping(c -> new CommentThread.Comment(c.getId(), c.getAuthorName(), c.isFromOwner(),
                                c.getBody(), c.getCreatedAt()), Collectors.toList())));
        return entities.stream()
                .map(t -> new CommentThread(t.getId(), t.getAnchor(), t.getQuote(), t.isResolved(), t.isAwaitingOwner(),
                        t.getCreatedAt(), byThread.getOrDefault(t.getId(), List.of())))
                .toList();
    }
}
