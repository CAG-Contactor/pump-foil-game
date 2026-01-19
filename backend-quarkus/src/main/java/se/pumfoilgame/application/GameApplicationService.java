package se.pumfoilgame.application;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.model.*;
import se.pumfoilgame.domain.port.LeaderboardRepository;
import se.pumfoilgame.domain.port.QueueRepository;
import se.pumfoilgame.domain.service.GameService;
import se.pumfoilgame.domain.service.LeaderboardService;

import java.util.Optional;

/**
 * Application Service för spelflöde (use cases).
 *
 * <p>Detta är en Application Service enligt Hexagonal Architecture som
 * orchestrerar use cases genom att koordinera domain services och repositories.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>Orchestrera use cases (start game, finish game, abort game)</li>
 *   <li>Koordinera mellan repositories och domain services</li>
 *   <li>Hantera transaktioner</li>
 *   <li>Validera preconditions</li>
 * </ul>
 *
 * <p><strong>Use Cases:</strong></p>
 * <ul>
 *   <li>UC-GS1: Start game (poppa första från kö, starta spel)</li>
 *   <li>UC-GF1: Finish game (avsluta spel, uppdatera ledartavla)</li>
 *   <li>UC-GA1: Abort game (avbryt spel utan resultat)</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>ApplicationScoped för singleton lifecycle</li>
 *   <li>Thin layer - delegerar till domain services</li>
 *   <li>Transaktionell - // @Transactional - Disabled: requires MongoDB replica set per use case</li>
 *   <li>Håller game state i minnet (singleton state)</li>
 * </ul>
 */
@ApplicationScoped
public class GameApplicationService {

    private final QueueRepository queueRepository;
    private final LeaderboardRepository leaderboardRepository;
    private final GameService gameService;
    private final LeaderboardService leaderboardService;

    // Current game state - håller IN_PROGRESS eller IDLE
    private GameState currentGameState = GameState.idle();

    @Inject
    public GameApplicationService(
        QueueRepository queueRepository,
        LeaderboardRepository leaderboardRepository,
        GameService gameService,
        LeaderboardService leaderboardService
    ) {
        this.queueRepository = queueRepository;
        this.leaderboardRepository = leaderboardRepository;
        this.gameService = gameService;
        this.leaderboardService = leaderboardService;
    }

    /**
     * UC-GS1: Start game.
     *
     * <p>Poppar första contestant från kön och startar spel.</p>
     *
     * <p><strong>Preconditions:</strong></p>
     * <ul>
     *   <li>Kön måste inte vara tom</li>
     *   <li>Inget spel får vara aktivt (game state == IDLE)</li>
     * </ul>
     *
     * <p><strong>Postconditions:</strong></p>
     * <ul>
     *   <li>Första contestant poppas från kön</li>
     *   <li>Game state = IN_PROGRESS med contestant</li>
     *   <li>GameStartedEvent emitteras</li>
     *   <li>Notification skickas</li>
     * </ul>
     *
     * @return contestant som börjar spela
     * @throws IllegalStateException om kön är tom eller spel redan är aktivt
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public Contestant startGame() {
        // Precondition 1: Kön får inte vara tom
        Optional<QueueItem> firstItem = queueRepository.findFirst();
        if (firstItem.isEmpty()) {
            throw new IllegalStateException("Cannot start game - queue is empty");
        }

        QueueItem queueItem = firstItem.get();
        Contestant contestant = queueItem.getContestant();

        // Starta spel via domain service (validerar BR-GS2: state måste vara IDLE)
        GameService.GameStartResult result = gameService.startGame(currentGameState, contestant);

        // Uppdatera state
        currentGameState = result.newState();

        // Poppa från kö
        queueRepository.delete(queueItem.getTimestamp());

        return contestant;
    }

    /**
     * UC-GF1: Finish game.
     *
     * <p>Avslutar pågående spel med resultat och uppdaterar ledartavla.</p>
     *
     * <p><strong>Preconditions:</strong></p>
     * <ul>
     *   <li>Spel måste vara aktivt (game state == IN_PROGRESS)</li>
     *   <li>Contestant måste vara den aktiva spelaren</li>
     * </ul>
     *
     * <p><strong>Postconditions:</strong></p>
     * <ul>
     *   <li>Game state = IDLE</li>
     *   <li>GameFinishedEvent emitteras</li>
     *   <li>Ledartavlan uppdateras (om resultatet är bättre eller nytt)</li>
     *   <li>Notification skickas</li>
     * </ul>
     *
     * @param contestant contestant som avslutar
     * @param result spelresultat
     * @throws IllegalArgumentException om parametrar är null
     * @throws IllegalStateException om preconditions inte är uppfyllda
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public void finishGame(Contestant contestant, GameResult result) {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }
        if (result == null) {
            throw new IllegalArgumentException("Result cannot be null");
        }

        // Avsluta spel via domain service (validerar BR-GS3, BR-GS4)
        GameService.GameFinishResult finishResult =
            gameService.finishGame(currentGameState, contestant, result);

        // Uppdatera state
        currentGameState = finishResult.newState();

        // Uppdatera ledartavla via domain service
        Optional<LeaderboardEntry> existingEntry =
            leaderboardRepository.findByEmail(contestant.getEmail());

        LeaderboardService.UpdateDecision decision =
            leaderboardService.decideUpdate(contestant, result, existingEntry);

        // Spara endast om vi ska uppdatera (ADD eller UPDATE)
        if (decision.shouldUpdate()) {
            leaderboardRepository.save(decision.entry());
        }
    }

    /**
     * UC-GA1: Abort game.
     *
     * <p>Avbryter pågående spel utan resultat.</p>
     *
     * <p><strong>Preconditions:</strong></p>
     * <ul>
     *   <li>Spel måste vara aktivt (game state == IN_PROGRESS)</li>
     * </ul>
     *
     * <p><strong>Postconditions:</strong></p>
     * <ul>
     *   <li>Game state = IDLE</li>
     *   <li>GameAbortedEvent emitteras</li>
     *   <li>Notification skickas</li>
     *   <li>Ingen uppdatering av ledartavla</li>
     * </ul>
     *
     * @throws IllegalStateException om inget spel är aktivt
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public void abortGame() {
        // Avbryt spel via domain service (validerar BR-GS3)
        GameService.GameAbortResult result = gameService.abortGame(currentGameState);

        // Uppdatera state
        currentGameState = result.newState();
    }

    /**
     * Returnerar current game state.
     *
     * <p>Används för testing och debugging.</p>
     *
     * @return current game state
     */
    public GameState getCurrentGameState() {
        return currentGameState;
    }

    /**
     * Resettar game state till IDLE.
     *
     * <p>Används endast för testing - tvingar reset av state.</p>
     */
    public void resetGameState() {
        currentGameState = GameState.idle();
    }
}
