package org.repository.scoring.model;

import lombok.Builder;

@Builder
public record RepositoryDto(Long id, String name, String fullName, String description, String language, String createdAt, String updatedAt, String pushedAt,
                            String htmlUrl, int stargazersCount, int forksCount, Boolean archived) {
}
