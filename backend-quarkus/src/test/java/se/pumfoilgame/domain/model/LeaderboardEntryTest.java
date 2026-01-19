package se.pumfoilgame.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("LeaderboardEntry Entity Tests")
class LeaderboardEntryTest {

    private final Contestant testContestant = new Contestant("test@example.com", "Test User");
    private final GameResult testResult = new GameResult(15.5, 32.8);

    @Test
    @DisplayName("Ska skapa LeaderboardEntry med giltiga värden")
    void should_createEntry_when_validValues() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);

        assertThat(entry.getContestant()).isEqualTo(testContestant);
        assertThat(entry.getResult()).isEqualTo(testResult);
    }

    @Test
    @DisplayName("Ska kasta exception när contestant är null")
    void should_throwException_when_contestantNull() {
        assertThatThrownBy(() -> new LeaderboardEntry(null, testResult))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Contestant cannot be null");
    }

    @Test
    @DisplayName("Ska kasta exception när result är null")
    void should_throwException_when_resultNull() {
        assertThatThrownBy(() -> new LeaderboardEntry(testContestant, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Result cannot be null");
    }

    @Test
    @DisplayName("withResult ska skapa ny instans med uppdaterat resultat")
    void should_createNewInstance_when_withResult() {
        LeaderboardEntry original = new LeaderboardEntry(testContestant, testResult);
        GameResult newResult = new GameResult(10.0, 25.0);

        LeaderboardEntry updated = original.withResult(newResult);

        assertThat(updated.getContestant()).isEqualTo(original.getContestant());
        assertThat(updated.getResult()).isEqualTo(newResult);
        assertThat(original.getResult()).isEqualTo(testResult); // Original oförändrad
        assertThat(updated).isNotSameAs(original); // Olika instanser
        assertThat(updated).isEqualTo(original); // Men samma identity (contestant)
    }

    @Test
    @DisplayName("shouldUpdateWith ska returnera true när nytt resultat är bättre")
    void should_returnTrue_when_newResultBetter() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);
        GameResult betterResult = new GameResult(10.0, 25.0); // Snabbare

        assertThat(entry.shouldUpdateWith(betterResult)).isTrue();
    }

    @Test
    @DisplayName("shouldUpdateWith ska returnera false när nytt resultat är sämre")
    void should_returnFalse_when_newResultWorse() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);
        GameResult worseResult = new GameResult(20.0, 45.0); // Långsammare

        assertThat(entry.shouldUpdateWith(worseResult)).isFalse();
    }

    @Test
    @DisplayName("shouldUpdateWith ska returnera false när tiderna är lika")
    void should_returnFalse_when_timesEqual() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);
        GameResult sameResult = new GameResult(10.0, 32.8); // Samma endTime

        assertThat(entry.shouldUpdateWith(sameResult)).isFalse();
    }

    @Test
    @DisplayName("shouldUpdateWith ska kasta exception för null")
    void should_throwException_when_shouldUpdateWithNull() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);

        assertThatThrownBy(() -> entry.shouldUpdateWith(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("Cannot compare with null");
    }

    @Test
    @DisplayName("getContestantEmail ska returnera contestant email")
    void should_returnEmail_when_getContestantEmail() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);

        assertThat(entry.getContestantEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("getEndTime ska returnera result endTime")
    void should_returnEndTime_when_getEndTime() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);

        assertThat(entry.getEndTime()).isEqualTo(32.8);
    }

    @Test
    @DisplayName("Två entries med samma contestant ska vara lika")
    void should_beEqual_when_sameContestant() {
        GameResult otherResult = new GameResult(20.0, 40.0);
        LeaderboardEntry entry1 = new LeaderboardEntry(testContestant, testResult);
        LeaderboardEntry entry2 = new LeaderboardEntry(testContestant, otherResult);

        assertThat(entry1).isEqualTo(entry2);
        assertThat(entry1.hashCode()).isEqualTo(entry2.hashCode());
    }

    @Test
    @DisplayName("Två entries med olika contestants ska inte vara lika")
    void should_notBeEqual_when_differentContestants() {
        Contestant other = new Contestant("other@example.com", "Other User");
        LeaderboardEntry entry1 = new LeaderboardEntry(testContestant, testResult);
        LeaderboardEntry entry2 = new LeaderboardEntry(other, testResult);

        assertThat(entry1).isNotEqualTo(entry2);
    }

    @Test
    @DisplayName("toString ska returnera användbar representation")
    void should_returnUsefulString_when_toString() {
        LeaderboardEntry entry = new LeaderboardEntry(testContestant, testResult);
        String str = entry.toString();

        assertThat(str)
            .contains("LeaderboardEntry")
            .contains("test@example.com")
            .contains("Test User");
    }
}
