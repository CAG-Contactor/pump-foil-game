package se.pumfoilgame.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GameState Value Object Tests")
class GameStateTest {

    private final Contestant testContestant = new Contestant("test@example.com", "Test User");

    @Test
    @DisplayName("idle() ska skapa IDLE state utan contestant")
    void should_createIdleState_when_usingIdleFactory() {
        GameState state = GameState.idle();

        assertThat(state.type()).isEqualTo(GameState.GameStateType.IDLE);
        assertThat(state.currentContestant()).isEmpty();
        assertThat(state.isIdle()).isTrue();
        assertThat(state.isInProgress()).isFalse();
    }

    @Test
    @DisplayName("inProgress() ska skapa IN_PROGRESS state med contestant")
    void should_createInProgressState_when_usingInProgressFactory() {
        GameState state = GameState.inProgress(testContestant);

        assertThat(state.type()).isEqualTo(GameState.GameStateType.IN_PROGRESS);
        assertThat(state.currentContestant()).isPresent();
        assertThat(state.currentContestant()).contains(testContestant);
        assertThat(state.isIdle()).isFalse();
        assertThat(state.isInProgress()).isTrue();
    }

    @Test
    @DisplayName("inProgress() ska kasta exception när contestant är null")
    void should_throwException_when_inProgressWithNull() {
        assertThatThrownBy(() -> GameState.inProgress(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Contestant cannot be null");
    }

    @Test
    @DisplayName("Constructor ska kasta exception för IDLE med contestant")
    void should_throwException_when_idleWithContestant() {
        assertThatThrownBy(() -> new GameState(
            GameState.GameStateType.IDLE,
            Optional.of(testContestant)
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("IDLE state cannot have a contestant");
    }

    @Test
    @DisplayName("Constructor ska kasta exception för IN_PROGRESS utan contestant")
    void should_throwException_when_inProgressWithoutContestant() {
        assertThatThrownBy(() -> new GameState(
            GameState.GameStateType.IN_PROGRESS,
            Optional.empty()
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("IN_PROGRESS state must have a contestant");
    }

    @Test
    @DisplayName("isPlayingContestant ska returnera true för rätt contestant i IN_PROGRESS")
    void should_returnTrue_when_sameContestantPlaying() {
        GameState state = GameState.inProgress(testContestant);

        assertThat(state.isPlayingContestant(testContestant)).isTrue();
    }

    @Test
    @DisplayName("isPlayingContestant ska returnera false för annan contestant")
    void should_returnFalse_when_differentContestant() {
        Contestant other = new Contestant("other@example.com", "Other User");
        GameState state = GameState.inProgress(testContestant);

        assertThat(state.isPlayingContestant(other)).isFalse();
    }

    @Test
    @DisplayName("isPlayingContestant ska returnera false i IDLE state")
    void should_returnFalse_when_idle() {
        GameState state = GameState.idle();

        assertThat(state.isPlayingContestant(testContestant)).isFalse();
    }

    @Test
    @DisplayName("isPlayingContestant ska returnera false för null")
    void should_returnFalse_when_nullContestant() {
        GameState state = GameState.inProgress(testContestant);

        assertThat(state.isPlayingContestant(null)).isFalse();
    }

    @Test
    @DisplayName("Två IDLE states ska vara lika")
    void should_beEqual_when_bothIdle() {
        GameState state1 = GameState.idle();
        GameState state2 = GameState.idle();

        assertThat(state1).isEqualTo(state2);
    }

    @Test
    @DisplayName("Två IN_PROGRESS med samma contestant ska vara lika")
    void should_beEqual_when_sameContestant() {
        GameState state1 = GameState.inProgress(testContestant);
        GameState state2 = GameState.inProgress(testContestant);

        assertThat(state1).isEqualTo(state2);
    }

    @Test
    @DisplayName("IDLE och IN_PROGRESS ska inte vara lika")
    void should_notBeEqual_when_differentTypes() {
        GameState idle = GameState.idle();
        GameState inProgress = GameState.inProgress(testContestant);

        assertThat(idle).isNotEqualTo(inProgress);
    }
}
