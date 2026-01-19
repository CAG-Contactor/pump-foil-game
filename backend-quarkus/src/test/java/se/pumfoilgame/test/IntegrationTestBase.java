package se.pumfoilgame.test;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;

import static io.restassured.RestAssured.given;

/**
 * Basklass för integration tester som körs mot Quarkus-backenden.
 * Rensar ENDAST före första testet, inte mellan varje test.
 */
public abstract class IntegrationTestBase {

    protected static final String QUARKUS_BACKEND_BASE_URL = "http://localhost:8081";
    protected static final String API_BASE_PATH = "/api/v1";
    protected static final String MONGODB_URL = "mongodb://localhost:27017";

    protected static RequestSpecification requestSpec;

    @BeforeAll
    public static void setUpOnce() {
        // Konfigurera RestAssured att peka mot Quarkus-backend
        requestSpec = new RequestSpecBuilder()
            .setBaseUri(QUARKUS_BACKEND_BASE_URL)
            .setBasePath(API_BASE_PATH)
            .setContentType(ContentType.JSON)
            .setAccept(ContentType.JSON)
            .build();

        // Rensa databasen ENDAST före hela testsviten
        cleanDatabase();
    }

    /**
     * Rensa all data från databasen.
     */
    private static void cleanDatabase() {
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
