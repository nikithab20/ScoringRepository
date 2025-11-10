package org.repository.scoring.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.repository.scoring.client.GitHubSearchClient;
import org.repository.scoring.exception.InvalidGitHubQueryException;
import org.repository.scoring.model.RepositoryDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class ScoringRepositoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GitHubSearchClient gitHubSearchClient; // mock external dependency only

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

    @Test
    @DisplayName("GET /repo/scoring returns scored repositories (200)")
    void getScoredRepositoriesSuccess() throws Exception {
        // Prepare mock external data
        OffsetDateTime now = OffsetDateTime.now();
        RepositoryDto r1 = repo(1, 120, 40, now.minusDays(5), "Java");
        RepositoryDto r2 = repo(2, 10, 5, now.minusDays(50), "Java");
        when(gitHubSearchClient.searchRepositories("2024-01-01", "Java"))
                .thenReturn(List.of(r1, r2));

        mockMvc.perform(get("/repo/scoring")
                        .param("earliestCreatedDate", "2024-01-01")
                        .param("language", "Java")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalCount", is(2)))
                .andExpect(jsonPath("$.repositories", hasSize(2)))
                .andExpect(jsonPath("$.repositories[0].repository.name", is("repo-1")))
                .andExpect(jsonPath("$.repositories[0].score", greaterThan(0.0)))
                .andExpect(jsonPath("$.repositories[1].repository.name", is("repo-2")))
                .andExpect(jsonPath("$.repositories[1].score", greaterThanOrEqualTo(0.0)));
    }

    @Test
    @DisplayName("GET /repo/scoring returns empty list in case of an invalid language (200)")
    void getEmptyScoredRepositories() throws Exception {
        // Prepare mock external data
        OffsetDateTime now = OffsetDateTime.now();
        RepositoryDto r1 = repo(1, 120, 40, now.minusDays(5), "Python");
        RepositoryDto r2 = repo(2, 10, 5, now.minusDays(50), "Java");
        when(gitHubSearchClient.searchRepositories("2024-01-01", "abc"))
                .thenReturn(List.of(r1, r2)); // it is observed that GitHub returns other language repos if appropriate language is not found

        mockMvc.perform(get("/repo/scoring")
                        .param("earliestCreatedDate", "2024-01-01")
                        .param("language", "Java")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalCount", is(0)))
                .andExpect(jsonPath("$.repositories", hasSize(0)));
    }

    @Test
    @DisplayName("Missing earliestCreatedDate -> 400 with validation message")
    void missingEarliestCreatedDate() throws Exception {
        mockMvc.perform(get("/repo/scoring")
                        .param("language", "Java"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error", anyOf(is("Validation Error"), is("Bad Request"))) )
                .andExpect(jsonPath("$.message", containsString("Parameter 'earliestCreatedDate' is required.")));
    }

    @Test
    @DisplayName("Missing language -> 400 with validation message")
    void missingLanguage() throws Exception {
        mockMvc.perform(get("/repo/scoring")
                        .param("earliestCreatedDate", "2024-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message", containsString("Parameter 'language' is required.")));
    }

    @Test
    @DisplayName("Invalid date format -> 400 with custom date validator message")
    void invalidDateFormat() throws Exception {
        mockMvc.perform(get("/repo/scoring")
                        .param("earliestCreatedDate", "2024-13-40")
                        .param("language", "Java"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Invalid Date Format")));
    }

    @Test
    @DisplayName("Future date -> 400 with future date message")
    void futureDate() throws Exception {
        mockMvc.perform(get("/repo/scoring")
                        .param("earliestCreatedDate", "2999-01-01")
                        .param("language", "Java"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Date cannot be in the future")));
    }

    @Test
    @DisplayName("InvalidGitHubQueryException -> 422 with handler body")
    void invalidGitHubQueryException() throws Exception {
        // Simulate downstream failure from GitHubSearchClient; service propagates
        when(gitHubSearchClient.searchRepositories(anyString(), anyString()))
                .thenThrow(new InvalidGitHubQueryException("Invalid GitHub query parameters"));

        mockMvc.perform(get("/repo/scoring")
                        .param("earliestCreatedDate", "2024-01-01")
                        .param("language", "Java"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status", is(422)))
                .andExpect(jsonPath("$.error", is("Unprocessable Entity")))
                .andExpect(jsonPath("$.message", is("Invalid GitHub query parameters")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }
}
