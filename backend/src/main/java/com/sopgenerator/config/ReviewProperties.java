package com.sopgenerator.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Approval settings (application.yml `review:`). The web app reads them from
 * GET /api/v1/settings/review, so a change here needs no frontend change.
 *
 * @param rejectionReasonMinChars shortest allowed rejection reason (it is required)
 * @param rejectionReasonMaxChars longest allowed rejection reason
 * @param approvalNoteMaxChars    longest allowed approval note (optional)
 * @param commentMaxChars         longest allowed review comment
 * @param summaryAfterComments    a thread with more comments than this offers an AI summary
 */
@Validated
@ConfigurationProperties(prefix = "review")
public record ReviewProperties(
        @Min(1) int rejectionReasonMinChars,
        @Min(1) int rejectionReasonMaxChars,
        @Min(1) int approvalNoteMaxChars,
        @Min(1) int commentMaxChars,
        @Min(1) int summaryAfterComments) {}
