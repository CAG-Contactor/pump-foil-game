package se.pumfoilgame.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Data Transfer Object för QueueItem.
 * Representerar en deltagare i kön med timestamp.
 */
public record QueueItemDTO(
    @JsonProperty("timestamp") long timestamp,
    @JsonProperty("contestant") ContestantDTO contestant
) {
}
