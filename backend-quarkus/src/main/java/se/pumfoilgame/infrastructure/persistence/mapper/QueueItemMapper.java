package se.pumfoilgame.infrastructure.persistence.mapper;

import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.QueueItem;
import se.pumfoilgame.infrastructure.persistence.entity.QueueItemEntity;

/**
 * Mapper mellan QueueItem domain model och QueueItemEntity.
 *
 * <p>Detta är en mapper i infrastructure-lagret som konverterar mellan
 * domain modellen (immutable, business logic) och persistence entity
 * (mutable, no logic).</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Stateless utility class med static methods</li>
 *   <li>Hanterar denormalisering (contestant data inbakat i entity)</li>
 *   <li>Null-safe (kastar exception vid null-input)</li>
 * </ul>
 */
public final class QueueItemMapper {

    /**
     * Private constructor för att förhindra instantiering.
     */
    private QueueItemMapper() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    /**
     * Konverterar domain model till entity.
     *
     * @param queueItem domain model
     * @return entity för MongoDB persistence
     * @throws NullPointerException om queueItem är null
     */
    public static QueueItemEntity toEntity(QueueItem queueItem) {
        if (queueItem == null) {
            throw new NullPointerException("QueueItem cannot be null");
        }
        return new QueueItemEntity(
            queueItem.getTimestamp(),
            queueItem.getContestant().getEmail(),
            queueItem.getContestant().getName()
        );
    }

    /**
     * Konverterar entity till domain model.
     *
     * @param entity MongoDB entity
     * @return immutable domain model
     * @throws NullPointerException om entity är null
     */
    public static QueueItem toDomain(QueueItemEntity entity) {
        if (entity == null) {
            throw new NullPointerException("QueueItemEntity cannot be null");
        }
        Contestant contestant = new Contestant(entity.contestantEmail, entity.contestantName);
        return new QueueItem(entity.timestamp, contestant);
    }
}
