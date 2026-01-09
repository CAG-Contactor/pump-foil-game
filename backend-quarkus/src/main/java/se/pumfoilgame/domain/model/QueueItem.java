package se.pumfoilgame.domain.model;

import java.util.Objects;

/**
 * QueueItem entity - representerar en post i kön av väntande contestants.
 *
 * <p>Detta är en Entity enligt Domain-Driven Design, med timestamp som unik identitet.
 * Två QueueItems är samma om de har samma timestamp, oavsett contestant.</p>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>Timestamp måste vara >= 0</li>
 *   <li>Contestant får inte vara null</li>
 *   <li>Timestamp är unik (garanteras av repository-lager)</li>
 *   <li>Kön är sorterad efter timestamp (FIFO - First In, First Out)</li>
 * </ul>
 *
 * <p><strong>Immutability:</strong> Denna klass är immutable. Alla fields är final.</p>
 */
public final class QueueItem {

    private final long timestamp;
    private final Contestant contestant;

    /**
     * Skapar en ny QueueItem.
     *
     * @param timestamp tidsstämpel när contestant lades till i kön (Unix milliseconds)
     * @param contestant contestant som står i kön
     * @throws IllegalArgumentException om timestamp är negativ eller contestant är null
     */
    public QueueItem(long timestamp, Contestant contestant) {
        if (timestamp < 0) {
            throw new IllegalArgumentException("Timestamp cannot be negative");
        }
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }

        this.timestamp = timestamp;
        this.contestant = contestant;
    }

    /**
     * Factory method för att skapa en QueueItem med current timestamp.
     *
     * @param contestant contestant att lägga till i kön
     * @return ny QueueItem med timestamp = System.currentTimeMillis()
     * @throws IllegalArgumentException om contestant är null
     */
    public static QueueItem now(Contestant contestant) {
        return new QueueItem(System.currentTimeMillis(), contestant);
    }

    /**
     * Returnerar timestamp (unik identitet).
     *
     * @return timestamp
     */
    public long getTimestamp() {
        return timestamp;
    }

    /**
     * Returnerar contestant som står i kön.
     *
     * @return contestant
     */
    public Contestant getContestant() {
        return contestant;
    }

    /**
     * Jämför denna QueueItem med en annan för att avgöra vilken som är äldst.
     *
     * <p>Används för att sortera kön i FIFO-ordning (lägst timestamp först).</p>
     *
     * @param other den andra QueueItem att jämföra med
     * @return true om denna item är äldre (lägre timestamp), annars false
     * @throws NullPointerException om other är null
     */
    public boolean isOlderThan(QueueItem other) {
        if (other == null) {
            throw new NullPointerException("Cannot compare with null QueueItem");
        }
        return this.timestamp < other.timestamp;
    }

    /**
     * Två QueueItems är samma om de har samma timestamp (identity equality).
     *
     * @param obj objektet att jämföra med
     * @return true om samma timestamp, annars false
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        QueueItem other = (QueueItem) obj;
        return timestamp == other.timestamp;
    }

    /**
     * Hash code baserad på timestamp (identity).
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(timestamp);
    }

    /**
     * String representation för debugging.
     *
     * @return string representation
     */
    @Override
    public String toString() {
        return "QueueItem{timestamp=" + timestamp + ", contestant=" + contestant + "}";
    }
}
