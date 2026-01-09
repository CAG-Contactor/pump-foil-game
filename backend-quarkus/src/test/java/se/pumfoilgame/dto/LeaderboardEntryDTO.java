package se.pumfoilgame.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Data Transfer Object för LeaderboardEntry.
 * Representerar en post i leaderboard med deltagare och resultat.
 */
public record LeaderboardEntryDTO(
    @JsonProperty("contestant") ContestantDTO contestant,
    @JsonProperty("result") GameResultDTO result
) {
}
