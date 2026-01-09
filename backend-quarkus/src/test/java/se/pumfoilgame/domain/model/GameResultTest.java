package se.pumfoilgame.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests för GameResult value object.
 */
@DisplayName("GameResult Value Object Tests")
class GameResultTest {

    @Test
    @DisplayName("Ska skapa GameResult med giltiga värden")
    void should_createGameResult_when_validValues() {
        // When
        GameResult result = new GameResult(15.5, 32.8);

        // Then
        assertThat(result.splitTime()).isEqualTo(15.5);
        assertThat(result.endTime()).isEqualTo(32.8);
    }

    @Test
    @DisplayName("Ska skapa GameResult när splitTime == endTime")
    void should_createGameResult_when_splitTimeEqualsEndTime() {
        // When
        GameResult result = new GameResult(10.0, 10.0);

        // Then
        assertThat(result.splitTime()).isEqualTo(10.0);
        assertThat(result.endTime()).isEqualTo(10.0);
    }

    @Test
    @DisplayName("Ska skapa GameResult med noll-värden")
    void should_createGameResult_when_zeroValues() {
        // When
        GameResult result = new GameResult(0.0, 0.0);

        // Then
        assertThat(result.splitTime()).isEqualTo(0.0);
        assertThat(result.endTime()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Ska kasta exception när endTime < splitTime")
    void should_throwException_when_endTimeLessThanSplitTime() {
        assertThatThrownBy(() -> new GameResult(20.0, 10.0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("End time")
            .hasMessageContaining("cannot be less than split time");
    }

    @Test
    @DisplayName("Ska kasta exception när splitTime är negativ")
    void should_throwException_when_splitTimeIsNegative() {
        assertThatThrownBy(() -> new GameResult(-5.0, 10.0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Split time cannot be negative");
    }

    @Test
    @DisplayName("Ska kasta exception när endTime är negativ")
    void should_throwException_when_endTimeIsNegative() {
        assertThatThrownBy(() -> new GameResult(5.0, -10.0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("End time cannot be negative");
    }

    @Test
    @DisplayName("Ska kasta exception när båda tider är negativa")
    void should_throwException_when_bothTimesNegative() {
        assertThatThrownBy(() -> new GameResult(-5.0, -10.0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("cannot be negative");
    }

    @Test
    @DisplayName("isFasterThan ska returnera true när detta resultat är snabbare")
    void should_returnTrue_when_thisFaster() {
        // Given
        GameResult fasterResult = new GameResult(10.0, 20.0);
        GameResult slowerResult = new GameResult(10.0, 30.0);

        // Then
        assertThat(fasterResult.isFasterThan(slowerResult)).isTrue();
    }

    @Test
    @DisplayName("isFasterThan ska returnera false när detta resultat är långsammare")
    void should_returnFalse_when_thisSlower() {
        // Given
        GameResult slowerResult = new GameResult(10.0, 30.0);
        GameResult fasterResult = new GameResult(10.0, 20.0);

        // Then
        assertThat(slowerResult.isFasterThan(fasterResult)).isFalse();
    }

    @Test
    @DisplayName("isFasterThan ska returnera false när tiderna är lika")
    void should_returnFalse_when_timesEqual() {
        // Given
        GameResult result1 = new GameResult(10.0, 20.0);
        GameResult result2 = new GameResult(15.0, 20.0);

        // Then
        assertThat(result1.isFasterThan(result2)).isFalse();
        assertThat(result2.isFasterThan(result1)).isFalse();
    }

    @Test
    @DisplayName("isFasterThan ska kasta exception när other är null")
    void should_throwException_when_comparingWithNull() {
        // Given
        GameResult result = new GameResult(10.0, 20.0);

        // Then
        assertThatThrownBy(() -> result.isFasterThan(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("Cannot compare with null");
    }

    @Test
    @DisplayName("getSecondHalfTime ska returnera korrekt värde")
    void should_returnCorrectSecondHalfTime() {
        // Given
        GameResult result = new GameResult(15.5, 32.8);

        // When
        double secondHalf = result.getSecondHalfTime();

        // Then
        assertThat(secondHalf).isCloseTo(17.3, org.assertj.core.data.Offset.offset(0.001));
    }

    @Test
    @DisplayName("getSecondHalfTime ska returnera 0 när splitTime == endTime")
    void should_returnZero_when_splitEqualsEnd() {
        // Given
        GameResult result = new GameResult(20.0, 20.0);

        // When
        double secondHalf = result.getSecondHalfTime();

        // Then
        assertThat(secondHalf).isEqualTo(0.0);
    }

    @Test
    @DisplayName("isValid ska returnera true för giltigt resultat")
    void should_returnTrue_when_resultIsValid() {
        // Given
        GameResult result = new GameResult(15.5, 32.8);

        // Then
        assertThat(result.isValid()).isTrue();
    }

    @Test
    @DisplayName("Två GameResults med samma värden ska vara lika (value equality)")
    void should_beEqual_when_sameValues() {
        // Given
        GameResult result1 = new GameResult(15.5, 32.8);
        GameResult result2 = new GameResult(15.5, 32.8);

        // Then
        assertThat(result1).isEqualTo(result2);
        assertThat(result1.hashCode()).isEqualTo(result2.hashCode());
    }

    @Test
    @DisplayName("Två GameResults med olika värden ska inte vara lika")
    void should_notBeEqual_when_differentValues() {
        // Given
        GameResult result1 = new GameResult(15.5, 32.8);
        GameResult result2 = new GameResult(16.0, 33.0);

        // Then
        assertThat(result1).isNotEqualTo(result2);
    }

    @Test
    @DisplayName("GameResult ska vara lika med sig själv")
    void should_beEqual_when_sameInstance() {
        // Given
        GameResult result = new GameResult(15.5, 32.8);

        // Then
        assertThat(result).isEqualTo(result);
    }

    @Test
    @DisplayName("toString ska returnera användbar representation")
    void should_returnUsefulString_when_toString() {
        // Given
        GameResult result = new GameResult(15.5, 32.8);

        // When
        String str = result.toString();

        // Then
        assertThat(str)
            .contains("GameResult")
            .contains("15.5")
            .contains("32.8");
    }
}
