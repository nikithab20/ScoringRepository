package org.repository.scoring.model;

import lombok.Builder;

@Builder
public record ScoredRepositoryDto(RepositoryDto repository, double score) {
}
