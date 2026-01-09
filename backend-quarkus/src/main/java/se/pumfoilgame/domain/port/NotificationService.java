package se.pumfoilgame.domain.port;

import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.GameResult;

/**
 * Notification service port för att skicka real-time notifieringar.
 *
 * <p>Detta är en port (interface) enligt Hexagonal Architecture som definierar
 * operationer för att notifiera externa system (WebSocket-klienter) om spelhändelser.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>Broadcast av game events till alla anslutna klienter</li>
 *   <li>Abstraherar bort implementationsdetaljer (WebSocket, etc.)</li>
 *   <li>Definierar vilka events som kan skickas</li>
 * </ul>
 *
 * <p><strong>Notification Types:</strong></p>
 * <ul>
 *   <li><strong>InitGame</strong> - Spel startat med contestant info</li>
 *   <li><strong>EndGame</strong> - Spel avslutat med resultat</li>
 *   <li><strong>AbortGame</strong> - Spel avbrutet</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Fire-and-forget semantics (ingen retry-logik)</li>
 *   <li>Asynkron broadcast till alla anslutna klienter</li>
 *   <li>Implementationen finns i infrastructure-lagret</li>
 * </ul>
 */
public interface NotificationService {

    /**
     * Notifierar att ett spel har startat.
     *
     * <p>Skickar InitGame-notification till alla anslutna WebSocket-klienter
     * med information om vilken contestant som börjar spela.</p>
     *
     * <p><strong>Notification format:</strong></p>
     * <pre>
     * {
     *   "type": "InitGame",
     *   "userid": "contestant@example.com",
     *   "name": "Contestant Name",
     *   "splitTime": null,
     *   "finishTime": null
     * }
     * </pre>
     *
     * @param contestant contestant som börjar spela
     * @throws IllegalArgumentException om contestant är null
     */
    void notifyGameStarted(Contestant contestant);

    /**
     * Notifierar att ett spel har avslutats.
     *
     * <p>Skickar EndGame-notification till alla anslutna WebSocket-klienter
     * med spelresultatet.</p>
     *
     * <p><strong>Notification format:</strong></p>
     * <pre>
     * {
     *   "type": "EndGame",
     *   "userid": null,
     *   "name": null,
     *   "splitTime": 15.5,
     *   "finishTime": 32.8
     * }
     * </pre>
     *
     * @param result spelresultat
     * @throws IllegalArgumentException om result är null
     */
    void notifyGameFinished(GameResult result);

    /**
     * Notifierar att ett spel har avbrutits.
     *
     * <p>Skickar AbortGame-notification till alla anslutna WebSocket-klienter.</p>
     *
     * <p><strong>Notification format:</strong></p>
     * <pre>
     * {
     *   "type": "AbortGame",
     *   "userid": null,
     *   "name": null,
     *   "splitTime": null,
     *   "finishTime": null
     * }
     * </pre>
     */
    void notifyGameAborted();

    /**
     * Returnerar antal anslutna klienter.
     *
     * <p>Används för monitoring och logging.</p>
     *
     * @return antal aktiva WebSocket-sessioner
     */
    int getConnectedClientsCount();
}
