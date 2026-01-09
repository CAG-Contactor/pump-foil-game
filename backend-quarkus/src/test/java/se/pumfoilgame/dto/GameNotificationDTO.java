package se.pumfoilgame.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Data Transfer Object för WebSocket game notifications.
 * Typer: InitGame, EndGame, AbortGame
 */
public record GameNotificationDTO(
    @JsonProperty("type") String type,
    @JsonProperty("userid") String userid,
    @JsonProperty("name") String name,
    @JsonProperty("splitTime") Double splitTime,
    @JsonProperty("finishTime") Double finishTime
) {
    public enum NotificationType {
        InitGame,
        EndGame,
        AbortGame
    }

    public boolean isInitGame() {
        return "InitGame".equals(type);
    }

    public boolean isEndGame() {
        return "EndGame".equals(type);
    }

    public boolean isAbortGame() {
        return "AbortGame".equals(type);
    }
}
