package se.pumfoilgame.infrastructure.notification;

import jakarta.enterprise.context.ApplicationScoped;
import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.GameResult;
import se.pumfoilgame.domain.port.NotificationService;

import java.util.logging.Logger;

/**
 * In-memory implementation av NotificationService.
 *
 * <p>Detta är en temporary stub implementation som loggar notifieringar
 * istället för att skicka dem via WebSocket. Kommer att ersättas med
 * WebSocket implementation i Fas 8.</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>ApplicationScoped för singleton lifecycle</li>
 *   <li>Loggar alla notifieringar till console</li>
 *   <li>Returnerar 0 för connected clients (ingen WebSocket än)</li>
 * </ul>
 */
@ApplicationScoped
public class InMemoryNotificationService implements NotificationService {

    private static final Logger LOGGER = Logger.getLogger(InMemoryNotificationService.class.getName());

    @Override
    public void notifyGameStarted(Contestant contestant) {
        LOGGER.info("NOTIFICATION: Game started - contestant: " + contestant.getEmail());
    }

    @Override
    public void notifyGameFinished(GameResult result) {
        LOGGER.info("NOTIFICATION: Game finished - endTime: " + result.endTime());
    }

    @Override
    public void notifyGameAborted() {
        LOGGER.info("NOTIFICATION: Game aborted");
    }

    @Override
    public int getConnectedClientsCount() {
        // No WebSocket clients yet - will be implemented in Fas 8
        return 0;
    }
}
