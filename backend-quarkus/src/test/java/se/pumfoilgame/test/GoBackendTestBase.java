package se.pumfoilgame.test;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;

import static io.restassured.RestAssured.given;

/**
 * Basklass för tester som körs mot Go-backenden.
 * Konfigurerar RestAssured att peka mot http://localhost:8080/api/v1
 */
public abstract class GoBackendTestBase {

    protected static final String GO_BACKEND_BASE_URL = "http://localhost:8080";
    protected static final String API_BASE_PATH = "/api/v1";
    protected static final String MONGODB_URL = "mongodb://localhost:27017";

    protected RequestSpecification requestSpec;

    @BeforeEach
    public void setUp() {
        // Konfigurera RestAssured att peka mot Go-backend
        requestSpec = new RequestSpecBuilder()
            .setBaseUri(GO_BACKEND_BASE_URL)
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
        // Avbryt eventuellt pågående spel först
        try {
            given()
                .baseUri(GO_BACKEND_BASE_URL)
                .basePath(API_BASE_PATH)
                .post("/game-abort");
        } catch (Exception e) {
            // Ignorera om abort misslyckas
        }

        // Rensa databas-collectioner
        try (MongoClient client = MongoClients.create(MONGODB_URL)) {
            var database = client.getDatabase("foildb");
            database.getCollection("contestants").drop();
            database.getCollection("queue").drop();
            database.getCollection("leaderboard").drop();
        } catch (Exception e) {
            // Ignorera om databas inte finns eller inte kan nås
            System.err.println("Warning: Could not clean database: " + e.getMessage());
        }
    }
}
