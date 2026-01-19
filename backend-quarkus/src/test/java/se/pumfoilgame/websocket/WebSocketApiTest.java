package se.pumfoilgame.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.websocket.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import se.pumfoilgame.dto.ContestantDTO;
import se.pumfoilgame.dto.GameNotificationDTO;
import se.pumfoilgame.dto.GameResultDTO;
import se.pumfoilgame.test.GoBackendTestBase;
import se.pumfoilgame.test.MongoDBResource;

import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tester för WebSocket notifications.
 * Dessa tester körs mot Quarkus-backenden för att verifiera WebSocket-beteende.
 */
@QuarkusTest
@DisplayName("WebSocket API Tests (mot Quarkus-backend)")
class WebSocketApiTest {

    private static final String QUARKUS_BASE_URL = "http://localhost:8081";
    private static final String WS_URL = "ws://localhost:8081/api/v1/ws";

    private WebSocketContainer container;
    private Session session;
    private BlockingQueue<String> messageQueue;
    private ObjectMapper objectMapper;
    private io.restassured.specification.RequestSpecification requestSpec;

    @jakarta.inject.Inject
    se.pumfoilgame.application.GameApplicationService gameApplicationService;

    @BeforeEach
    public void setUpWebSocket() throws Exception {
        // Clean database directly (not via Go backend)
        cleanDatabase();

        // Configure requestSpec to point to Quarkus
        requestSpec = new io.restassured.builder.RequestSpecBuilder()
            .setBaseUri(QUARKUS_BASE_URL)
            .setBasePath("/api/v1")
            .setContentType(io.restassured.http.ContentType.JSON)
            .setAccept(io.restassured.http.ContentType.JSON)
            .build();

        objectMapper = new ObjectMapper();
        messageQueue = new LinkedBlockingQueue<>();
        container = ContainerProvider.getWebSocketContainer();

        // Skapa WebSocket-klient programmatiskt
        ClientEndpointConfig config = ClientEndpointConfig.Builder.create().build();
        session = container.connectToServer(new Endpoint() {
            @Override
            public void onOpen(Session session, EndpointConfig config) {
                session.addMessageHandler(String.class, message -> messageQueue.offer(message));
            }

            @Override
            public void onError(Session session, Throwable throwable) {
                System.err.println("WebSocket error: " + throwable.getMessage());
            }
        }, config, URI.create(WS_URL));
    }

    private void cleanDatabase() {
        // Reset game state in GameApplicationService
        gameApplicationService.resetGameState();

        // Abort any ongoing game via Quarkus backend
        try {
            given()
                .baseUri(QUARKUS_BASE_URL)
                .basePath("/api/v1")
                .post("/game-abort");
        } catch (Exception e) {
            // Ignore if abort fails
        }

        // Clean database collections directly (use test database name)
        try (com.mongodb.client.MongoClient client = com.mongodb.client.MongoClients.create("mongodb://localhost:27017")) {
            var database = client.getDatabase("foildb-test");
            database.getCollection("contestants").drop();
            database.getCollection("queue").drop();
            database.getCollection("leaderboard").drop();
        } catch (Exception e) {
            System.err.println("Warning: Could not clean database: " + e.getMessage());
        }
    }

    @AfterEach
    public void tearDownWebSocket() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    @DisplayName("WebSocket - ska skicka InitGame notification när spel startas")
    void should_sendInitGameNotification_when_gameStarts() throws Exception {
        System.out.println("TEST: About to create contestant");
        // Lägg till contestant
        var response1 = given().spec(requestSpec)
            .body(new ContestantDTO("player@example.com", "Test Player"))
            .post("/contestants");
        System.out.println("TEST: Contestant created, status: " + response1.statusCode());

        // Starta spel
        System.out.println("TEST: About to start game");
        var response2 = given().spec(requestSpec).post("/game-start");
        System.out.println("TEST: Game start called, status: " + response2.statusCode());

        // Vänta på notification
        String message = messageQueue.poll(5, TimeUnit.SECONDS);
        assertThat(message).isNotNull();

        GameNotificationDTO notification = objectMapper.readValue(message, GameNotificationDTO.class);
        assertThat(notification.type()).isEqualTo("InitGame");
        assertThat(notification.userid()).isEqualTo("player@example.com");
        assertThat(notification.name()).isEqualTo("Test Player");
        assertThat(notification.splitTime()).isNull();
        assertThat(notification.finishTime()).isNull();
    }

    @Test
    @DisplayName("WebSocket - ska skicka EndGame notification när spel avslutas")
    void should_sendEndGameNotification_when_gameFinishes() throws Exception {
        // Lägg till contestant och starta spel
        given().spec(requestSpec)
            .body(new ContestantDTO("player@example.com", "Test Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");

        // Rensa InitGame notification
        messageQueue.poll(5, TimeUnit.SECONDS);

        // Avsluta spel
        given().spec(requestSpec)
            .body(new GameResultDTO(15.5, 32.8))
            .post("/game-finish");

        // Vänta på EndGame notification
        String message = messageQueue.poll(5, TimeUnit.SECONDS);
        assertThat(message).isNotNull();

        GameNotificationDTO notification = objectMapper.readValue(message, GameNotificationDTO.class);
        assertThat(notification.type()).isEqualTo("EndGame");
        assertThat(notification.splitTime()).isEqualTo(15.5);
        assertThat(notification.finishTime()).isEqualTo(32.8);
        assertThat(notification.userid()).isNull();
        assertThat(notification.name()).isNull();
    }

    @Test
    @DisplayName("WebSocket - ska skicka AbortGame notification när spel avbryts")
    void should_sendAbortGameNotification_when_gameAborts() throws Exception {
        // Lägg till contestant och starta spel
        given().spec(requestSpec)
            .body(new ContestantDTO("player@example.com", "Test Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");

        // Rensa InitGame notification
        messageQueue.poll(5, TimeUnit.SECONDS);

        // Avbryt spel
        given().spec(requestSpec).post("/game-abort");

        // Vänta på AbortGame notification
        String message = messageQueue.poll(5, TimeUnit.SECONDS);
        assertThat(message).isNotNull();

        GameNotificationDTO notification = objectMapper.readValue(message, GameNotificationDTO.class);
        assertThat(notification.type()).isEqualTo("AbortGame");
        assertThat(notification.userid()).isNull();
        assertThat(notification.name()).isNull();
        assertThat(notification.splitTime()).isNull();
        assertThat(notification.finishTime()).isNull();
    }

    @Test
    @DisplayName("WebSocket - ska skicka notifications till flera anslutna klienter")
    void should_sendNotificationsToMultipleClients_when_multipleConnected() throws Exception {
        // Anslut ytterligare en klient
        BlockingQueue<String> secondClientQueue = new LinkedBlockingQueue<>();
        ClientEndpointConfig secondConfig = ClientEndpointConfig.Builder.create().build();
        Session secondSession = container.connectToServer(new Endpoint() {
            @Override
            public void onOpen(Session session, EndpointConfig config) {
                session.addMessageHandler(String.class, message -> secondClientQueue.offer(message));
            }
        }, secondConfig, URI.create(WS_URL));

        try {
            // Lägg till contestant och starta spel
            given().spec(requestSpec)
                .body(new ContestantDTO("player@example.com", "Test Player"))
                .post("/contestants");
            given().spec(requestSpec).post("/game-start");

            // Båda klienterna ska få meddelandet
            String message1 = messageQueue.poll(5, TimeUnit.SECONDS);
            String message2 = secondClientQueue.poll(5, TimeUnit.SECONDS);

            assertThat(message1).isNotNull();
            assertThat(message2).isNotNull();

            GameNotificationDTO notification1 = objectMapper.readValue(message1, GameNotificationDTO.class);
            GameNotificationDTO notification2 = objectMapper.readValue(message2, GameNotificationDTO.class);

            assertThat(notification1.type()).isEqualTo("InitGame");
            assertThat(notification2.type()).isEqualTo("InitGame");
            assertThat(notification1.userid()).isEqualTo(notification2.userid());

        } finally {
            if (secondSession.isOpen()) {
                secondSession.close();
            }
        }
    }

    @Test
    @DisplayName("WebSocket - ska skicka sekvens av notifications för komplett spelflöde")
    void should_sendSequenceOfNotifications_when_completeGameFlow() throws Exception {
        // Lägg till contestant
        given().spec(requestSpec)
            .body(new ContestantDTO("player@example.com", "Test Player"))
            .post("/contestants");

        // Starta spel
        given().spec(requestSpec).post("/game-start");
        String initMessage = messageQueue.poll(5, TimeUnit.SECONDS);
        assertThat(initMessage).isNotNull();
        GameNotificationDTO initNotification = objectMapper.readValue(initMessage, GameNotificationDTO.class);
        assertThat(initNotification.type().equals("InitGame")).isTrue();

        // Avsluta spel
        given().spec(requestSpec)
            .body(new GameResultDTO(15.5, 32.8))
            .post("/game-finish");
        String endMessage = messageQueue.poll(5, TimeUnit.SECONDS);
        assertThat(endMessage).isNotNull();
        GameNotificationDTO endNotification = objectMapper.readValue(endMessage, GameNotificationDTO.class);
        assertThat(endNotification.type().equals("EndGame")).isTrue();

        // Starta nytt spel med ny spelare
        given().spec(requestSpec)
            .body(new ContestantDTO("player2@example.com", "Second Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");
        String secondInitMessage = messageQueue.poll(5, TimeUnit.SECONDS);
        assertThat(secondInitMessage).isNotNull();
        GameNotificationDTO secondInitNotification = objectMapper.readValue(secondInitMessage, GameNotificationDTO.class);
        assertThat(secondInitNotification.type().equals("InitGame")).isTrue();
        assertThat(secondInitNotification.userid()).isEqualTo("player2@example.com");

        // Avbryt detta spel
        given().spec(requestSpec).post("/game-abort");
        String abortMessage = messageQueue.poll(5, TimeUnit.SECONDS);
        assertThat(abortMessage).isNotNull();
        GameNotificationDTO abortNotification = objectMapper.readValue(abortMessage, GameNotificationDTO.class);
        assertThat(abortNotification.type().equals("AbortGame")).isTrue();
    }

    @Test
    @DisplayName("WebSocket - ska inte skicka notification om inget händer")
    void should_notSendNotification_when_noGameActivity() throws Exception {
        // Lägg till contestant (utan att starta spel)
        given().spec(requestSpec)
            .body(new ContestantDTO("player@example.com", "Test Player"))
            .post("/contestants");

        // Ingen notification ska skickas
        String message = messageQueue.poll(2, TimeUnit.SECONDS);
        assertThat(message).isNull();
    }
}
