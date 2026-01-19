package se.pumfoilgame.infrastructure.persistence.mapper;

import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.GameResult;
import se.pumfoilgame.domain.model.LeaderboardEntry;
import se.pumfoilgame.infrastructure.persistence.entity.LeaderboardEntryEntity;

/**
 * Mapper mellan LeaderboardEntry domain model och LeaderboardEntryEntity.
 *
 * <p>Detta är en mapper i infrastructure-lagret som konverterar mellan
 * domain modellen (immutable, business logic) och persistence entity
 * (mutable, no logic).</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Stateless utility class med static methods</li>
 *   <li>Hanterar denormalisering (contestant + result data inbakat)</li>
 *   <li>Null-safe (kastar exception vid null-input)</li>
 * </ul>
 */
public final class LeaderboardEntryMapper {

    /**
     * Private constructor för att förhindra instantiering.
     */
    private LeaderboardEntryMapper() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    /**
     * Konverterar domain model till entity.
     *
     * @param entry domain model
     * @return entity för MongoDB persistence
     * @throws NullPointerException om entry är null
     */
    public static LeaderboardEntryEntity toEntity(LeaderboardEntry entry) {
        if (entry == null) {
            throw new NullPointerException("LeaderboardEntry cannot be null");
        }
        return new LeaderboardEntryEntity(
            entry.getContestant().getEmail(),
            entry.getContestant().getName(),
            entry.getResult().splitTime(),
            entry.getResult().endTime()
        );
    }

    /**
     * Konverterar entity till domain model.
     *
     * @param entity MongoDB entity
     * @return immutable domain model
     * @throws NullPointerException om entity är null
     */
    public static LeaderboardEntry toDomain(LeaderboardEntryEntity entity) {
        if (entity == null) {
            throw new NullPointerException("LeaderboardEntryEntity cannot be null");
        }
        Contestant contestant = new Contestant(entity.contestantEmail, entity.contestantName);
        GameResult result = new GameResult(entity.splitTime, entity.endTime);
        return new LeaderboardEntry(contestant, result);
    }
}
