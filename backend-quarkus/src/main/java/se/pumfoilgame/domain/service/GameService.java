package se.pumfoilgame.domain.service;

import se.pumfoilgame.domain.model.*;
import se.pumfoilgame.domain.port.NotificationService;

import java.util.Optional;

/**
 * Domain Service för spellogik.
 *
 * <p>Detta är en Domain Service enligt Domain-Driven Design som innehåller
 * business logic som inte naturligt passar i en Entity eller Value Object.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>Validera och starta spel</li>
 *   <li>Avsluta spel med resultat</li>
 *   <li>Avbryta pågående spel</li>
 *   <li>Emittera domain events</li>
 *   <li>Skicka notifieringar via NotificationService</li>
 * </ul>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>BR-GS1: Endast ett spel kan vara aktivt åt gången</li>
 *   <li>BR-GS2: Game state måste vara IDLE för att starta nytt spel</li>
 *   <li>BR-GS3: Game state måste vara IN_PROGRESS för att avsluta/avbryta</li>
 *   <li>BR-GS4: Endast den aktiva contestant kan avsluta sitt spel</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Stateless - ingen intern state</li>
 *   <li>Pure functions - alla metoder är side-effect free förutom notifications</li>
 *   <li>Dependency på NotificationService (port)</li>
 *   <li>Emitterar domain events som return values</li>
 * </ul>
 */
public class GameService {

    private final NotificationService notificationService;

    /**
     * Skapar en ny GameService.
     *
     * @param notificationService service för att skicka notifieringar
     * @throws IllegalArgumentException om notificationService är null
     */
    public GameService(NotificationService notificationService) {
        if (notificationService == null) {
            throw new IllegalArgumentException("NotificationService cannot be null");
        }
        this.notificationService = notificationService;
    }

    /**
     * Startar ett nytt spel.
     *
     * <p>Validerar business rules och returnerar nytt game state samt event.</p>
     *
     * <p><strong>Business Rules:</strong></p>
     * <ul>
     *   <li>BR-GS2: Game state måste vara IDLE</li>
     *   <li>BR-GS1: Skapar IN_PROGRESS state (endast ett aktivt spel)</li>
     * </ul>
     *
     * @param currentState nuvarande game state
     * @param contestant contestant som ska spela
     * @return result med nytt state och event
     * @throws IllegalArgumentException om contestant är null
     * @throws IllegalStateException om game state inte är IDLE
     */
    public GameStartResult startGame(GameState currentState, Contestant contestant) {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }
        if (currentState == null) {
            throw new IllegalArgumentException("Current state cannot be null");
        }

        // BR-GS2: Måste vara IDLE för att starta
        if (!currentState.isIdle()) {
            throw new IllegalStateException(
                "Cannot start game - game is already in progress with contestant: " +
                currentState.currentContestant().map(Contestant::getEmail).orElse("unknown")
            );
        }

        // Skapa nytt state och event
        GameState newState = GameState.inProgress(contestant);
        GameStartedEvent event = GameStartedEvent.now(contestant);

        // Skicka notification
        notificationService.notifyGameStarted(contestant);

        return new GameStartResult(newState, event);
    }

    /**
     * Avslutar ett pågående spel med resultat.
     *
     * <p>Validerar business rules och returnerar nytt state samt event.</p>
     *
     * <p><strong>Business Rules:</strong></p>
     * <ul>
     *   <li>BR-GS3: Game state måste vara IN_PROGRESS</li>
     *   <li>BR-GS4: Endast den aktiva contestant kan avsluta sitt spel</li>
     * </ul>
     *
     * @param currentState nuvarande game state
     * @param contestant contestant som avslutar spelet
     * @param result spelresultatet
     * @return result med nytt state och event
     * @throws IllegalArgumentException om någon parameter är null
     * @throws IllegalStateException om game state inte är IN_PROGRESS
     * @throws IllegalStateException om contestant inte är den aktiva spelaren
     */
    public GameFinishResult finishGame(GameState currentState, Contestant contestant, GameResult result) {
        if (currentState == null) {
            throw new IllegalArgumentException("Current state cannot be null");
        }
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }
        if (result == null) {
            throw new IllegalArgumentException("Result cannot be null");
        }

        // BR-GS3: Måste vara IN_PROGRESS
        if (!currentState.isInProgress()) {
            throw new IllegalStateException("Cannot finish game - no game is in progress");
        }

        // BR-GS4: Endast aktiv contestant kan avsluta
        if (!currentState.isPlayingContestant(contestant)) {
            throw new IllegalStateException(
                "Cannot finish game - contestant " + contestant.getEmail() +
                " is not the active player. Active player: " +
                currentState.currentContestant().map(Contestant::getEmail).orElse("none")
            );
        }

        // Skapa nytt state och event
        GameState newState = GameState.idle();
        GameFinishedEvent event = GameFinishedEvent.now(result);

        // Skicka notification
        notificationService.notifyGameFinished(result);

        return new GameFinishResult(newState, event);
    }

    /**
     * Avbryter ett pågående spel utan resultat.
     *
     * <p>Används när ett spel måste avbrytas (timeout, fel, användaravbrott).</p>
     *
     * <p><strong>Business Rules:</strong></p>
     * <ul>
     *   <li>BR-GS3: Game state måste vara IN_PROGRESS</li>
     * </ul>
     *
     * @param currentState nuvarande game state
     * @return result med nytt state och event
     * @throws IllegalArgumentException om currentState är null
     * @throws IllegalStateException om game state inte är IN_PROGRESS
     */
    public GameAbortResult abortGame(GameState currentState) {
        if (currentState == null) {
            throw new IllegalArgumentException("Current state cannot be null");
        }

        // BR-GS3: Måste vara IN_PROGRESS
        if (!currentState.isInProgress()) {
            throw new IllegalStateException("Cannot abort game - no game is in progress");
        }

        // Skapa nytt state och event
        GameState newState = GameState.idle();
        GameAbortedEvent event = GameAbortedEvent.now();

        // Skicka notification
        notificationService.notifyGameAborted();

        return new GameAbortResult(newState, event);
    }

    /**
     * Result record för startGame operation.
     *
     * @param newState nytt game state efter start
     * @param event domain event som emitterades
     */
    public record GameStartResult(GameState newState, GameStartedEvent event) {
        public GameStartResult {
            if (newState == null) {
                throw new IllegalArgumentException("New state cannot be null");
            }
            if (event == null) {
                throw new IllegalArgumentException("Event cannot be null");
            }
        }
    }

    /**
     * Result record för finishGame operation.
     *
     * @param newState nytt game state efter finish
     * @param event domain event som emitterades
     */
    public record GameFinishResult(GameState newState, GameFinishedEvent event) {
        public GameFinishResult {
            if (newState == null) {
                throw new IllegalArgumentException("New state cannot be null");
            }
            if (event == null) {
                throw new IllegalArgumentException("Event cannot be null");
            }
        }
    }

    /**
     * Result record för abortGame operation.
     *
     * @param newState nytt game state efter abort
     * @param event domain event som emitterades
     */
    public record GameAbortResult(GameState newState, GameAbortedEvent event) {
        public GameAbortResult {
            if (newState == null) {
                throw new IllegalArgumentException("New state cannot be null");
            }
            if (event == null) {
                throw new IllegalArgumentException("Event cannot be null");
            }
        }
    }
}
