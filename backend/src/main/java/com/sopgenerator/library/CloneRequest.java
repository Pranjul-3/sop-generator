package com.sopgenerator.library;

import com.sopgenerator.common.InputPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Name of the copy; it must be unique among the user's SOPs. */
public record CloneRequest(@NotBlank @Size(max = 200) @Pattern(regexp = InputPatterns.TEXT) String sopName) {}
