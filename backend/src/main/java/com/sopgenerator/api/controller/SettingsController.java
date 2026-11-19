package com.sopgenerator.api.controller;

import com.sopgenerator.config.ReviewProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
@Tag(name = "Settings", description = "Server settings the web app follows")
public class SettingsController {

    private final ReviewProperties review;

    public SettingsController(ReviewProperties review) {
        this.review = review;
    }

    @GetMapping("/review")
    @Operation(summary = "Approval settings", description = "Length limits and the comment count that offers an AI summary.")
    public ReviewProperties review() {
        return review;
    }
}
