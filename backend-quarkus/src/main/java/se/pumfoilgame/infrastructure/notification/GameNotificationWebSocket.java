package se.pumfoilgame.infrastructure.notification;

import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;

import java.util.logging.Logger;

/**
 * WebSocket endpoint för game notifications.
 *
 * <p>Delegerar session management till WebSocketNotificationService.</p>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>@ServerEndpoint("/api/v1/ws") - WebSocket endpoint path</li>
 *   <li>Managed by WebSocket container, not CDI</li>
 *   <li>Uses CDI.current() to access WebSocketNotificationService</li>
 *   <li>Delegates all session management to service</li>
 * </ul>
 */
@ServerEndpoint("/api/v1/ws")
public class GameNotificationWebSocket {

    private static final Logger LOGGER = Logger.getLogger(GameNotificationWebSocket.class.getName());

    @OnOpen
    public void onOpen(Session session) {
        // Get service from CDI container
        WebSocketNotificationService service = jakarta.enterprise.inject.spi.CDI.current()
            .select(WebSocketNotificationService.class).get();
        service.addSession(session);
    }

    @OnClose
    public void onClose(Session session) {
        // Get service from CDI container
        WebSocketNotificationService service = jakarta.enterprise.inject.spi.CDI.current()
            .select(WebSocketNotificationService.class).get();
        service.removeSession(session);
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        LOGGER.warning("WebSocket error for session " + session.getId() + ": " + throwable.getMessage());
        // Get service from CDI container
        WebSocketNotificationService service = jakarta.enterprise.inject.spi.CDI.current()
            .select(WebSocketNotificationService.class).get();
        service.removeSession(session);
    }
}
