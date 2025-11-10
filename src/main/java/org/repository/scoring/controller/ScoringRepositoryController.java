package org.repository.scoring.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.repository.scoring.model.ScoredRepositoriesResponse;
import org.repository.scoring.service.ScoringRepositoryService;
import org.repository.scoring.validation.ValidCreatedDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.constraints.NotBlank;

@Tag(name = "Repository Scoring", description = "APIs for scoring GitHub repositories")
@Validated
@RestController
public class ScoringRepositoryController {
    @Autowired
    private ScoringRepositoryService scoringRepositoryService;

    /**
     * API to fetch and score GitHub repositories by earliest created date and language.
     *
     * @param earliestCreatedDate (String, required): The earliest created date to filter by.
     * @param language            (String, required): The language to filter by.
     * @return List of scored repositories. Score is calculated based on stars, forks, and recency.
     * Example: /repo/scoring?earliestCreatedDate=2025-01-01&language=Java
     */
    @Operation(
        summary = "Get scored repositories by earliest created date and language",
        description = "Fetch and score GitHub repositories filtered by earliest created date and language. Score is based on stars, forks, and recency. The response includes the total number of repositories and the list of scored repositories."
    )
    @GetMapping("/repo/scoring")
    public ScoredRepositoriesResponse getScoredRepositoriesByDateAndLanguage(
            @Parameter(description = "The earliest created date to filter by (YYYY-MM-DD)", required = true, example = "2025-01-01")
            @RequestParam("earliestCreatedDate")
            @NotBlank(message = "Parameter 'earliestCreatedDate' is required.")
            @ValidCreatedDate
            String earliestCreatedDate,

            @Parameter(description = "The language to filter by", required = true, example = "Java")
            @RequestParam("language")
            @NotBlank(message = "Parameter 'language' is required.")
            String language) {
        return scoringRepositoryService.getScoredRepositories(earliestCreatedDate, language);
    }
}
