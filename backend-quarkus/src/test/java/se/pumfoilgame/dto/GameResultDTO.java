package se.pumfoilgame.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Data Transfer Object för GameResult.
 * Innehåller resultatet från ett avslutat spel.
 */
public record GameResultDTO(
    @JsonProperty("splitTime") double splitTime,
    @JsonProperty("endTime") double endTime
) {
    public GameResultDTO {
        if (splitTime < 0) {
            throw new IllegalArgumentException("Split time cannot be negative");
        }
        if (endTime < 0) {
            throw new IllegalArgumentException("End time cannot be negative");
        }
        if (endTime < splitTime) {
            throw new IllegalArgumentException("End time cannot be less than split time");
        }
    }
}
