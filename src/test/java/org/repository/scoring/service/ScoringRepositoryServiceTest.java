package org.repository.scoring.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.repository.scoring.client.GitHubSearchClient;
import org.repository.scoring.model.RepositoryDto;
import org.repository.scoring.model.ScoredRepositoriesResponse;
import org.repository.scoring.model.ScoredRepositoryDto;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class ScoringRepositoryServiceTest {

    private GitHubSearchClient gitHubSearchClient;
    private ScoringRepositoryService service;

    @BeforeEach
    void setUp() {
        gitHubSearchClient = Mockito.mock(GitHubSearchClient.class);
        service = new ScoringRepositoryService();
        // Inject mock (field injection used in service)
        try {
            var field = ScoringRepositoryService.class.getDeclaredField("gitHubSearchClient");
            field.setAccessible(true);
            field.set(service, gitHubSearchClient);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @DisplayName("Repository score should reflect stars, forks, and recency correctly")
    void testRepositoryScoreCalculationCase1() {
        OffsetDateTime now = OffsetDateTime.now();
        RepositoryDto r1 = repo(1, 99, 50, now.minusDays(3), "Java"); //
        RepositoryDto r2 = repo(2, 250, 200, now.minusDays(30), "Java");
        when(gitHubSearchClient.searchRepositories(eq("2024-01-01"), eq("Java")))
                .thenReturn(List.of(r1, r2));

        ScoredRepositoriesResponse scoredRepositoriesResponse = service.getScoredRepositories("2024-01-01", "Java");
        assertNotNull(scoredRepositoriesResponse);
        assertEquals(2, scoredRepositoriesResponse.totalCount());
        assertNotNull(scoredRepositoriesResponse.repositories());

        List<ScoredRepositoryDto> scoredRepositoryList = scoredRepositoriesResponse.repositories();
        ScoredRepositoryDto scoredRepositoryDto1 = scoredRepositoryList.get(0);
        ScoredRepositoryDto scoredRepositoryDto2 = scoredRepositoryList.get(1);

        assertTrue(scoredRepositoryDto2.score() > scoredRepositoryDto1.score(),
                "Repo 2 should score higher than Repo 1");
    }

    @Test
    @DisplayName("Recent activity should boosts score.")
    void testRepositoryScoreCalculationCase2() {
        OffsetDateTime now = OffsetDateTime.now();
        RepositoryDto r1 = repo(1, 250, 200, now.minusDays(3), "Java"); //
        RepositoryDto r2 = repo(2, 250, 200, now.minusDays(30), "Java");
        when(gitHubSearchClient.searchRepositories(eq("2024-01-01"), eq("Java")))
                .thenReturn(List.of(r1, r2));

        ScoredRepositoriesResponse scoredRepositoriesResponse = service.getScoredRepositories("2024-01-01", "Java");
        assertNotNull(scoredRepositoriesResponse);
        assertEquals(2, scoredRepositoriesResponse.totalCount());
        assertNotNull(scoredRepositoriesResponse.repositories());

        List<ScoredRepositoryDto> scoredRepositoryList = scoredRepositoriesResponse.repositories();
        ScoredRepositoryDto scoredRepositoryDto1 = scoredRepositoryList.get(0);
        ScoredRepositoryDto scoredRepositoryDto2 = scoredRepositoryList.get(1);

        assertTrue(scoredRepositoryDto1.score() > scoredRepositoryDto2.score(),
                "Repo 1 should score higher than Repo 1");
    }

    @Test
    @DisplayName("Old activity (> 365 days) removes recency contribution")
    void oldActivityNoRecency() {
        OffsetDateTime now = OffsetDateTime.now();
        RepositoryDto r1 = repo(1, 250, 200, now.minusDays(400), "Java"); //
        RepositoryDto r2 = repo(2, 250, 200, now.minusDays(390), "Java");
        when(gitHubSearchClient.searchRepositories(eq("2024-01-01"), eq("Java")))
                .thenReturn(List.of(r1, r2));

        ScoredRepositoriesResponse scoredRepositoriesResponse = service.getScoredRepositories("2024-01-01", "Java");
        assertNotNull(scoredRepositoriesResponse);
        assertEquals(2, scoredRepositoriesResponse.totalCount());
        assertNotNull(scoredRepositoriesResponse.repositories());

        List<ScoredRepositoryDto> scoredRepositoryList = scoredRepositoriesResponse.repositories();
        ScoredRepositoryDto scoredRepositoryDto1 = scoredRepositoryList.get(0);
        assertNotNull(scoredRepositoryDto1);
        ScoredRepositoryDto scoredRepositoryDto2 = scoredRepositoryList.get(1);
        assertNotNull(scoredRepositoryDto2);

        assertEquals(scoredRepositoryDto1.score(), scoredRepositoryDto2.score(), "Repo 1 should score higher than Repo 1");
    }

    @Test
    @DisplayName("Handles missing activity timestamps (recency 0) and produces a valid score")
    void missingTimestamps() {
        RepositoryDto r1 = RepositoryDto.builder()
                .id(4L)
                .name("repo-4")
                .fullName("org/repo-4")
                .description("desc4")
                .language("Java")
                .createdAt(null)
                .updatedAt(null)
                .pushedAt(null)
                .htmlUrl("https://example.com/repo-4")
                .stargazersCount(20)
                .forksCount(10)
                .archived(false)
                .build();
        when(gitHubSearchClient.searchRepositories(eq("2024-01-01"), eq("Java")))
                .thenReturn(List.of(r1));

        ScoredRepositoriesResponse scoredRepositoriesResponse = service.getScoredRepositories("2024-01-01", "Java");
        assertNotNull(scoredRepositoriesResponse);
        assertEquals(1, scoredRepositoriesResponse.totalCount());
        assertNotNull(scoredRepositoriesResponse.repositories());

        List<ScoredRepositoryDto> scoredRepositoryList = scoredRepositoriesResponse.repositories();
        ScoredRepositoryDto scoredRepositoryDto = scoredRepositoryList.getFirst();
        assertNotNull(scoredRepositoryDto);

        double score = scoredRepositoryDto.score();
        assertTrue(Double.isFinite(score), "Score should be a finite number");
        assertTrue(score >= 0.0, "Score should be non-negative");
    }


    private RepositoryDto repo(long id, int stars, int forks, OffsetDateTime activity, String language) {
        return RepositoryDto.builder()
                .id(id)
                .name("repo-" + id)
                .fullName("org/repo-" + id)
                .description("desc" + id)
                .language(language)
                .htmlUrl("https://example.com/repo-" + id)
                .createdAt(activity.toString())
                .updatedAt(activity.toString())
                .pushedAt(activity.toString())
                .stargazersCount(stars)
                .forksCount(forks)
                .archived(false)
                .build();
    }
}
