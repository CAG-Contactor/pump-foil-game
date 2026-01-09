package se.pumfoilgame.infrastructure.persistence.entity;

import io.quarkus.mongodb.panache.common.MongoEntity;
import org.bson.types.ObjectId;

/**
 * MongoDB entity för Contestant (Panache).
 *
 * <p>Detta är en persistence entity i infrastructure-lagret.
 * Den mappas till domain model {@link se.pumfoilgame.domain.model.Contestant}
 * via {@link se.pumfoilgame.infrastructure.persistence.mapper.ContestantMapper}.</p>
 *
 * <p><strong>Collection:</strong> contestants</p>
 * <p><strong>Identity:</strong> email (unique index)</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Mutable (MongoDB requirement)</li>
 *   <li>Public fields (Panache style)</li>
 *   <li>No business logic (pure data holder)</li>
 * </ul>
 */
@MongoEntity(collection = "contestants")
public class ContestantEntity {

    /**
     * MongoDB internal ID.
     * Används inte som business identifier (email används istället).
     */
    public ObjectId id;

    /**
     * Contestant's email - unique business identifier.
     */
    public String email;

    /**
     * Contestant's namn.
     */
    public String name;

    /**
     * Default constructor (krävs av MongoDB).
     */
    public ContestantEntity() {
    }

    /**
     * Constructor med alla fields.
     *
     * @param email contestant's email
     * @param name contestant's namn
     */
    public ContestantEntity(String email, String name) {
        this.email = email;
        this.name = name;
    }
}
