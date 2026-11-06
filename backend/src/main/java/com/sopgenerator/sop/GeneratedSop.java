package com.sopgenerator.sop;

import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.SopDocument;
import java.util.List;

/** Output of one generation run, before it is saved. */
public record GeneratedSop(SopDocument document, List<LearnSearchHit> sources, List<String> warnings) {}
