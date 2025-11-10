package org.repository.scoring.model;

import java.util.List;
import lombok.Builder;

@Builder
public record ScoredRepositoriesResponse(int totalCount, List<ScoredRepositoryDto> repositories) {
}

