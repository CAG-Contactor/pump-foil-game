package se.pumfoilgame.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("QueueItem Entity Tests")
class QueueItemTest {

    private final Contestant testContestant = new Contestant("test@example.com", "Test User");

    @Test
    @DisplayName("Ska skapa QueueItem med giltiga värden")
    void should_createQueueItem_when_validValues() {
        QueueItem item = new QueueItem(1000L, testContestant);
        assertThat(item.getTimestamp()).isEqualTo(1000L);
        assertThat(item.getContestant()).isEqualTo(testContestant);
    }

    @Test
    @DisplayName("Factory method now ska skapa QueueItem med current timestamp")
    void should_createWithCurrentTime_when_usingNow() {
        long before = System.currentTimeMillis();
        QueueItem item = QueueItem.now(testContestant);
        long after = System.currentTimeMillis();

        assertThat(item.getTimestamp()).isBetween(before, after);
        assertThat(item.getContestant()).isEqualTo(testContestant);
    }

    @Test
    @DisplayName("Ska kasta exception när timestamp är negativ")
    void should_throwException_when_timestampNegative() {
        assertThatThrownBy(() -> new QueueItem(-1L, testContestant))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Timestamp cannot be negative");
    }

    @Test
    @DisplayName("Ska kasta exception när contestant är null")
    void should_throwException_when_contestantNull() {
        assertThatThrownBy(() -> new QueueItem(1000L, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Contestant cannot be null");
    }

    @Test
    @DisplayName("isOlderThan ska returnera true för äldre item")
    void should_returnTrue_when_thisOlder() {
        QueueItem older = new QueueItem(1000L, testContestant);
        QueueItem newer = new QueueItem(2000L, testContestant);
        assertThat(older.isOlderThan(newer)).isTrue();
    }

    @Test
    @DisplayName("Två QueueItems med samma timestamp ska vara lika")
    void should_beEqual_when_sameTimestamp() {
        Contestant other = new Contestant("other@example.com", "Other");
        QueueItem item1 = new QueueItem(1000L, testContestant);
        QueueItem item2 = new QueueItem(1000L, other);
        assertThat(item1).isEqualTo(item2);
    }
}
