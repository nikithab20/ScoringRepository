package org.repository.scoring.client;

import org.repository.scoring.model.RepositoryDto;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class GitHubSearchClient {

    private static final String GITHUB_SEARCH_URL = "https://api.github.com/search/repositories";
    private static final String GITHUB_ACCEPT_HEADER = "application/vnd.github+json";
    private final RestTemplate restTemplate;

    public GitHubSearchClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public List<RepositoryDto> searchRepositories(final String earliestCreatedDate, final String language) {
        long startTime = System.currentTimeMillis();
        List<RepositoryDto>  repositoryDtos;
        try {
            log.info("Initiating GitHub search for language={}, created>={}", language, earliestCreatedDate);
            GitHubSearchResponse response = executeGitHubSearch(earliestCreatedDate, language);
            long endTime = System.currentTimeMillis();
            log.info("GitHub search API invocation time: {} ms", (endTime - startTime));

            if (response == null || response.getItems() == null) {
                log.info("GitHub search returned no data for language={}, created>={}", language, earliestCreatedDate);
                return new ArrayList<>();
            }

            repositoryDtos = mapToRepositoryDtos(response.getItems(), language);
            if (repositoryDtos.isEmpty()) {
                log.info("No repositories matched the language filter for language={}, created>={}", language, earliestCreatedDate);
                return new ArrayList<>();
            }
        } catch (Exception e) {
            log.error("GitHub search failed for language={}, created>={}: {}", language, earliestCreatedDate, e.getMessage());
            return new ArrayList<>();
        }
        return repositoryDtos;
    }

    private URI buildSearchUri(String earliestCreatedDate, String language) {
        List<String> parts = new ArrayList<>();
        parts.add("created:>=" + earliestCreatedDate);
        parts.add("language:" + language);
        String query = String.join(" ", parts);

        return UriComponentsBuilder
                .fromHttpUrl(GITHUB_SEARCH_URL)
                .queryParam("q", query)
                .queryParam("per_page", 100)  // Get maximum results per request (100 is the max allowed)
                .encode(StandardCharsets.UTF_8)
                .build()
                .toUri();
    }

    private GitHubSearchResponse executeGitHubSearch(final String earliestCreatedDate, final String language) {
        final HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT, GITHUB_ACCEPT_HEADER);
        headers.set(HttpHeaders.ACCEPT_ENCODING, "gzip, deflate");
        headers.set(HttpHeaders.USER_AGENT, "Java-SpringBoot-App/1.0");
        headers.set(HttpHeaders.CONNECTION, "keep-alive");
        headers.set("X-GitHub-Api-Version", "2022-11-28");

        String githubToken = System.getenv("GITHUB_TOKEN");
        if (githubToken != null && !githubToken.isEmpty()) {
            log.debug("Using Github Token for authentication");
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + githubToken);
        }

        HttpEntity<String> entity = new HttpEntity<>(headers);

        final URI uri = buildSearchUri(earliestCreatedDate, language);

        try {
            ResponseEntity<GitHubSearchResponse> response = restTemplate.exchange(
                    uri, HttpMethod.GET, entity, GitHubSearchResponse.class);
            return response.getBody();
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().value() == 403) {
                throw new RuntimeException("Rate limit exceeded! Wait before making more requests", ex);
            } else if (ex.getStatusCode().value() == 422) {
                throw new RuntimeException("GitHub API validation error", ex);
            }
            throw new RuntimeException("GitHub API call failed", ex);
        } catch (Exception ex) {
            throw new RuntimeException("Unexpected error during GitHub search" , ex);
        }
    }

    private List<RepositoryDto> mapToRepositoryDtos(final List<GitHubRepositoryItem> items,
                                                    final String language) {
        return items.stream()
                // It is observed that GitHub may return items not matching the language filter in case of ambiguous languages
                .filter(item -> language.equalsIgnoreCase(item.getLanguage()))
                .map(this::mapToRepositoryDto)
                .toList();
    }

    private RepositoryDto mapToRepositoryDto(GitHubRepositoryItem item) {
        return RepositoryDto.builder()
                .id(item.getId())
                .name(item.getName())
                .fullName(item.getFullName())
                .description(item.getDescription())
                .language(item.getLanguage())
                .htmlUrl(item.getHtmlUrl())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .pushedAt(item.getPushedAt())
                .stargazersCount(item.getStargazersCount())
                .forksCount(item.getForksCount())
                .archived(item.isArchived())
                .build();
    }
}

