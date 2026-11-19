package com.sopgenerator.api.controller;

import com.sopgenerator.library.SavedSop;
import com.sopgenerator.library.SopLibraryService;
import com.sopgenerator.sop.GeneratedSop;
import com.sopgenerator.api.dto.GenerateSopRequest;
import com.sopgenerator.api.dto.GenerateSopResponse;
import com.sopgenerator.api.dto.SuggestNameRequest;
import com.sopgenerator.api.dto.SuggestNameResponse;
import com.sopgenerator.security.CurrentUser;
import com.sopgenerator.sop.SopGenerationService;
import com.sopgenerator.sop.SopNameService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sop")
@Tag(name = "SOP", description = "Generate Standard Operating Procedures (download them from Saved SOPs once approved)")
public class SopController {

    private static final Logger log = LoggerFactory.getLogger(SopController.class);

    private final SopGenerationService generationService;
    private final SopNameService nameService;
    private final SopLibraryService library;

    public SopController(SopGenerationService generationService, SopNameService nameService, SopLibraryService library) {
        this.generationService = generationService;
        this.nameService = nameService;
        this.library = library;
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate an SOP",
            description = "Finds Microsoft Learn content for the context and asks the AI to write the SOP, "
                    + "then saves it as the user's draft. The SOP name must be free (see name-check). This can take 1–3 minutes.")
    public GenerateSopResponse generate(@Valid @RequestBody GenerateSopRequest request, Authentication authentication) {
        CurrentUser user = CurrentUser.from(authentication);
        log.info("SOP generation requested by {}", user.email());
        // Checked first, so the AI is not used for an SOP that could not be saved.
        library.requireNameAvailable(request.metadata().sopName(), user);
        GeneratedSop generated = generationService.generate(request);
        SavedSop saved = library.saveGenerated(generated, request.context().strip(), request.visibility(), user);
        return new GenerateSopResponse(saved.id(), saved.version(), saved.document(), saved.sources(), saved.warnings(),
                saved.visibility());
    }

    @PostMapping("/suggest-name")
    @Operation(summary = "Suggest an SOP name", description = "Asks the AI for a short title based on the task description.")
    public SuggestNameResponse suggestName(@Valid @RequestBody SuggestNameRequest request) {
        return new SuggestNameResponse(nameService.suggest(request.context()));
    }
}
