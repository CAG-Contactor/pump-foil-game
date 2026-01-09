package se.pumfoilgame.api;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import se.pumfoilgame.dto.ContestantDTO;
import se.pumfoilgame.dto.GameResultDTO;
import se.pumfoilgame.dto.LeaderboardEntryDTO;
import se.pumfoilgame.dto.QueueItemDTO;
import se.pumfoilgame.test.GoBackendTestBase;
import se.pumfoilgame.test.MongoDBResource;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Tester för Game Lifecycle API endpoints (start, finish, abort).
 * Dessa tester körs mot Go-backenden för att verifiera befintligt beteende.
 */
@QuarkusTest
@DisplayName("Game API Tests (mot Go-backend)")
class GameApiTest extends GoBackendTestBase {

    @Test
    @DisplayName("POST /game-start - ska starta spel med första i kön")
    void should_startGameWithFirstInQueue_when_noTimestampProvided() {
        // Lägg till två contestants
        given().spec(requestSpec).body(new ContestantDTO("player1@example.com", "Player 1"))
            .post("/contestants");
        given().spec(requestSpec).body(new ContestantDTO("player2@example.com", "Player 2"))
            .post("/contestants");

        // Starta spel utan timestamp (tar första i kön)
        QueueItemDTO startedGame = given()
            .spec(requestSpec)
        .when()
            .post("/game-start")
        .then()
            .statusCode(200)
            .body("contestant.email", equalTo("player1@example.com"))
            .body("contestant.name", equalTo("Player 1"))
            .body("timestamp", notNullValue())
        .extract()
            .as(QueueItemDTO.class);

        assertThat(startedGame.contestant().email()).isEqualTo("player1@example.com");

        // Kön ska nu endast innehålla player2
        given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(1))
            .body("contestant.email[0]", equalTo("player2@example.com"));
    }

    @Test
    @DisplayName("POST /game-start?timestamp=X - ska starta spel med specifik queue item")
    void should_startGameWithSpecificQueueItem_when_timestampProvided() {
        // Lägg till tre contestants
        given().spec(requestSpec).body(new ContestantDTO("player1@example.com", "Player 1"))
            .post("/contestants");

        QueueItemDTO player2Queue = given().spec(requestSpec)
            .body(new ContestantDTO("player2@example.com", "Player 2"))
            .post("/contestants").then().extract().as(QueueItemDTO.class);

        given().spec(requestSpec).body(new ContestantDTO("player3@example.com", "Player 3"))
            .post("/contestants");

        // Starta spel med player2 (mitten)
        QueueItemDTO startedGame = given()
            .spec(requestSpec)
            .queryParam("timestamp", player2Queue.timestamp())
        .when()
            .post("/game-start")
        .then()
            .statusCode(200)
            .body("contestant.email", equalTo("player2@example.com"))
        .extract()
            .as(QueueItemDTO.class);

        // Kön ska nu innehålla player1 och player3
        QueueItemDTO[] queue = given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(2))
            .extract().as(QueueItemDTO[].class);

        assertThat(queue).extracting(q -> q.contestant().email())
            .containsExactly("player1@example.com", "player3@example.com");
    }

    @Test
    @DisplayName("POST /game-start - ska returnera 500 när kön är tom")
    void should_return500_when_queueIsEmpty() {
        given()
            .spec(requestSpec)
        .when()
            .post("/game-start")
        .then()
            .statusCode(500);
    }

    @Test
    @DisplayName("POST /game-start - ska returnera 500 när spel redan pågår")
    void should_return500_when_gameAlreadyInProgress() {
        // Lägg till contestant och starta spel
        given().spec(requestSpec).body(new ContestantDTO("player@example.com", "Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");

        // Lägg till ytterligare en contestant
        given().spec(requestSpec).body(new ContestantDTO("player2@example.com", "Player 2"))
            .post("/contestants");

        // Försök starta nytt spel (ska misslyckas)
        given()
            .spec(requestSpec)
        .when()
            .post("/game-start")
        .then()
            .statusCode(500);
    }

    @Test
    @DisplayName("POST /game-start?timestamp=X - ska returnera 500 för icke-existerande timestamp")
    void should_return500_when_timestampNotFoundInQueue() {
        // Lägg till contestant
        given().spec(requestSpec).body(new ContestantDTO("player@example.com", "Player"))
            .post("/contestants");

        // Försök starta med icke-existerande timestamp
        given()
            .spec(requestSpec)
            .queryParam("timestamp", 999999999L)
        .when()
            .post("/game-start")
        .then()
            .statusCode(500);
    }

    @Test
    @DisplayName("POST /game-finish - ska avsluta spel och returnera leaderboard")
    void should_finishGameAndReturnLeaderboard_when_gameInProgress() {
        // Lägg till contestant och starta spel
        given().spec(requestSpec).body(new ContestantDTO("player@example.com", "Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");

        // Avsluta spel med resultat
        GameResultDTO result = new GameResultDTO(12.5, 25.3);

        LeaderboardEntryDTO[] leaderboard = given()
            .spec(requestSpec)
            .body(result)
        .when()
            .post("/game-finish")
        .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("contestant.email[0]", equalTo("player@example.com"))
            .body("result.splitTime[0]", equalTo(12.5f))
            .body("result.endTime[0]", equalTo(25.3f))
        .extract()
            .as(LeaderboardEntryDTO[].class);

        assertThat(leaderboard[0].contestant().email()).isEqualTo("player@example.com");
        assertThat(leaderboard[0].result().splitTime()).isEqualTo(12.5);
        assertThat(leaderboard[0].result().endTime()).isEqualTo(25.3);
    }

    @Test
    @DisplayName("POST /game-finish - ska returnera 500 när inget spel pågår")
    void should_return500_when_noGameInProgress() {
        GameResultDTO result = new GameResultDTO(12.5, 25.3);

        given()
            .spec(requestSpec)
            .body(result)
        .when()
            .post("/game-finish")
        .then()
            .statusCode(500);
    }

    @Test
    @DisplayName("POST /game-abort - ska avbryta pågående spel")
    void should_abortGame_when_gameInProgress() {
        // Lägg till contestant och starta spel
        given().spec(requestSpec).body(new ContestantDTO("player@example.com", "Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");

        // Avbryt spel
        given()
            .spec(requestSpec)
        .when()
            .post("/game-abort")
        .then()
            .statusCode(200)
            .body(equalTo("\"aborted\""));

        // Ska nu kunna starta nytt spel (verifierar att gameState är reset)
        given().spec(requestSpec).body(new ContestantDTO("player2@example.com", "Player 2"))
            .post("/contestants");

        given().spec(requestSpec).post("/game-start")
            .then().statusCode(200);
    }

    @Test
    @DisplayName("POST /game-abort - ska returnera 200 även om inget spel pågår")
    void should_return200_when_abortingWithNoGameInProgress() {
        given()
            .spec(requestSpec)
        .when()
            .post("/game-abort")
        .then()
            .statusCode(200);
    }

    @Test
    @DisplayName("Komplett spelflöde - från kö till leaderboard")
    void should_completeFullGameFlow_when_playingMultipleGames() {
        // Lägg till tre spelare
        given().spec(requestSpec).body(new ContestantDTO("player1@example.com", "Player 1"))
            .post("/contestants");
        given().spec(requestSpec).body(new ContestantDTO("player2@example.com", "Player 2"))
            .post("/contestants");
        given().spec(requestSpec).body(new ContestantDTO("player3@example.com", "Player 3"))
            .post("/contestants");

        // Spel 1: Player 1
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec).body(new GameResultDTO(15.0, 30.0))
            .post("/game-finish");

        // Spel 2: Player 2 (bättre tid)
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec).body(new GameResultDTO(12.0, 25.0))
            .post("/game-finish");

        // Spel 3: Player 3 (sämre tid)
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec).body(new GameResultDTO(18.0, 35.0))
            .post("/game-finish");

        // Verifiera leaderboard (sorterad på endTime)
        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec).get("/leaderboard")
            .then().body("$", hasSize(3))
            .extract().as(LeaderboardEntryDTO[].class);

        // Ska vara sorterad på endTime (lägst först)
        assertThat(leaderboard[0].contestant().email()).isEqualTo("player2@example.com");
        assertThat(leaderboard[0].result().endTime()).isEqualTo(25.0);

        assertThat(leaderboard[1].contestant().email()).isEqualTo("player1@example.com");
        assertThat(leaderboard[1].result().endTime()).isEqualTo(30.0);

        assertThat(leaderboard[2].contestant().email()).isEqualTo("player3@example.com");
        assertThat(leaderboard[2].result().endTime()).isEqualTo(35.0);
    }
}
