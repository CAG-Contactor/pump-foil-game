package se.pumfoilgame.domain.service;

import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.GameResult;
import se.pumfoilgame.domain.model.LeaderboardEntry;

import java.util.Optional;

/**
 * Domain Service för ledartavlelogik.
 *
 * <p>Detta är en Domain Service enligt Domain-Driven Design som innehåller
 * business logic för ledartavlan som inte naturligt passar i en Entity.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>Avgöra om ett nytt resultat ska uppdatera ledartavlan</li>
 *   <li>Skapa nya eller uppdaterade leaderboard entries</li>
 *   <li>Validera business rules för leaderboard-uppdateringar</li>
 * </ul>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>BR-LB1: Endast bättre resultat (lägre endTime) uppdaterar ledartavlan</li>
 *   <li>BR-LB2: Varje contestant kan bara ha en post på ledartavlan</li>
 *   <li>BR-LB3: Första resultatet för en contestant läggs alltid till</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Stateless - ingen intern state</li>
 *   <li>Pure functions - alla metoder är side-effect free</li>
 *   <li>Ingen dependency på repositories (coordination sker i application layer)</li>
 * </ul>
 */
public class LeaderboardService {

    /**
     * Skapar en ny LeaderboardService.
     */
    public LeaderboardService() {
        // Stateless service - ingen initialization behövs
    }

    /**
     * Avgör om ett nytt resultat ska uppdatera ledartavlan.
     *
     * <p>Returnerar UpdateDecision med information om vad som ska göras.</p>
     *
     * <p><strong>Business Rules:</strong></p>
     * <ul>
     *   <li>BR-LB3: Om ingen existing entry finns, lägg till nytt resultat</li>
     *   <li>BR-LB1: Om existing entry finns, uppdatera endast om nytt resultat är bättre</li>
     * </ul>
     *
     * @param contestant contestant som har spelat
     * @param newResult nytt spelresultat
     * @param existingEntry optional existing leaderboard entry
     * @return decision om vad som ska göras med resultatet
     * @throws IllegalArgumentException om contestant eller newResult är null
     */
    public UpdateDecision decideUpdate(Contestant contestant, GameResult newResult,
                                       Optional<LeaderboardEntry> existingEntry) {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }
        if (newResult == null) {
            throw new IllegalArgumentException("New result cannot be null");
        }
        if (existingEntry == null) {
            throw new IllegalArgumentException("Existing entry cannot be null (use Optional.empty())");
        }

        if (existingEntry.isEmpty()) {
            // BR-LB3: Första resultatet - lägg alltid till
            LeaderboardEntry newEntry = new LeaderboardEntry(contestant, newResult);
            return new UpdateDecision(UpdateAction.ADD, newEntry, null);
        }

        LeaderboardEntry existing = existingEntry.get();

        // BR-LB1: Uppdatera endast om nytt resultat är bättre
        if (existing.shouldUpdateWith(newResult)) {
            LeaderboardEntry updatedEntry = existing.withResult(newResult);
            return new UpdateDecision(UpdateAction.UPDATE, updatedEntry, existing);
        }

        // Behåll existing - nytt resultat är inte bättre
        return new UpdateDecision(UpdateAction.KEEP, existing, existing);
    }

    /**
     * Skapar en ny leaderboard entry för en contestant.
     *
     * <p>Används när en contestant får sitt första resultat.</p>
     *
     * @param contestant contestant
     * @param result spelresultat
     * @return ny leaderboard entry
     * @throws IllegalArgumentException om någon parameter är null
     */
    public LeaderboardEntry createEntry(Contestant contestant, GameResult result) {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }
        if (result == null) {
            throw new IllegalArgumentException("Result cannot be null");
        }
        return new LeaderboardEntry(contestant, result);
    }

    /**
     * Uppdaterar en existing leaderboard entry med nytt resultat.
     *
     * <p>Skapar en ny immutable entry med uppdaterat resultat.</p>
     *
     * @param existingEntry befintlig entry
     * @param newResult nytt resultat
     * @return uppdaterad entry
     * @throws IllegalArgumentException om någon parameter är null
     */
    public LeaderboardEntry updateEntry(LeaderboardEntry existingEntry, GameResult newResult) {
        if (existingEntry == null) {
            throw new IllegalArgumentException("Existing entry cannot be null");
        }
        if (newResult == null) {
            throw new IllegalArgumentException("New result cannot be null");
        }
        return existingEntry.withResult(newResult);
    }

    /**
     * Update action enum - vad ska göras med resultatet.
     */
    public enum UpdateAction {
        /**
         * Lägg till nytt resultat (första gången för denna contestant).
         */
        ADD,

        /**
         * Uppdatera existing entry (nytt resultat är bättre).
         */
        UPDATE,

        /**
         * Behåll existing entry (nytt resultat är inte bättre).
         */
        KEEP
    }

    /**
     * Update decision record - beslut om vad som ska göras.
     *
     * @param action vilken action som ska tas
     * @param entry den entry som ska användas (ny eller uppdaterad eller existing)
     * @param previousEntry tidigare entry (null vid ADD, existing vid UPDATE/KEEP)
     */
    public record UpdateDecision(UpdateAction action, LeaderboardEntry entry,
                                 LeaderboardEntry previousEntry) {
        public UpdateDecision {
            if (action == null) {
                throw new IllegalArgumentException("Action cannot be null");
            }
            if (entry == null) {
                throw new IllegalArgumentException("Entry cannot be null");
            }
            // previousEntry kan vara null vid ADD-action
            if (action != UpdateAction.ADD && previousEntry == null) {
                throw new IllegalArgumentException(
                    "Previous entry cannot be null for " + action + " action"
                );
            }
        }

        /**
         * Returnerar true om ledartavlan ska uppdateras.
         *
         * @return true om action är ADD eller UPDATE, false om KEEP
         */
        public boolean shouldUpdate() {
            return action == UpdateAction.ADD || action == UpdateAction.UPDATE;
        }

        /**
         * Returnerar true om detta är en förbättring av existing entry.
         *
         * @return true om action är UPDATE
         */
        public boolean isImprovement() {
            return action == UpdateAction.UPDATE;
        }

        /**
         * Returnerar true om detta är ett nytt resultat (första gången).
         *
         * @return true om action är ADD
         */
        public boolean isNewEntry() {
            return action == UpdateAction.ADD;
        }
    }
}
