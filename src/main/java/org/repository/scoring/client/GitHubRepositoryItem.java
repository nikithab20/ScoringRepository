package org.repository.scoring.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.extern.jackson.Jacksonized;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Builder
@Jacksonized
@EqualsAndHashCode
@ToString
public class GitHubRepositoryItem {
    @JsonProperty("id")
    private final long id;
    @JsonProperty("name")
    private final String name;
    @JsonProperty("full_name")
    private final String fullName;
    @JsonProperty("description")
    private final String description;
    @JsonProperty("language")
    private final String language;
    @JsonProperty("html_url")
    private final String htmlUrl;
    @JsonProperty("created_at")
    private final String createdAt;
    @JsonProperty("updated_at")
    private final String updatedAt;
    @JsonProperty("pushed_at")
    private final String pushedAt;
    @JsonProperty("stargazers_count")
    private final int stargazersCount;
    @JsonProperty("forks_count")
    private final int forksCount;
    @JsonProperty("archived")
    private final boolean archived;
}
