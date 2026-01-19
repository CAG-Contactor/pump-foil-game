package se.pumfoilgame.application;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.model.QueueItem;
import se.pumfoilgame.domain.port.QueueRepository;

import java.util.List;
import java.util.Optional;

/**
 * Application Service för kö-hantering (use cases).
 *
 * <p>Detta är en Application Service enligt Hexagonal Architecture som
 * orchestrerar use cases för kön.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>Hämta hela kön (sorterad FIFO)</li>
 *   <li>Ta bort item från kö</li>
 *   <li>Hantera transaktioner</li>
 * </ul>
 *
 * <p><strong>Use Cases:</strong></p>
 * <ul>
 *   <li>UC-QF1: Find all queue items (FIFO)</li>
 *   <li>UC-QD1: Delete queue item by timestamp</li>
 * </ul>
 */
@ApplicationScoped
public class QueueApplicationService {

    private final QueueRepository queueRepository;

    @Inject
    public QueueApplicationService(QueueRepository queueRepository) {
        this.queueRepository = queueRepository;
    }

    /**
     * UC-QF1: Find all queue items.
     *
     * <p>Returnerar kön sorterad efter timestamp (FIFO).</p>
     *
     * @return lista med queue items i FIFO-ordning
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public List<QueueItem> findAll() {
        return queueRepository.findAll();
    }

    /**
     * UC-QF2: Find first queue item.
     *
     * <p>Returnerar första (äldsta) item i kön.</p>
     *
     * @return Optional med första item om kön inte är tom
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public Optional<QueueItem> findFirst() {
        return queueRepository.findFirst();
    }

    /**
     * UC-QD1: Delete queue item.
     *
     * <p>Tar bort ett specifikt item från kön via timestamp.</p>
     *
     * @param timestamp timestamp för item att ta bort
     * @throws IllegalArgumentException om timestamp är negativ
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public void delete(long timestamp) {
        queueRepository.delete(timestamp);
    }

    /**
     * Kontrollerar om kön är tom.
     *
     * @return true om kön är tom
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public boolean isEmpty() {
        return queueRepository.isEmpty();
    }

    /**
     * Räknar antal items i kön.
     *
     * @return antal items
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public long count() {
        return queueRepository.count();
    }
}
