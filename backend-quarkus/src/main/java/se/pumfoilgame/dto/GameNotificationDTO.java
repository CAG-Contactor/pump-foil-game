package se.pumfoilgame.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Data Transfer Object för WebSocket game notifications.
 * Typer: InitGame, EndGame, AbortGame
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GameNotificationDTO(
    @JsonProperty("type") String type,
    @JsonProperty("userid") String userid,
    @JsonProperty("name") String name,
    @JsonProperty("splitTime") Double splitTime,
    @JsonProperty("finishTime") Double finishTime
) {
    // Helper methods removed to avoid Jackson serialization issues
    // Use type.equals("InitGame") instead
}
