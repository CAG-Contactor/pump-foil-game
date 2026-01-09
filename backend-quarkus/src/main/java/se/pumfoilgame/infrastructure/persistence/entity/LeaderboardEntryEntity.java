package se.pumfoilgame.infrastructure.persistence.entity;

import io.quarkus.mongodb.panache.common.MongoEntity;
import org.bson.types.ObjectId;

/**
 * MongoDB entity för LeaderboardEntry (Panache).
 *
 * <p>Detta är en persistence entity i infrastructure-lagret.
 * Den mappas till domain model {@link se.pumfoilgame.domain.model.LeaderboardEntry}
 * via {@link se.pumfoilgame.infrastructure.persistence.mapper.LeaderboardEntryMapper}.</p>
 *
 * <p><strong>Collection:</strong> leaderboard</p>
 * <p><strong>Identity:</strong> contestantEmail (unique index)</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Mutable (MongoDB requirement)</li>
 *   <li>Public fields (Panache style)</li>
 *   <li>No business logic (pure data holder)</li>
 *   <li>Denormaliserat design för query performance</li>
 * </ul>
 */
@MongoEntity(collection = "leaderboard")
public class LeaderboardEntryEntity {

    /**
     * MongoDB internal ID.
     * Används inte som business identifier (contestantEmail används istället).
     */
    public ObjectId id;

    /**
     * Contestant's email - unique business identifier.
     */
    public String contestantEmail;

    /**
     * Contestant's namn (denormaliserat).
     */
    public String contestantName;

    /**
     * Split-tid i sekunder.
     */
    public double splitTime;

    /**
     * Slut-tid i sekunder.
     */
    public double endTime;

    /**
     * Default constructor (krävs av MongoDB).
     */
    public LeaderboardEntryEntity() {
    }

    /**
     * Constructor med alla fields.
     *
     * @param contestantEmail contestant's email
     * @param contestantName contestant's namn
     * @param splitTime split-tid i sekunder
     * @param endTime slut-tid i sekunder
     */
    public LeaderboardEntryEntity(String contestantEmail, String contestantName,
                                   double splitTime, double endTime) {
        this.contestantEmail = contestantEmail;
        this.contestantName = contestantName;
        this.splitTime = splitTime;
        this.endTime = endTime;
    }
}
