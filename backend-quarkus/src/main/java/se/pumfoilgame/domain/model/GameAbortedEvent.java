package se.pumfoilgame.domain.model;

/**
 * Domain Event - Spel avbrutet.
 *
 * <p>Detta event emitteras när ett pågående spel avbryts utan att avslutas med resultat.
 * Namnet är i past tense (händelsen har redan inträffat).</p>
 *
 * <p><strong>Event Properties:</strong></p>
 * <ul>
 *   <li>timestamp - När händelsen inträffade</li>
 * </ul>
 *
 * @param timestamp när händelsen inträffade (Unix milliseconds)
 */
public record GameAbortedEvent(
    long timestamp
) {
    /**
     * Compact constructor med validering.
     */
    public GameAbortedEvent {
        if (timestamp < 0) {
            throw new IllegalArgumentException("Timestamp cannot be negative");
        }
    }

    /**
     * Factory method för att skapa event med current timestamp.
     *
     * @return nytt GameAbortedEvent
     */
    public static GameAbortedEvent now() {
        return new GameAbortedEvent(System.currentTimeMillis());
    }
}
