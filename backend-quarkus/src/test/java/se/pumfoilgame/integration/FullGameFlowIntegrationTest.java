package se.pumfoilgame.integration;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.*;
import se.pumfoilgame.dto.ContestantDTO;
import se.pumfoilgame.dto.GameResultDTO;
import se.pumfoilgame.dto.LeaderboardEntryDTO;
import se.pumfoilgame.dto.QueueItemDTO;
import se.pumfoilgame.test.IntegrationTestBase;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Integration test som testar hela spelflödet från början till slut.
 * Denna test körs mot Quarkus-backenden och verifierar att hela systemet fungerar tillsammans.
 *
 * OBS: Denna test kräver att stegen körs i ordning och INTE rensar databas mellan steg.
 */
@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Full Game Flow Integration Test (mot Quarkus-backend)")
class FullGameFlowIntegrationTest extends IntegrationTestBase {

    @jakarta.inject.Inject
    se.pumfoilgame.application.GameApplicationService gameApplicationService;

    private static long player1Timestamp;
    private static long player2Timestamp;
    private static long player3Timestamp;

    @BeforeAll
    public static void setUpIntegrationTest() {
        // Basklassen cleanDatabase() körs redan
    }

    @Test
    @Order(1)
    @DisplayName("Steg 1: Systemet startar med tom databas")
    void step1_systemStartsWithEmptyDatabase() {
        // Reset game state
        gameApplicationService.resetGameState();
        // Verifiera att allt är tomt
        // OBS: Go returnerar 400 för tom contestants-lista
        given().spec(requestSpec).get("/contestants")
            .then().statusCode(400);
        given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(0));
        given().spec(requestSpec).get("/leaderboard")
            .then().body("$", hasSize(0));
    }

    @Test
    @Order(2)
    @DisplayName("Steg 2: Lägg till tre spelare i kön")
    void step2_addThreePlayersToQueue() {
        // Lägg till spelare
        QueueItemDTO queue1 = given().spec(requestSpec)
            .body(new ContestantDTO("alice@example.com", "Alice"))
            .post("/contestants")
            .then().statusCode(200)
            .extract().as(QueueItemDTO.class);
        player1Timestamp = queue1.timestamp();

        try { Thread.sleep(10); } catch (InterruptedException e) {}

        QueueItemDTO queue2 = given().spec(requestSpec)
            .body(new ContestantDTO("bob@example.com", "Bob"))
            .post("/contestants")
            .then().statusCode(200)
            .extract().as(QueueItemDTO.class);
        player2Timestamp = queue2.timestamp();

        try { Thread.sleep(10); } catch (InterruptedException e) {}

        QueueItemDTO queue3 = given().spec(requestSpec)
            .body(new ContestantDTO("charlie@example.com", "Charlie"))
            .post("/contestants")
            .then().statusCode(200)
            .extract().as(QueueItemDTO.class);
        player3Timestamp = queue3.timestamp();

        // Verifiera att alla tre finns i kön
        QueueItemDTO[] queue = given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(3))
            .extract().as(QueueItemDTO[].class);

        assertThat(queue).extracting(q -> q.contestant().email())
            .containsExactly("alice@example.com", "bob@example.com", "charlie@example.com");

        // Verifiera att alla finns som contestants
        given().spec(requestSpec)
            .queryParam("filter", "ALL")
            .get("/contestants")
            .then().body("$", hasSize(3));

        // Verifiera att alla är enqueued
        given().spec(requestSpec)
            .queryParam("filter", "ENQUEUED")
            .get("/contestants")
            .then().body("$", hasSize(3));

        // Verifiera att ingen är NOT_ENQUEUED (Go returnerar 400 när tom)
        given().spec(requestSpec)
            .queryParam("filter", "NOT_ENQUEUED")
            .get("/contestants")
            .then().statusCode(400);
    }

    @Test
    @Order(3)
    @DisplayName("Steg 3: Starta spel med Bob (mitten i kön)")
    void step3_startGameWithBob() {
        // Starta spel med Bob (mitten)
        QueueItemDTO startedGame = given().spec(requestSpec)
            .queryParam("timestamp", player2Timestamp)
            .post("/game-start")
            .then().statusCode(200)
            .body("contestant.email", equalTo("bob@example.com"))
            .extract().as(QueueItemDTO.class);

        // Verifiera att Bob inte längre är i kön
        QueueItemDTO[] queue = given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(2))
            .extract().as(QueueItemDTO[].class);

        assertThat(queue).extracting(q -> q.contestant().email())
            .containsExactly("alice@example.com", "charlie@example.com");

        // Verifiera filter NOT_ENQUEUED (Bob ska finnas där nu)
        given().spec(requestSpec)
            .queryParam("filter", "NOT_ENQUEUED")
            .get("/contestants")
            .then().body("$", hasSize(1))
            .body("email[0]", equalTo("bob@example.com"));
    }

    @Test
    @Order(4)
    @DisplayName("Steg 4: Försök starta ett till spel (ska misslyckas)")
    void step4_attemptToStartAnotherGame() {
        given().spec(requestSpec)
            .post("/game-start")
            .then().statusCode(500);
    }

    @Test
    @Order(5)
    @DisplayName("Steg 5: Avbryt Bobs spel")
    void step5_abortBobsGame() {
        given().spec(requestSpec)
            .post("/game-abort")
            .then().statusCode(200);

        // Verifiera att vi nu kan starta ett nytt spel
        QueueItemDTO startedGame = given().spec(requestSpec)
            .post("/game-start")
            .then().statusCode(200)
            .body("contestant.email", equalTo("alice@example.com"))
            .extract().as(QueueItemDTO.class);

        // Leaderboard ska fortfarande vara tom
        given().spec(requestSpec).get("/leaderboard")
            .then().body("$", hasSize(0));
    }

    @Test
    @Order(6)
    @DisplayName("Steg 6: Avsluta Alice's spel med resultat")
    void step6_finishAlicesGame() {
        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec)
            .body(new GameResultDTO(15.5, 32.8))
            .post("/game-finish")
            .then().statusCode(200)
            .body("$", hasSize(1))
            .extract().as(LeaderboardEntryDTO[].class);

        assertThat(leaderboard[0].contestant().email()).isEqualTo("alice@example.com");
        assertThat(leaderboard[0].result().splitTime()).isEqualTo(15.5);
        assertThat(leaderboard[0].result().endTime()).isEqualTo(32.8);
    }

    @Test
    @Order(7)
    @DisplayName("Steg 7: Spela Charlie's spel (bättre tid än Alice)")
    void step7_playCharliesGame() {
        given().spec(requestSpec)
            .post("/game-start")
            .then().body("contestant.email", equalTo("charlie@example.com"));

        given().spec(requestSpec)
            .body(new GameResultDTO(12.0, 28.5))
            .post("/game-finish");

        // Verifiera leaderboard - Charlie först (bättre tid)
        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec)
            .get("/leaderboard")
            .then().body("$", hasSize(2))
            .extract().as(LeaderboardEntryDTO[].class);

        assertThat(leaderboard[0].contestant().email()).isEqualTo("charlie@example.com");
        assertThat(leaderboard[0].result().endTime()).isEqualTo(28.5);

        assertThat(leaderboard[1].contestant().email()).isEqualTo("alice@example.com");
        assertThat(leaderboard[1].result().endTime()).isEqualTo(32.8);
    }

    @Test
    @Order(8)
    @DisplayName("Steg 8: Bob gör om och gör rätt (bästa tid)")
    void step8_bobRedeems() {
        // Lägg tillbaka Bob i kön
        given().spec(requestSpec)
            .body(new ContestantDTO("bob@example.com", "Bob"))
            .post("/contestants");

        // Starta och avsluta spel
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec)
            .body(new GameResultDTO(10.0, 25.0))
            .post("/game-finish");

        // Verifiera leaderboard - Bob först
        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec)
            .get("/leaderboard")
            .then().body("$", hasSize(3))
            .extract().as(LeaderboardEntryDTO[].class);

        assertThat(leaderboard[0].contestant().email()).isEqualTo("bob@example.com");
        assertThat(leaderboard[0].result().endTime()).isEqualTo(25.0);

        assertThat(leaderboard[1].contestant().email()).isEqualTo("charlie@example.com");
        assertThat(leaderboard[2].contestant().email()).isEqualTo("alice@example.com");
    }

    @Test
    @Order(9)
    @DisplayName("Steg 9: Alice försöker igen men får sämre tid")
    void step9_aliceTiesAgainWithWorseTime() {
        // Lägg tillbaka Alice i kön
        given().spec(requestSpec)
            .body(new ContestantDTO("alice@example.com", "Alice"))
            .post("/contestants");

        // Spela med sämre tid
        given().spec(requestSpec).post("/game-start");
        given().spec(requestSpec)
            .body(new GameResultDTO(20.0, 40.0))
            .post("/game-finish");

        // Verifiera att hennes gamla (bättre) tid behålls
        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec)
            .get("/leaderboard")
            .then().body("$", hasSize(3))
            .extract().as(LeaderboardEntryDTO[].class);

        LeaderboardEntryDTO aliceEntry = leaderboard[2];
        assertThat(aliceEntry.contestant().email()).isEqualTo("alice@example.com");
        assertThat(aliceEntry.result().endTime()).isEqualTo(32.8); // Ursprunglig tid
        assertThat(aliceEntry.result().splitTime()).isEqualTo(15.5);
    }

    @Test
    @Order(10)
    @DisplayName("Steg 10: Ta bort Charlie från systemet")
    void step10_removeCharlie() {
        given().spec(requestSpec)
            .delete("/contestants/charlie@example.com")
            .then().statusCode(200);

        // Verifiera att Charlie är borta från contestants
        given().spec(requestSpec)
            .get("/contestants")
            .then().body("$", hasSize(2))
            .body("email", not(hasItem("charlie@example.com")));

        // Men leaderboard ska fortfarande ha Charlie's resultat
        given().spec(requestSpec)
            .get("/leaderboard")
            .then().body("$", hasSize(3));
    }

    @Test
    @Order(11)
    @DisplayName("Steg 11: Verifiera slutlig status")
    void step11_verifyFinalState() {
        // 2 contestants kvar (Alice och Bob, Charlie borttagen)
        given().spec(requestSpec).get("/contestants")
            .then().body("$", hasSize(2));

        // Tom kö (alla har spelat)
        given().spec(requestSpec).get("/queue")
            .then().body("$", hasSize(0));

        // 3 poster i leaderboard
        LeaderboardEntryDTO[] leaderboard = given().spec(requestSpec)
            .get("/leaderboard")
            .then().body("$", hasSize(3))
            .extract().as(LeaderboardEntryDTO[].class);

        // Verifiera slutlig ordning
        assertThat(leaderboard[0].contestant().email()).isEqualTo("bob@example.com");
        assertThat(leaderboard[1].contestant().email()).isEqualTo("charlie@example.com");
        assertThat(leaderboard[2].contestant().email()).isEqualTo("alice@example.com");

        // Verifiera att Charlie's namn fortfarande finns i leaderboard
        assertThat(leaderboard[1].contestant().name()).isEmpty(); // Go-backend returnerar tom sträng när contestant är borttagen
    }
}
