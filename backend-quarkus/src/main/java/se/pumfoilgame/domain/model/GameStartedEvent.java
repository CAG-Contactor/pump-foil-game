package se.pumfoilgame.domain.model;

/**
 * Domain Event - Spel startat.
 *
 * <p>Detta event emitteras när ett nytt spel startas med en contestant.
 * Namnet är i past tense (händelsen har redan inträffat).</p>
 *
 * <p><strong>Event Properties:</strong></p>
 * <ul>
 *   <li>contestant - Vilken contestant som börjar spela</li>
 *   <li>timestamp - När händelsen inträffade</li>
 * </ul>
 *
 * <p><strong>Usage:</strong></p>
 * <pre>
 * GameStartedEvent event = new GameStartedEvent(contestant, System.currentTimeMillis());
 * // Event kan användas för logging, notifications, event sourcing, etc.
 * </pre>
 *
 * @param contestant contestant som börjar spela
 * @param timestamp när händelsen inträffade (Unix milliseconds)
 */
public record GameStartedEvent(
    Contestant contestant,
    long timestamp
) {
    /**
     * Compact constructor med validering.
     */
    public GameStartedEvent {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }
        if (timestamp < 0) {
            throw new IllegalArgumentException("Timestamp cannot be negative");
        }
    }

    /**
     * Factory method för att skapa event med current timestamp.
     *
     * @param contestant contestant som börjar spela
     * @return nytt GameStartedEvent
     */
    public static GameStartedEvent now(Contestant contestant) {
        return new GameStartedEvent(contestant, System.currentTimeMillis());
    }
}
