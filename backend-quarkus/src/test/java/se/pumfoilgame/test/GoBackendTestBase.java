package se.pumfoilgame.test;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import se.pumfoilgame.application.GameApplicationService;

import static io.restassured.RestAssured.given;

/**
 * Basklass för tester som körs mot Quarkus-backenden.
 * Konfigurerar RestAssured att peka mot http://localhost:8081/api/v1
 */
public abstract class GoBackendTestBase {

    protected static final String QUARKUS_BACKEND_BASE_URL = "http://localhost:8081";
    protected static final String API_BASE_PATH = "/api/v1";
    protected static final String MONGODB_URL = "mongodb://localhost:27017";

    protected RequestSpecification requestSpec;

    @Inject
    GameApplicationService gameApplicationService;

    @BeforeEach
    public void setUp() {
        // Konfigurera RestAssured att peka mot Quarkus-backend
        requestSpec = new RequestSpecBuilder()
            .setBaseUri(QUARKUS_BACKEND_BASE_URL)
            .setBasePath(API_BASE_PATH)
            .setContentType(ContentType.JSON)
            .setAccept(ContentType.JSON)
            .build();

        // Rensa databasen mellan tester (anslut direkt till lokal MongoDB)
        cleanDatabase();
    }

    /**
     * Rensa all data från databasen mellan tester.
     */
    private void cleanDatabase() {
        // Reset game state
        if (gameApplicationService != null) {
            gameApplicationService.resetGameState();
        }

        // Avbryt eventuellt pågående spel först
        try {
            given()
                .baseUri(QUARKUS_BACKEND_BASE_URL)
                .basePath(API_BASE_PATH)
                .post("/game-abort");
        } catch (Exception e) {
            // Ignorera om abort misslyckas
        }

        // Rensa databas-collectioner (använd test database name)
        try (MongoClient client = MongoClients.create(MONGODB_URL)) {
            var database = client.getDatabase("foildb-test");
            database.getCollection("contestants").drop();
            database.getCollection("queue").drop();
            database.getCollection("leaderboard").drop();
        } catch (Exception e) {
            // Ignorera om databas inte finns eller inte kan nås
            System.err.println("Warning: Could not clean database: " + e.getMessage());
        }
    }
}
