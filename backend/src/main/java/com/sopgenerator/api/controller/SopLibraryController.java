package com.sopgenerator.api.controller;

import com.sopgenerator.library.SavedSop;
import com.sopgenerator.library.SavedSopPage;
import com.sopgenerator.library.SavedVersion;
import com.sopgenerator.library.SopLibraryService;
import com.sopgenerator.library.UpdateSopRequest;
import com.sopgenerator.library.VisibilityRequest;
import com.sopgenerator.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sops")
@Tag(name = "Saved SOPs", description = "List, open, save and delete saved SOPs")
public class SopLibraryController {

    private final SopLibraryService library;

    public SopLibraryController(SopLibraryService library) {
        this.library = library;
    }

    @GetMapping
    @Operation(summary = "List saved SOPs",
            description = "Newest first. Search matches name, number, client or owner. `everyone=false`: your own SOPs; "
                    + "`everyone=true`: other people's SOPs shared with you (never your own).")
    public SavedSopPage list(
            @RequestParam(defaultValue = "") @Size(max = 100) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "false") boolean everyone,
            Authentication authentication) {
        return library.list(CurrentUser.from(authentication), search, page, size, everyone);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Open a saved SOP")
    public SavedSop get(@PathVariable UUID id, Authentication authentication) {
        return library.get(id, CurrentUser.from(authentication));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Save edits", description = "Send the version you loaded; a newer saved version returns 409.")
    public SavedVersion update(@PathVariable UUID id, @Valid @RequestBody UpdateSopRequest request, Authentication authentication) {
        return library.update(id, request, CurrentUser.from(authentication));
    }

    @PatchMapping("/{id}/visibility")
    @Operation(summary = "Make an SOP public or private", description = "Owner only. Returns the new version.")
    public SavedVersion changeVisibility(@PathVariable UUID id, @Valid @RequestBody VisibilityRequest request,
                                        Authentication authentication) {
        return library.changeVisibility(id, request.visibility(), CurrentUser.from(authentication));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a saved SOP")
    public void delete(@PathVariable UUID id, Authentication authentication) {
        library.delete(id, CurrentUser.from(authentication));
    }
}
