package com.sopgenerator.library;

/** Approve (note optional) or reject (reason required). Lengths come from ReviewProperties. */
public record ReviewDecision(String note) {}
