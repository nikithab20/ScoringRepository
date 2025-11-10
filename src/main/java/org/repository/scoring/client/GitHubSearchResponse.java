package org.repository.scoring.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Builder
@Jacksonized
@EqualsAndHashCode
public class GitHubSearchResponse {
    private List<GitHubRepositoryItem> items;
    @JsonProperty("total_count")
    private int totalCount;
}
