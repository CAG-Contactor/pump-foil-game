package se.pumfoilgame.infrastructure.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.websocket.Session;
import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.GameResult;
import se.pumfoilgame.domain.port.NotificationService;
import se.pumfoilgame.dto.GameNotificationDTO;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * WebSocket notification service implementation.
 *
 * <p>Manages WebSocket sessions and broadcasts notifications to all connected clients.</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>@ApplicationScoped - CDI-managed singleton</li>
 *   <li>Thread-safe session management med ConcurrentHashMap</li>
 *   <li>JSON serialization med Jackson ObjectMapper</li>
 *   <li>Used by GameNotificationWebSocket endpoint for session management</li>
 * </ul>
 */
@ApplicationScoped
public class WebSocketNotificationService implements NotificationService {

    private static final Logger LOGGER = Logger.getLogger(WebSocketNotificationService.class.getName());

    private final Set<Session> sessions = ConcurrentHashMap.newKeySet();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Registers a new WebSocket session.
     *
     * @param session the session to register
     */
    public void addSession(Session session) {
        sessions.add(session);
        LOGGER.info("WebSocket client connected. Total clients: " + sessions.size());
    }

    /**
     * Unregisters a WebSocket session.
     *
     * @param session the session to unregister
     */
    public void removeSession(Session session) {
        sessions.remove(session);
        LOGGER.info("WebSocket client disconnected. Total clients: " + sessions.size());
    }

    @Override
    public void notifyGameStarted(Contestant contestant) {
        GameNotificationDTO notification = new GameNotificationDTO(
            "InitGame",
            contestant.getEmail(),
            contestant.getName(),
            null,
            null
        );
        broadcast(notification);
    }

    @Override
    public void notifyGameFinished(GameResult result) {
        GameNotificationDTO notification = new GameNotificationDTO(
            "EndGame",
            null,
            null,
            result.splitTime(),
            result.endTime()
        );
        broadcast(notification);
    }

    @Override
    public void notifyGameAborted() {
        GameNotificationDTO notification = new GameNotificationDTO(
            "AbortGame",
            null,
            null,
            null,
            null
        );
        broadcast(notification);
    }

    @Override
    public int getConnectedClientsCount() {
        return sessions.size();
    }

    /**
     * Broadcasts a notification to all connected clients.
     *
     * @param notification the notification to send
     */
    private void broadcast(GameNotificationDTO notification) {
        String json;
        try {
            json = objectMapper.writeValueAsString(notification);
        } catch (IOException e) {
            LOGGER.severe("Failed to serialize notification: " + e.getMessage());
            return;
        }

        // Send to all connected sessions
        for (Session session : sessions) {
            if (session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(json);
                } catch (IOException e) {
                    LOGGER.warning("Failed to send message to session " + session.getId() + ": " + e.getMessage());
                    // Remove session if send fails
                    sessions.remove(session);
                }
            } else {
                // Clean up closed sessions
                sessions.remove(session);
            }
        }
    }
}
