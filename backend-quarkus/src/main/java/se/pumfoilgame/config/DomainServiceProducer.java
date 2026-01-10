package se.pumfoilgame.config;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.port.NotificationService;
import se.pumfoilgame.domain.service.GameService;
import se.pumfoilgame.domain.service.LeaderboardService;

/**
 * CDI Producer för Domain Services.
 *
 * <p>Skapar och konfigurerar domain services för dependency injection.</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>ApplicationScoped producer class</li>
 *   <li>@Produces methods för domain services</li>
 *   <li>Domain services är stateless - kan vara ApplicationScoped</li>
 * </ul>
 */
@ApplicationScoped
public class DomainServiceProducer {

    @Inject
    NotificationService notificationService;

    /**
     * Producerar GameService med injicerad NotificationService.
     *
     * @return GameService instance
     */
    @Produces
    @ApplicationScoped
    public GameService gameService() {
        return new GameService(notificationService);
    }

    /**
     * Producerar LeaderboardService.
     *
     * @return LeaderboardService instance
     */
    @Produces
    @ApplicationScoped
    public LeaderboardService leaderboardService() {
        return new LeaderboardService();
    }
}
