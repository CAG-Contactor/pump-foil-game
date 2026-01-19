package se.pumfoilgame.domain.model;

import java.util.Objects;

/**
 * Contestant entity - representerar en tävlande i spelet.
 *
 * <p>Detta är en Entity enligt Domain-Driven Design, med email som unik identitet.
 * Två Contestants är samma om de har samma email, oavsett name.</p>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>Email får inte vara null eller blank (BR1)</li>
 *   <li>Name får inte vara null eller blank (BR2)</li>
 *   <li>Email måste vara unik i systemet (BR3)</li>
 * </ul>
 *
 * <p><strong>Immutability:</strong> Denna klass är immutable. Alla fields är final.</p>
 */
public final class Contestant {

    private final String email;
    private final String name;

    /**
     * Skapar en ny Contestant.
     *
     * @param email contestant's email (unik identitet)
     * @param name contestant's namn
     * @throws IllegalArgumentException om email eller name är null eller blank
     */
    public Contestant(String email, String name) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be null or blank");
        }

        this.email = email.trim();
        this.name = name.trim();
    }

    /**
     * Returnerar contestant's email (unik identitet).
     *
     * @return email
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returnerar contestant's namn.
     *
     * @return name
     */
    public String getName() {
        return name;
    }

    /**
     * Skapar en ny Contestant med uppdaterat namn.
     * Eftersom Contestant är immutable, returneras en ny instans.
     *
     * @param newName det nya namnet
     * @return ny Contestant-instans med samma email men nytt namn
     * @throws IllegalArgumentException om newName är null eller blank
     */
    public Contestant withName(String newName) {
        return new Contestant(this.email, newName);
    }

    /**
     * Två Contestants är samma om de har samma email (identity equality).
     *
     * @param obj objektet att jämföra med
     * @return true om samma email, annars false
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Contestant other = (Contestant) obj;
        return Objects.equals(email, other.email);
    }

    /**
     * Hash code baserad på email (identity).
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(email);
    }

    /**
     * String representation för debugging.
     *
     * @return string representation
     */
    @Override
    public String toString() {
        return "Contestant{email='" + email + "', name='" + name + "'}";
    }
}
