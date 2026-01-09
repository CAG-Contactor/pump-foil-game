package se.pumfoilgame.api;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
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
 * Tester för Queue API endpoints.
 * Dessa tester körs mot Go-backenden för att verifiera befintligt beteende.
 */
@QuarkusTest
@DisplayName("Queue API Tests (mot Go-backend)")
class QueueApiTest extends GoBackendTestBase {

    @Test
    @DisplayName("GET /queue - ska returnera tom lista när kön är tom")
    void should_returnEmptyQueue_when_noItemsInQueue() {
        given()
            .spec(requestSpec)
        .when()
            .get("/queue")
        .then()
            .statusCode(200)
            .body("$", hasSize(0));
    }

    @Test
    @DisplayName("GET /queue - ska returnera köade contestants i timestamp-ordning")
    void should_returnQueueInTimestampOrder_when_multipleItems() {
        // Lägg till tre contestants
        given().spec(requestSpec).body(new ContestantDTO("first@example.com", "First"))
            .post("/contestants");

        // Vänta lite för att få olika timestamps
        try { Thread.sleep(10); } catch (InterruptedException e) {}

        given().spec(requestSpec).body(new ContestantDTO("second@example.com", "Second"))
            .post("/contestants");

        try { Thread.sleep(10); } catch (InterruptedException e) {}

        given().spec(requestSpec).body(new ContestantDTO("third@example.com", "Third"))
            .post("/contestants");

        QueueItemDTO[] queue = given()
            .spec(requestSpec)
        .when()
            .get("/queue")
        .then()
            .statusCode(200)
            .body("$", hasSize(3))
        .extract()
            .as(QueueItemDTO[].class);

        // Verifiera ordning baserat på timestamp
        assertThat(queue[0].timestamp()).isLessThan(queue[1].timestamp());
        assertThat(queue[1].timestamp()).isLessThan(queue[2].timestamp());

        // Verifiera att email är i rätt ordning
        assertThat(queue[0].contestant().email()).isEqualTo("first@example.com");
        assertThat(queue[1].contestant().email()).isEqualTo("second@example.com");
        assertThat(queue[2].contestant().email()).isEqualTo("third@example.com");
    }

    @Test
    @DisplayName("DELETE /queue/{timestamp} - ska ta bort specifik queue item")
    void should_removeQueueItem_when_validTimestamp() {
        // Lägg till contestant
        QueueItemDTO queueItem = given().spec(requestSpec)
            .body(new ContestantDTO("remove@example.com", "Remove Me"))
            .post("/contestants")
            .then().extract().as(QueueItemDTO.class);

        // Verifiera att den finns i kön
        given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(1));

        // Ta bort från kön
        given()
            .spec(requestSpec)
        .when()
            .delete("/queue/" + queueItem.timestamp())
        .then()
            .statusCode(200);

        // Verifiera att kön är tom
        given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(0));

        // Men contestant ska fortfarande finnas
        given().spec(requestSpec).get("/contestants")
            .then().body("$", hasSize(1));
    }

    @Test
    @DisplayName("DELETE /queue/{timestamp} - Go returnerar 200 även för icke-existerande timestamp")
    void should_return200_when_deletingNonExistentTimestamp() {
        // OBS: Go-backend returnerar 200 även om timestamp inte finns
        // Quarkus ska returnera 404 för bättre semantik
        given()
            .spec(requestSpec)
        .when()
            .delete("/queue/999999999")
        .then()
            .statusCode(200);
    }

    @Test
    @DisplayName("GET /queue - ska inte innehålla contestant som startat spel")
    void should_notContainStartedGame_when_gameIsInProgress() {
        // Lägg till två contestants
        given().spec(requestSpec).body(new ContestantDTO("player1@example.com", "Player 1"))
            .post("/contestants");
        given().spec(requestSpec).body(new ContestantDTO("player2@example.com", "Player 2"))
            .post("/contestants");

        // Starta spel (tar bort första från kön)
        given().spec(requestSpec).post("/game-start");

        // Kön ska nu endast innehålla en person
        given()
            .spec(requestSpec)
        .when()
            .get("/queue")
        .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("contestant.email[0]", equalTo("player2@example.com"));
    }

    @Test
    @DisplayName("DELETE /queue/{timestamp} - ska ta bort endast specifik post vid flera i kö")
    void should_removeOnlySpecificItem_when_multipleInQueue() {
        // Lägg till tre contestants
        QueueItemDTO item1 = given().spec(requestSpec)
            .body(new ContestantDTO("user1@example.com", "User 1"))
            .post("/contestants").then().extract().as(QueueItemDTO.class);

        QueueItemDTO item2 = given().spec(requestSpec)
            .body(new ContestantDTO("user2@example.com", "User 2"))
            .post("/contestants").then().extract().as(QueueItemDTO.class);

        QueueItemDTO item3 = given().spec(requestSpec)
            .body(new ContestantDTO("user3@example.com", "User 3"))
            .post("/contestants").then().extract().as(QueueItemDTO.class);

        // Ta bort mitten-posten
        given().spec(requestSpec).delete("/queue/" + item2.timestamp());

        // Verifiera att endast item2 är borta
        QueueItemDTO[] queue = given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(2))
            .extract().as(QueueItemDTO[].class);

        assertThat(queue).extracting(q -> q.contestant().email())
            .containsExactly("user1@example.com", "user3@example.com");
    }
}
