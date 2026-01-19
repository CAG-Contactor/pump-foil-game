package se.pumfoilgame.domain.model;

/**
 * Domain Event - Spel avslutat.
 *
 * <p>Detta event emitteras när ett spel avslutas med ett resultat.
 * Namnet är i past tense (händelsen har redan inträffat).</p>
 *
 * <p><strong>Event Properties:</strong></p>
 * <ul>
 *   <li>result - Spelresultatet</li>
 *   <li>timestamp - När händelsen inträffade</li>
 * </ul>
 *
 * @param result spelresultat
 * @param timestamp när händelsen inträffade (Unix milliseconds)
 */
public record GameFinishedEvent(
    GameResult result,
    long timestamp
) {
    /**
     * Compact constructor med validering.
     */
    public GameFinishedEvent {
        if (result == null) {
            throw new IllegalArgumentException("Result cannot be null");
        }
        if (timestamp < 0) {
            throw new IllegalArgumentException("Timestamp cannot be negative");
        }
    }

    /**
     * Factory method för att skapa event med current timestamp.
     *
     * @param result spelresultat
     * @return nytt GameFinishedEvent
     */
    public static GameFinishedEvent now(GameResult result) {
        return new GameFinishedEvent(result, System.currentTimeMillis());
    }
}
