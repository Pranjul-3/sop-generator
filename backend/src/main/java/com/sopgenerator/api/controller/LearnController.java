package com.sopgenerator.api.controller;

import com.sopgenerator.domain.LearnSearchHit;
import com.sopgenerator.learn.LearnSourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learn")
@Tag(name = "Microsoft Learn", description = "Search Microsoft Learn for source material")
public class LearnController {

    private final LearnSourceService learnSourceService;

    public LearnController(LearnSourceService learnSourceService) {
        this.learnSourceService = learnSourceService;
    }

    @GetMapping("/search")
    @Operation(summary = "Search Microsoft Learn", description = "Use it to let users pick sources before generating.")
    public List<LearnSearchHit> search(@RequestParam @NotBlank @Size(max = 300) String q) {
        return learnSourceService.search(q);
    }
}
