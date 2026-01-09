package se.pumfoilgame.api;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import se.pumfoilgame.dto.ContestantDTO;
import se.pumfoilgame.dto.GameResultDTO;
import se.pumfoilgame.dto.LeaderboardEntryDTO;
import se.pumfoilgame.test.GoBackendTestBase;
import se.pumfoilgame.test.MongoDBResource;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Tester för Leaderboard API endpoints.
 * Dessa tester körs mot Go-backenden för att verifiera befintligt beteende.
 */
@QuarkusTest
@DisplayName("Leaderboard API Tests (mot Go-backend)")
class LeaderboardApiTest extends GoBackendTestBase {

    @Test
    @DisplayName("GET /leaderboard - ska returnera tom lista när ingen har spelat")
    void should_returnEmptyLeaderboard_when_noGamesPlayed() {
        given()
            .spec(requestSpec)
        .when()
            .get("/leaderboard")
        .then()
            .statusCode(200)
            .body("$", hasSize(0));
    }

    @Test
    @DisplayName("GET /leaderboard - ska returnera sorterad lista på endTime")
    void should_returnSortedLeaderboard_when_multipleGamesCompleted() {
        // Spela tre spel med olika tider
        playGame("player1@example.com", "Player 1", 15.0, 30.0);
        playGame("player2@example.com", "Player 2", 12.0, 25.0);
        playGame("player3@example.com", "Player 3", 18.0, 35.0);

        LeaderboardEntryDTO[] leaderboard = given()
            .spec(requestSpec)
        .when()
            .get("/leaderboard")
        .then()
            .statusCode(200)
            .body("$", hasSize(3))
        .extract()
            .as(LeaderboardEntryDTO[].class);

        // Verifiera sortering (lägst endTime först)
        assertThat(leaderboard[0].result().endTime()).isEqualTo(25.0);
        assertThat(leaderboard[1].result().endTime()).isEqualTo(30.0);
        assertThat(leaderboard[2].result().endTime()).isEqualTo(35.0);
    }

    @Test
    @DisplayName("GET /leaderboard - ska uppdatera befintlig post om spelaren spelar igen med bättre tid")
    void should_updateLeaderboardEntry_when_playerImprovesScore() {
        // Första försöket
        playGame("player@example.com", "Player", 20.0, 40.0);

        LeaderboardEntryDTO[] leaderboard1 = given().spec(requestSpec).get("/leaderboard")
            .then().extract().as(LeaderboardEntryDTO[].class);
        assertThat(leaderboard1).hasSize(1);
        assertThat(leaderboard1[0].result().endTime()).isEqualTo(40.0);

        // Andra försöket med bättre tid
        given().spec(requestSpec).body(new ContestantDTO("player@example.com", "Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec).body(new GameResultDTO(15.0, 30.0))
            .post("/game-finish");

        LeaderboardEntryDTO[] leaderboard2 = given().spec(requestSpec).get("/leaderboard")
            .then().extract().as(LeaderboardEntryDTO[].class);

        // Ska fortfarande vara en post, men med bättre tid
        assertThat(leaderboard2).hasSize(1);
        assertThat(leaderboard2[0].contestant().email()).isEqualTo("player@example.com");
        assertThat(leaderboard2[0].result().endTime()).isEqualTo(30.0);
        assertThat(leaderboard2[0].result().splitTime()).isEqualTo(15.0);
    }

    @Test
    @DisplayName("GET /leaderboard - ska INTE uppdatera om spelaren spelar igen med sämre tid")
    void should_notUpdateLeaderboardEntry_when_playerScoreIsWorse() {
        // Första försöket (bra tid)
        playGame("player@example.com", "Player", 15.0, 30.0);

        // Andra försöket med sämre tid
        given().spec(requestSpec).body(new ContestantDTO("player@example.com", "Player"))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec).body(new GameResultDTO(20.0, 40.0))
            .post("/game-finish");

        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec).get("/leaderboard")
            .then().extract().as(LeaderboardEntryDTO[].class);

        // Ska behålla den bättre tiden
        assertThat(leaderboard).hasSize(1);
        assertThat(leaderboard[0].result().endTime()).isEqualTo(30.0);
        assertThat(leaderboard[0].result().splitTime()).isEqualTo(15.0);
    }

    @Test
    @DisplayName("GET /leaderboard - ska inkludera både splitTime och endTime")
    void should_includeAllResultFields_when_retrievingLeaderboard() {
        playGame("player@example.com", "Player", 12.5, 25.8);

        given()
            .spec(requestSpec)
        .when()
            .get("/leaderboard")
        .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("contestant.email[0]", equalTo("player@example.com"))
            .body("contestant.name[0]", equalTo("Player"))
            .body("result.splitTime[0]", equalTo(12.5f))
            .body("result.endTime[0]", equalTo(25.8f));
    }

    @Test
    @DisplayName("GET /leaderboard - ska hantera många spelare korrekt")
    void should_handleManyPlayers_when_multipleGamesCompleted() {
        // Spela 10 spel
        for (int i = 1; i <= 10; i++) {
            double endTime = 20.0 + i;
            playGame("player" + i + "@example.com", "Player " + i, endTime / 2, endTime);
        }

        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec).get("/leaderboard")
            .then().body("$", hasSize(10))
            .extract().as(LeaderboardEntryDTO[].class);

        // Verifiera att sorteringen stämmer
        for (int i = 0; i < leaderboard.length - 1; i++) {
            assertThat(leaderboard[i].result().endTime())
                .isLessThan(leaderboard[i + 1].result().endTime());
        }
    }

    @Test
    @DisplayName("GET /leaderboard - ska returnera samma resultat vid upprepade anrop")
    void should_returnConsistentResults_when_calledMultipleTimes() {
        playGame("player1@example.com", "Player 1", 15.0, 30.0);
        playGame("player2@example.com", "Player 2", 12.0, 25.0);

        LeaderboardEntryDTO[] leaderboard1 = given().spec(requestSpec).get("/leaderboard")
            .then().extract().as(LeaderboardEntryDTO[].class);

        LeaderboardEntryDTO[] leaderboard2 = given().spec(requestSpec).get("/leaderboard")
            .then().extract().as(LeaderboardEntryDTO[].class);

        LeaderboardEntryDTO[] leaderboard3 = given().spec(requestSpec).get("/leaderboard")
            .then().extract().as(LeaderboardEntryDTO[].class);

        assertThat(leaderboard1).hasSize(2);
        assertThat(leaderboard2).hasSize(2);
        assertThat(leaderboard3).hasSize(2);

        // Verifiera att ordningen är densamma
        for (int i = 0; i < 2; i++) {
            assertThat(leaderboard1[i].contestant().email())
                .isEqualTo(leaderboard2[i].contestant().email())
                .isEqualTo(leaderboard3[i].contestant().email());
        }
    }

    /**
     * Hjälpmetod för att spela ett komplett spel.
     */
    private void playGame(String email, String name, double splitTime, double endTime) {
        given().spec(requestSpec).body(new ContestantDTO(email, name))
            .post("/contestants");
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec).body(new GameResultDTO(splitTime, endTime))
            .post("/game-finish");
    }
}
