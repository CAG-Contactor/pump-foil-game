package se.pumfoilgame.domain.model;

/**
 * GameResult value object - representerar resultatet av ett avslutat spel.
 *
 * <p>Detta är en Value Object enligt Domain-Driven Design, vilket innebär att den är:
 * <ul>
 *   <li><strong>Immutable</strong> - Alla fields är final, inga setters</li>
 *   <li><strong>Defined by attributes</strong> - Två GameResult med samma värden är samma</li>
 *   <li><strong>Self-validating</strong> - Validering i konstruktor</li>
 * </ul>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>endTime måste vara >= splitTime (BR6)</li>
 *   <li>splitTime och endTime måste vara >= 0</li>
 * </ul>
 *
 * <p>Implementerad som Java Record för maximal immutability och minimal boilerplate.</p>
 *
 * @param splitTime tid vid mellantiden (sekunder)
 * @param endTime total tid vid målgång (sekunder)
 */
public record GameResult(double splitTime, double endTime) {

    /**
     * Compact constructor som validerar business rules.
     *
     * @throws IllegalArgumentException om endTime < splitTime eller om någon tid är negativ
     */
    public GameResult {
        if (splitTime < 0) {
            throw new IllegalArgumentException("Split time cannot be negative");
        }
        if (endTime < 0) {
            throw new IllegalArgumentException("End time cannot be negative");
        }
        if (endTime < splitTime) {
            throw new IllegalArgumentException(
                "End time (" + endTime + ") cannot be less than split time (" + splitTime + ")"
            );
        }
    }

    /**
     * Jämför detta resultat med ett annat för att avgöra vilket som är snabbare.
     *
     * <p>Ett resultat är "snabbare" om det har lägre endTime.</p>
     *
     * @param other det andra resultatet att jämföra med
     * @return true om detta resultat är snabbare (lägre endTime), annars false
     * @throws NullPointerException om other är null
     */
    public boolean isFasterThan(GameResult other) {
        if (other == null) {
            throw new NullPointerException("Cannot compare with null result");
        }
        return this.endTime < other.endTime;
    }

    /**
     * Returnerar skillnaden mellan målgång och mellantid.
     *
     * @return tiden från split till mål (sekunder)
     */
    public double getSecondHalfTime() {
        return endTime - splitTime;
    }

    /**
     * Kontrollerar om detta är ett giltigt resultat (alla tider är positiva).
     *
     * @return true om giltigt resultat
     */
    public boolean isValid() {
        return splitTime >= 0 && endTime >= 0 && endTime >= splitTime;
    }
}
