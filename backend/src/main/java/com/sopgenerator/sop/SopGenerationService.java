package com.sopgenerator.sop;

import com.sopgenerator.ai.AiProvider;
import com.sopgenerator.ai.AiSopDraft;
import com.sopgenerator.ai.SopDraftParser;
import com.sopgenerator.ai.SopPromptBuilder;
import com.sopgenerator.api.dto.GenerateSopRequest;
import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.domain.LearnSource;
import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.domain.SopMetadata;
import com.sopgenerator.learn.LearnSourceService;
import com.sopgenerator.safety.SensitiveDataScanner;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Orchestrates SOP generation: load sources, prompt the AI, parse, add metadata, scan. */
@Service
public class SopGenerationService {

    private static final Logger log = LoggerFactory.getLogger(SopGenerationService.class);

    private final LearnSourceService learnSourceService;
    private final SopPromptBuilder promptBuilder;
    private final AiProvider aiProvider;
    private final SopDraftParser draftParser;
    private final SopMetadataFactory metadataFactory;
    private final SensitiveDataScanner scanner;

    public SopGenerationService(
            LearnSourceService learnSourceService,
            SopPromptBuilder promptBuilder,
            AiProvider aiProvider,
            SopDraftParser draftParser,
            SopMetadataFactory metadataFactory,
            SensitiveDataScanner scanner) {
        this.learnSourceService = learnSourceService;
        this.promptBuilder = promptBuilder;
        this.aiProvider = aiProvider;
        this.draftParser = draftParser;
        this.metadataFactory = metadataFactory;
        this.scanner = scanner;
    }

    public GeneratedSop generate(GenerateSopRequest request) {
        long started = System.currentTimeMillis();
        List<LearnSource> sources = learnSourceService.loadSources(request.context(), request.sourceUrls());

        String reply = aiProvider.complete(
                promptBuilder.build(request.context(), request.metadata().clientName(), sources));
        AiSopDraft draft = draftParser.parse(reply);

        SopMetadata metadata = metadataFactory.create(request.metadata(), draft.sopName());
        // Definitions are listed A→Z (the export sorts them again, after any edits).
        SopDocument document = new SopDocument(metadata, draft.content().withDefinitionsSorted());
        List<String> warnings = scanner.scan(draft.content());

        log.info("Generated SOP from {} source(s) in {} ms with {} warning(s)",
                sources.size(), System.currentTimeMillis() - started, warnings.size());
        List<LearnSearchHit> usedSources = sources.stream()
                .map(source -> new LearnSearchHit(source.title(), source.url(), ""))
                .toList();
        return new GeneratedSop(document, usedSources, warnings);
    }
}
