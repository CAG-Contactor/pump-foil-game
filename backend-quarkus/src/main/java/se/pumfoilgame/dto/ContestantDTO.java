package se.pumfoilgame.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Data Transfer Object för Contestant.
 * Används för REST API-kommunikation.
 *
 * OBS: Name kan vara tom sträng eftersom Go-backend returnerar "" när en contestant
 * har tagits bort från systemet men fortfarande finns i leaderboard.
 * Quarkus-implementationen ska hantera detta bättre.
 */
public record ContestantDTO(
    @JsonProperty("email") String email,
    @JsonProperty("name") String name
) {
    public ContestantDTO {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        if (name == null) {
            throw new IllegalArgumentException("Name cannot be null");
        }
        // OBS: Name kan vara blank (tom sträng) pga Go-backend beteende
    }
}
