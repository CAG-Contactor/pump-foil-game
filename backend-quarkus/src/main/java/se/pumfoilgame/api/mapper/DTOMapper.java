package se.pumfoilgame.api.mapper;

import se.pumfoilgame.domain.model.*;
import se.pumfoilgame.dto.*;

/**
 * Mapper mellan domain models och DTOs.
 *
 * <p>Detta är en utility class för att konvertera mellan domain layer
 * och presentation layer (REST API).</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Stateless utility class</li>
 *   <li>Static methods för konvertering</li>
 *   <li>Null-safe operationer</li>
 * </ul>
 */
public final class DTOMapper {

    private DTOMapper() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    // ========== Contestant Mappings ==========

    public static ContestantDTO toDTO(Contestant contestant) {
        if (contestant == null) {
            throw new NullPointerException("Contestant cannot be null");
        }
        return new ContestantDTO(contestant.getEmail(), contestant.getName());
    }

    public static Contestant toContestant(ContestantDTO dto) {
        if (dto == null) {
            throw new NullPointerException("ContestantDTO cannot be null");
        }
        return new Contestant(dto.email(), dto.name());
    }

    // ========== QueueItem Mappings ==========

    public static QueueItemDTO toDTO(QueueItem queueItem) {
        if (queueItem == null) {
            throw new NullPointerException("QueueItem cannot be null");
        }
        return new QueueItemDTO(
            queueItem.getTimestamp(),
            toDTO(queueItem.getContestant())
        );
    }

    // ========== GameResult Mappings ==========

    public static GameResultDTO toDTO(GameResult result) {
        if (result == null) {
            throw new NullPointerException("GameResult cannot be null");
        }
        return new GameResultDTO(result.splitTime(), result.endTime());
    }

    public static GameResult toGameResult(GameResultDTO dto) {
        if (dto == null) {
            throw new NullPointerException("GameResultDTO cannot be null");
        }
        return new GameResult(dto.splitTime(), dto.endTime());
    }

    // ========== LeaderboardEntry Mappings ==========

    public static LeaderboardEntryDTO toDTO(LeaderboardEntry entry) {
        if (entry == null) {
            throw new NullPointerException("LeaderboardEntry cannot be null");
        }
        return new LeaderboardEntryDTO(
            toDTO(entry.getContestant()),
            toDTO(entry.getResult())
        );
    }
}
