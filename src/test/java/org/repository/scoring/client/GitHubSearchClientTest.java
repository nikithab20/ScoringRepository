package org.repository.scoring.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.repository.scoring.model.RepositoryDto;
import org.springframework.http.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GitHubSearchClientTest {

    private RestTemplate restTemplate;
    private GitHubSearchClient client;

    @BeforeEach
    void setUp() {
        restTemplate = Mockito.mock(RestTemplate.class);
        client = new GitHubSearchClient(restTemplate);
    }

    private GitHubRepositoryItem item(long id, String name, String language) {
        return GitHubRepositoryItem.builder()
                .id(id)
                .name(name)
                .fullName(name + "-full")
                .description("desc-" + name)
                .language(language)
                .htmlUrl("https://github.com/acme/" + name)
                .createdAt("2024-01-10T12:00:00Z")
                .updatedAt("2024-01-11T12:00:00Z")
                .pushedAt("2024-01-12T12:00:00Z")
                .stargazersCount(5)
                .forksCount(1)
                .archived(false)
                .build();
    }

    private ResponseEntity<GitHubSearchResponse> responseWithItems(List<GitHubRepositoryItem> items) {
        GitHubSearchResponse body = GitHubSearchResponse.builder()
                .items(items)
                .totalCount(items.size())
                .build();
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    private URI buildSearchUri(String earliestCreatedDate, String language) {
        List<String> parts = new ArrayList<>();
        parts.add("created:>=" + "2024-01-01");
        parts.add("language:" + "Java");
        String query = String.join(" ", parts);

        return UriComponentsBuilder
                .fromHttpUrl("https://api.github.com/search/repositories")
                .queryParam("q", query)
                .queryParam("per_page", 100)  // Get maximum results per request (100 is the max allowed)
                .encode(StandardCharsets.UTF_8)
                .build()
                .toUri();
    }

    @Test
    @DisplayName("Returns only matching language repositories (happy path)")
    void searchRepositories_filtersLanguage_match() throws URISyntaxException, MalformedURLException {
        // Arrange
        GitHubRepositoryItem java1 = item(1L, "repo1", "Java");
        GitHubRepositoryItem java2 = item(2L, "repo2", "Java");
        URL buildSearchUri = buildSearchUri("2024-01-01", "Java").toURL();
        when(restTemplate.exchange(eq(buildSearchUri.toURI()), eq(HttpMethod.GET), any(HttpEntity.class), eq(GitHubSearchResponse.class)))
                .thenReturn(responseWithItems(List.of(java1, java2)));

        // Act
        List<RepositoryDto> result = client.searchRepositories("2024-01-01", "Java");

        // Assert
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(r -> "Java".equals(r.language())));
    }

    @Test
    @DisplayName("Non-matching language results are filtered out")
    void searchRepositories_filtersOutNonMatchingLanguages() {
        GitHubRepositoryItem py = item(10L, "pyrepo", "Python");
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(GitHubSearchResponse.class)))
                .thenReturn(responseWithItems(List.of(py)));

        List<RepositoryDto> result = client.searchRepositories("2024-01-01", "Java");
        assertTrue(result.isEmpty(), "Expected empty list when no repo matches language filter");
    }

    @Test
    @DisplayName("Returns empty list when response body is null")
    void searchRepositories_nullBody() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(GitHubSearchResponse.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

        List<RepositoryDto> result = client.searchRepositories("2024-01-01", "Java");
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Returns empty list when items list is null")
    void searchRepositories_itemsNull() {
        GitHubSearchResponse body = GitHubSearchResponse.builder()
                .items(null)
                .totalCount(0)
                .build();
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(GitHubSearchResponse.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        List<RepositoryDto> result = client.searchRepositories("2024-01-01", "Java");
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Returns empty list when rate limit (403) triggers exception")
    void searchRepositories_rateLimit() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(GitHubSearchResponse.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.FORBIDDEN, "Forbidden"));

        List<RepositoryDto> result = client.searchRepositories("2024-01-01", "Java");
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Query contains created and language criteria")
    void searchRepositories_queryBuiltProperly() {
        GitHubRepositoryItem java1 = item(1L, "repo1", "Java");
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(GitHubSearchResponse.class)))
                .thenReturn(responseWithItems(List.of(java1)));

        client.searchRepositories("2024-02-15", "Java");

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).exchange(uriCaptor.capture(), eq(HttpMethod.GET), any(HttpEntity.class), eq(GitHubSearchResponse.class));
        String uriString = uriCaptor.getValue().toString();
        assertTrue(uriString.contains("created:%3E%3D2024-02-15"), "URI should contain encoded created filter");
        assertTrue(uriString.contains("language:Java"), "URI should contain language filter");
    }
}


