package se.pumfoilgame.domain.model;

import java.util.Objects;

/**
 * LeaderboardEntry entity - representerar en post på ledartavlan.
 *
 * <p>Detta är en Entity enligt Domain-Driven Design, med contestant email som unik identitet.
 * Två LeaderboardEntries är samma om de har samma contestant (email), oavsett result.</p>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>Contestant får inte vara null</li>
 *   <li>Result får inte vara null</li>
 *   <li>Varje contestant kan bara ha en post på ledartavlan (BR - Leaderboard Uniqueness)</li>
 *   <li>Ledartavlan innehåller alltid bästa resultatet för varje contestant</li>
 * </ul>
 *
 * <p><strong>Immutability:</strong> Denna klass är immutable. Alla fields är final.
 * För att uppdatera result, använd {@link #withResult(GameResult)} som returnerar en ny instans.</p>
 */
public final class LeaderboardEntry {

    private final Contestant contestant;
    private final GameResult result;

    /**
     * Skapar en ny LeaderboardEntry.
     *
     * @param contestant contestant som äger denna post
     * @param result spelresultat för denna post
     * @throws IllegalArgumentException om contestant eller result är null
     */
    public LeaderboardEntry(Contestant contestant, GameResult result) {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }
        if (result == null) {
            throw new IllegalArgumentException("Result cannot be null");
        }

        this.contestant = contestant;
        this.result = result;
    }

    /**
     * Returnerar contestant som äger denna post.
     *
     * @return contestant
     */
    public Contestant getContestant() {
        return contestant;
    }

    /**
     * Returnerar spelresultatet för denna post.
     *
     * @return result
     */
    public GameResult getResult() {
        return result;
    }

    /**
     * Skapar en ny LeaderboardEntry med uppdaterat resultat.
     * Eftersom LeaderboardEntry är immutable, returneras en ny instans.
     *
     * @param newResult det nya resultatet
     * @return ny LeaderboardEntry-instans med samma contestant men nytt result
     * @throws IllegalArgumentException om newResult är null
     */
    public LeaderboardEntry withResult(GameResult newResult) {
        return new LeaderboardEntry(this.contestant, newResult);
    }

    /**
     * Kontrollerar om ett nytt resultat är bättre än nuvarande.
     * Ett resultat är "bättre" om det har lägre endTime.
     *
     * @param newResult det nya resultatet att jämföra med
     * @return true om newResult är bättre (snabbare) än nuvarande result
     * @throws NullPointerException om newResult är null
     */
    public boolean shouldUpdateWith(GameResult newResult) {
        if (newResult == null) {
            throw new NullPointerException("Cannot compare with null result");
        }
        return newResult.isFasterThan(this.result);
    }

    /**
     * Returnerar email för contestant (för sortering och lookups).
     *
     * @return contestant email
     */
    public String getContestantEmail() {
        return contestant.getEmail();
    }

    /**
     * Returnerar endTime för resultat (för sortering av ledartavlan).
     *
     * @return result endTime
     */
    public double getEndTime() {
        return result.endTime();
    }

    /**
     * Två LeaderboardEntries är samma om de har samma contestant email (identity equality).
     *
     * @param obj objektet att jämföra med
     * @return true om samma contestant email, annars false
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        LeaderboardEntry other = (LeaderboardEntry) obj;
        return Objects.equals(contestant.getEmail(), other.contestant.getEmail());
    }

    /**
     * Hash code baserad på contestant email (identity).
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(contestant.getEmail());
    }

    /**
     * String representation för debugging.
     *
     * @return string representation
     */
    @Override
    public String toString() {
        return "LeaderboardEntry{contestant=" + contestant + ", result=" + result + "}";
    }
}
