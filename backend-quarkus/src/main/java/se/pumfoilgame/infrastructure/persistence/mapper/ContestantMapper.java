package se.pumfoilgame.infrastructure.persistence.mapper;

import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.infrastructure.persistence.entity.ContestantEntity;

/**
 * Mapper mellan Contestant domain model och ContestantEntity.
 *
 * <p>Detta är en mapper i infrastructure-lagret som konverterar mellan
 * domain modellen (immutable, business logic) och persistence entity
 * (mutable, no logic).</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Stateless utility class med static methods</li>
 *   <li>Inga beroenden på andra services</li>
 *   <li>Null-safe (kastar exception vid null-input)</li>
 * </ul>
 */
public final class ContestantMapper {

    /**
     * Private constructor för att förhindra instantiering.
     */
    private ContestantMapper() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    /**
     * Konverterar domain model till entity.
     *
     * @param contestant domain model
     * @return entity för MongoDB persistence
     * @throws NullPointerException om contestant är null
     */
    public static ContestantEntity toEntity(Contestant contestant) {
        if (contestant == null) {
            throw new NullPointerException("Contestant cannot be null");
        }
        return new ContestantEntity(contestant.getEmail(), contestant.getName());
    }

    /**
     * Konverterar entity till domain model.
     *
     * @param entity MongoDB entity
     * @return immutable domain model
     * @throws NullPointerException om entity är null
     */
    public static Contestant toDomain(ContestantEntity entity) {
        if (entity == null) {
            throw new NullPointerException("ContestantEntity cannot be null");
        }
        return new Contestant(entity.email, entity.name);
    }
}
