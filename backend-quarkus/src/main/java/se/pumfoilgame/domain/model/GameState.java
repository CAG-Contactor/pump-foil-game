package se.pumfoilgame.domain.model;

import java.util.Optional;

/**
 * GameState value object - representerar det aktuella speltillståndet.
 *
 * <p>Detta är en Value Object enligt Domain-Driven Design som kapslar in spelstatus.
 * GameState är immutable och innehåller information om spelet är aktivt och vilken
 * contestant som spelar.</p>
 *
 * <p><strong>States:</strong></p>
 * <ul>
 *   <li><strong>IDLE</strong> - Inget spel pågår, redo för nytt spel</li>
 *   <li><strong>IN_PROGRESS</strong> - Ett spel pågår med en specifik contestant</li>
 * </ul>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>Endast ett spel kan vara aktivt åt gången (BR - GameState Invariant)</li>
 *   <li>IN_PROGRESS state måste ha en contestant</li>
 *   <li>IDLE state får inte ha en contestant</li>
 * </ul>
 *
 * <p>Använd factory methods {@link #idle()} och {@link #inProgress(Contestant)} för att
 * skapa instanser.</p>
 *
 * @param type state-typ (IDLE eller IN_PROGRESS)
 * @param currentContestant contestant som spelar (endast för IN_PROGRESS)
 */
public record GameState(GameStateType type, Optional<Contestant> currentContestant) {

    /**
     * GameState types.
     */
    public enum GameStateType {
        /** Inget spel pågår */
        IDLE,
        /** Ett spel pågår */
        IN_PROGRESS
    }

    /**
     * Compact constructor som validerar business rules.
     *
     * @throws IllegalArgumentException om state är inkonsistent
     */
    public GameState {
        if (type == null) {
            throw new IllegalArgumentException("GameStateType cannot be null");
        }
        if (currentContestant == null) {
            throw new IllegalArgumentException("CurrentContestant cannot be null (use Optional.empty())");
        }

        // Business rule: IN_PROGRESS måste ha contestant
        if (type == GameStateType.IN_PROGRESS && currentContestant.isEmpty()) {
            throw new IllegalArgumentException("IN_PROGRESS state must have a contestant");
        }

        // Business rule: IDLE får inte ha contestant
        if (type == GameStateType.IDLE && currentContestant.isPresent()) {
            throw new IllegalArgumentException("IDLE state cannot have a contestant");
        }
    }

    /**
     * Factory method för IDLE state.
     *
     * @return ny GameState i IDLE state
     */
    public static GameState idle() {
        return new GameState(GameStateType.IDLE, Optional.empty());
    }

    /**
     * Factory method för IN_PROGRESS state.
     *
     * @param contestant contestant som spelar
     * @return ny GameState i IN_PROGRESS state
     * @throws IllegalArgumentException om contestant är null
     */
    public static GameState inProgress(Contestant contestant) {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null for IN_PROGRESS state");
        }
        return new GameState(GameStateType.IN_PROGRESS, Optional.of(contestant));
    }

    /**
     * Kontrollerar om spelet är i IDLE state.
     *
     * @return true om IDLE, annars false
     */
    public boolean isIdle() {
        return type == GameStateType.IDLE;
    }

    /**
     * Kontrollerar om ett spel pågår (IN_PROGRESS).
     *
     * @return true om IN_PROGRESS, annars false
     */
    public boolean isInProgress() {
        return type == GameStateType.IN_PROGRESS;
    }

    /**
     * Returnerar contestant som spelar just nu (endast för IN_PROGRESS).
     *
     * @return Optional med contestant om IN_PROGRESS, annars Optional.empty()
     */
    public Optional<Contestant> getCurrentContestant() {
        return currentContestant;
    }

    /**
     * Kontrollerar om denna state representerar samma contestant som spelar.
     *
     * @param contestant contestant att jämföra med
     * @return true om IN_PROGRESS och samma contestant
     */
    public boolean isPlayingContestant(Contestant contestant) {
        if (contestant == null) {
            return false;
        }
        return isInProgress() && currentContestant.map(c -> c.equals(contestant)).orElse(false);
    }
}
