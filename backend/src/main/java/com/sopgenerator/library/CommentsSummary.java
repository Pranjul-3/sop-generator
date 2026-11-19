package com.sopgenerator.library;

/**
 * AI summary of an SOP's review discussion.
 *
 * @param summary      the stored summary, or null
 * @param current      it covers every comment (false after new comments)
 * @param commentCount comments on the SOP now (all threads)
 * @param offered      there are more comments than review.summary-after-comments
 */
public record CommentsSummary(String summary, boolean current, int commentCount, boolean offered) {}
