package se.pumfoilgame.infrastructure.persistence.entity;

import io.quarkus.mongodb.panache.common.MongoEntity;
import org.bson.types.ObjectId;

/**
 * MongoDB entity för QueueItem (Panache).
 *
 * <p>Detta är en persistence entity i infrastructure-lagret.
 * Den mappas till domain model {@link se.pumfoilgame.domain.model.QueueItem}
 * via {@link se.pumfoilgame.infrastructure.persistence.mapper.QueueItemMapper}.</p>
 *
 * <p><strong>Collection:</strong> queue</p>
 * <p><strong>Identity:</strong> timestamp (unique index)</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Mutable (MongoDB requirement)</li>
 *   <li>Public fields (Panache style)</li>
 *   <li>No business logic (pure data holder)</li>
 * </ul>
 */
@MongoEntity(collection = "queue")
public class QueueItemEntity {

    /**
     * MongoDB internal ID.
     * Används inte som business identifier (timestamp används istället).
     */
    public ObjectId id;

    /**
     * Unix timestamp (milliseconds) - unique business identifier.
     * Används för FIFO-ordning i kön.
     */
    public long timestamp;

    /**
     * Contestant's email (reference till ContestantEntity).
     */
    public String contestantEmail;

    /**
     * Contestant's namn (denormaliserat för performance).
     */
    public String contestantName;

    /**
     * Default constructor (krävs av MongoDB).
     */
    public QueueItemEntity() {
    }

    /**
     * Constructor med alla fields.
     *
     * @param timestamp när item lades till kön
     * @param contestantEmail contestant's email
     * @param contestantName contestant's namn
     */
    public QueueItemEntity(long timestamp, String contestantEmail, String contestantName) {
        this.timestamp = timestamp;
        this.contestantEmail = contestantEmail;
        this.contestantName = contestantName;
    }
}
