package org.repository.scoring.service;

import static java.lang.Long.MAX_VALUE;
import org.repository.scoring.client.GitHubSearchClient;
import org.repository.scoring.model.RepositoryDto;
import org.repository.scoring.model.ScoredRepositoryDto;
import org.repository.scoring.model.ScoredRepositoriesResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ScoringRepositoryService {
    @Autowired
    private GitHubSearchClient gitHubSearchClient;

    /**
     * Retrieves repositories filtered by earliest creation date and language from GitHub, then computes a score for each.
     * Controller has already validated non-null / format / not-blank constraints.
     */
    public ScoredRepositoriesResponse getScoredRepositories(final String earliestCreatedDate, final String language) {
        List<RepositoryDto> repositoriesFromGitHub = gitHubSearchClient.searchRepositories(earliestCreatedDate, language);

        // Pre-calculate current time once for all repositories
        OffsetDateTime now = OffsetDateTime.now();
        List<ScoredRepositoryDto> scoredList = repositoriesFromGitHub.parallelStream()
                .map(repo -> ScoredRepositoryDto.builder()
                        .repository(repo)
                        .score(calculateScoreOptimized(repo, now))
                        .build())
                .toList();
        return new ScoredRepositoriesResponse(scoredList.size(), scoredList);
    }

    /**
     * Calculates final composite score by combining three components:
     * <ol>
     *   <li>Stars (log10 scale → capped → weighted 42.5%)</li>
     *   <li>Forks (log10 scale → capped → weighted 42.5%)</li>
     *   <li>Recency (tier → scaled 0–100 → weighted 15%)</li>
     * </ol>
     * @param repo repository domain object.
     * @param now pre-captured current time to ensure deterministic & efficient daysSinceActivity calculations.
     * @return score rounded to 2 decimal places.
     */
    private double calculateScoreOptimized(final RepositoryDto repo, final OffsetDateTime now) {
        int stars = repo.stargazersCount();
        int forks = repo.forksCount();
        long daysSinceActivity = daysSinceLastActivityOptimized(repo, now);

        // Calculate individual score components
        double starScore = calculateStarScore(stars) * 0.425;  // 42.5% weight
        double forkScore = calculateForkScore(forks) * 0.425;  // 42.5% weight
        double recencyScore = calculateRecencyScore(daysSinceActivity) * 0.15;  // 15% weight

        // Calculate final score and ensure it's within valid bounds
        double score = starScore + forkScore + recencyScore;
        return roundScore(score);
    }

    /**
     * Log-scaled star score before weighting (range 0–100). Formula: {@code min(100, log10(stars + 1) * 20)}.
     * @param stars stargazer count (non-negative).
     * @return raw star score in [0,100].
     */
    private double calculateStarScore(final int stars) {
        double logScore = Math.log10(stars + 1) * 20.0;  // Scale logarithmic value
        return Math.min(100.0, logScore);  // Cap at 100
    }

    /**
     * Log-scaled fork score before weighting (range 0–100). Formula identical to star score.
     * @param forks fork count (non-negative).
     * @return raw fork score in [0,100].
     */
    private double calculateForkScore(final int forks) {
        double logScore = Math.log10(forks + 1) * 20.0;  //
        return Math.min(100.0, logScore);  // Scale 0 to 100
    }

    /**
     * Converts a discrete recency boost (0–25) into a 0–100 scale: {@code (boost / 25) * 100}.
     * Actual weighted contribution is 15% for recency of update.
     * @param daysSinceActivity days since the most recent activity; MAX_VALUE indicates unknown/unparsable timestamp.
     * @return raw recency score in [0,100].
     */
    private double calculateRecencyScore(final long daysSinceActivity) {
        double recencyBoost = recencyBoost(daysSinceActivity);
        return (recencyBoost / 25.0) * 100.0;  // Scale 0 to 100
    }

    private String firstNonBlank(final String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    /**
     * Selects the most relevant timestamp (preferring push, then update, then creation) and computes full days elapsed.
     * @param repo repository whose timestamps are inspected.
     * @param now cached current time to avoid repeated system calls.
     * @return days since last activity, or {@link java.lang.Long#MAX_VALUE} when timestamps are missing/unparsable.
     */
    private long daysSinceLastActivityOptimized(final RepositoryDto repo, final OffsetDateTime now) {
        String timestamp = firstNonBlank(repo.pushedAt(), repo.updatedAt(), repo.createdAt());
        if (timestamp == null || timestamp.isBlank())
            return MAX_VALUE;
        try {
            OffsetDateTime then = OffsetDateTime.parse(timestamp);
            return Duration.between(then, now).toDays();
        } catch (DateTimeParseException e) {
            return MAX_VALUE;
        }
    }

    /**
     * Maps days since activity to a discrete boost used by recency scoring.
     * @param days days since last activity or MAX_VALUE if unknown.
     * @return recency boost in {25,20,12,6,2,0}.
     */
    private double recencyBoost(final long days) {
        if (days == MAX_VALUE) return 0.0;          // Handle invalid dates
        if (days <= 7) return 25.0;                     // Premium weight for activities in the last week
        if (days <= 30) return 20.0;                    // High weight for activities in the last month
        if (days <= 90) return 12.0;                    // Moderate weight for activities in the last 3 months
        if (days <= 180) return 6.0;                    // Minor weight for activities in the last 6 months
        if (days <= 365) return 2.0;                    // Minimal weight for activities in the last year
        return 0.0;                                      // No weight for activities older than 1 year
    }

    private double roundScore(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return 0.0d;
        return java.math.BigDecimal.valueOf(value)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .doubleValue();
    }
}
