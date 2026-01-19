package se.pumfoilgame.api;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import se.pumfoilgame.dto.ContestantDTO;
import se.pumfoilgame.dto.QueueItemDTO;
import se.pumfoilgame.test.GoBackendTestBase;
import se.pumfoilgame.test.MongoDBResource;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Tester för Contestant API endpoints.
 * Dessa tester körs mot Go-backenden för att verifiera befintligt beteende.
 */
@QuarkusTest
@DisplayName("Contestant API Tests (mot Go-backend)")
class ContestantApiTest extends GoBackendTestBase {

    @Test
    @DisplayName("GET /contestants - Go-backend returnerar 400 när inga contestants finns (bugg)")
    void should_return400_when_noContestants() {
        // OBS: Detta är ett känt beteende i Go-backend där nil returneras istället för tom array
        // När vi implementerar Quarkus ska detta fixas till att returnera 200 med tom array
        given()
            .spec(requestSpec)
        .when()
            .get("/contestants")
        .then()
            .statusCode(400)
            .body("error", equalTo("invalid filter"));
    }

    @Test
    @DisplayName("POST /contestants - ska skapa ny contestant och lägga i kö")
    void should_createContestantAndEnqueue_when_validData() {
        ContestantDTO contestant = new ContestantDTO("test@example.com", "Test User");

        QueueItemDTO queueItem = given()
            .spec(requestSpec)
            .body(contestant)
        .when()
            .post("/contestants")
        .then()
            .statusCode(200)
            .body("contestant.email", equalTo("test@example.com"))
            .body("contestant.name", equalTo("Test User"))
            .body("timestamp", notNullValue())
        .extract()
            .as(QueueItemDTO.class);

        assertThat(queueItem.timestamp()).isPositive();
        assertThat(queueItem.contestant().email()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("POST /contestants - ska returnera befintlig kö-post vid duplicerad email")
    void should_returnExistingQueueItem_when_duplicateEmail() {
        ContestantDTO contestant = new ContestantDTO("duplicate@example.com", "Duplicate User");

        // Skapa första gången
        QueueItemDTO firstQueueItem = given()
            .spec(requestSpec)
            .body(contestant)
        .when()
            .post("/contestants")
        .then()
            .statusCode(200)
        .extract()
            .as(QueueItemDTO.class);

        // Försök skapa igen med samma email
        QueueItemDTO secondQueueItem = given()
            .spec(requestSpec)
            .body(new ContestantDTO("duplicate@example.com", "Different Name"))
        .when()
            .post("/contestants")
        .then()
            .statusCode(200)
        .extract()
            .as(QueueItemDTO.class);

        // Ska returnera samma timestamp (sista i kön)
        assertThat(secondQueueItem.timestamp()).isEqualTo(firstQueueItem.timestamp());
    }

    @Test
    @DisplayName("GET /contestants?filter=ALL - ska returnera alla contestants")
    void should_returnAllContestants_when_filterIsAll() {
        // Lägg till två contestants
        given().spec(requestSpec).body(new ContestantDTO("user1@example.com", "User One"))
            .post("/contestants");
        given().spec(requestSpec).body(new ContestantDTO("user2@example.com", "User Two"))
            .post("/contestants");

        given()
            .spec(requestSpec)
            .queryParam("filter", "ALL")
        .when()
            .get("/contestants")
        .then()
            .statusCode(200)
            .body("$", hasSize(2))
            .body("email", hasItems("user1@example.com", "user2@example.com"));
    }

    @Test
    @DisplayName("GET /contestants?filter=ENQUEUED - ska returnera endast köade contestants")
    void should_returnEnqueuedContestants_when_filterIsEnqueued() {
        // Lägg till två contestants (båda hamnar i kö)
        given().spec(requestSpec).body(new ContestantDTO("queued1@example.com", "Queued One"))
            .post("/contestants");
        given().spec(requestSpec).body(new ContestantDTO("queued2@example.com", "Queued Two"))
            .post("/contestants");

        given()
            .spec(requestSpec)
            .queryParam("filter", "ENQUEUED")
        .when()
            .get("/contestants")
        .then()
            .statusCode(200)
            .body("$", hasSize(2));
    }

    @Test
    @DisplayName("GET /contestants?filter=NOT_ENQUEUED - ska returnera endast icke-köade contestants")
    void should_returnNotEnqueuedContestants_when_filterIsNotEnqueued() {
        // Lägg till och starta ett spel (tar bort från kö)
        given().spec(requestSpec).body(new ContestantDTO("player@example.com", "Player"))
            .post("/contestants");

        // Starta spel (tar bort från kö)
        given().spec(requestSpec).post("/game-start");

        // Lägg till en ny contestant (finns i kö)
        given().spec(requestSpec).body(new ContestantDTO("queued@example.com", "Queued"))
            .post("/contestants");

        given()
            .spec(requestSpec)
            .queryParam("filter", "NOT_ENQUEUED")
        .when()
            .get("/contestants")
        .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("email", hasItem("player@example.com"));
    }

    @Test
    @DisplayName("DELETE /contestants/{email} - ska ta bort contestant och kö-post")
    void should_deleteContestantAndQueueItem_when_validEmail() {
        // Skapa contestant
        given().spec(requestSpec).body(new ContestantDTO("delete@example.com", "Delete Me"))
            .post("/contestants");

        // Verifiera att den finns
        given().spec(requestSpec).get("/contestants")
            .then().body("$", hasSize(1));

        // Ta bort
        given()
            .spec(requestSpec)
        .when()
            .delete("/contestants/delete@example.com")
        .then()
            .statusCode(200);

        // Verifiera att den är borta (Go returnerar 400 när inga finns)
        given().spec(requestSpec).get("/contestants")
            .then().statusCode(400);

        // Verifiera att kö-posten också är borta
        given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(0));
    }

    @Test
    @DisplayName("DELETE /contestants/{email} - ska returnera 500 för icke-existerande email")
    void should_return500_when_deletingNonExistentEmail() {
        given()
            .spec(requestSpec)
        .when()
            .delete("/contestants/nonexistent@example.com")
        .then()
            .statusCode(500);
    }

    @Test
    @DisplayName("GET /contestants?filter=INVALID - ska returnera 400 för ogiltig filter")
    void should_return400_when_invalidFilter() {
        given()
            .spec(requestSpec)
            .queryParam("filter", "INVALID_FILTER")
        .when()
            .get("/contestants")
        .then()
            .statusCode(400);
    }
}
