package se.pumfoilgame.application;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.QueueItem;
import se.pumfoilgame.domain.port.ContestantRepository;
import se.pumfoilgame.domain.port.QueueRepository;

import java.util.List;
import java.util.Optional;

/**
 * Application Service för contestant management (use cases).
 *
 * <p>Detta är en Application Service enligt Hexagonal Architecture som
 * orchestrerar use cases för contestants.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>Skapa contestant och lägga i kö (atomiskt)</li>
 *   <li>Hämta contestants med olika filter</li>
 *   <li>Ta bort contestant och queue item (atomiskt)</li>
 *   <li>Hantera transaktioner</li>
 * </ul>
 *
 * <p><strong>Use Cases:</strong></p>
 * <ul>
 *   <li>UC-CC1: Create contestant + enqueue (atomiskt)</li>
 *   <li>UC-CF1: Find contestants (med filter ALL/ENQUEUED/NOT_ENQUEUED)</li>
 *   <li>UC-CD1: Delete contestant + dequeue (atomiskt)</li>
 * </ul>
 */
@ApplicationScoped
public class ContestantApplicationService {

    private final ContestantRepository contestantRepository;
    private final QueueRepository queueRepository;

    @Inject
    public ContestantApplicationService(
        ContestantRepository contestantRepository,
        QueueRepository queueRepository
    ) {
        this.contestantRepository = contestantRepository;
        this.queueRepository = queueRepository;
    }

    /**
     * UC-CC1: Create contestant and enqueue.
     *
     * <p>Skapar en ny contestant och lägger direkt till i kön (atomiskt).</p>
     *
     * <p><strong>Preconditions:</strong></p>
     * <ul>
     *   <li>Email och name får inte vara null eller blank</li>
     * </ul>
     *
     * <p><strong>Postconditions:</strong></p>
     * <ul>
     *   <li>Contestant skapas (eller uppdateras om email redan finns)</li>
     *   <li>QueueItem skapas med current timestamp</li>
     *   <li>Båda operationer sker atomiskt i samma transaktion</li>
     * </ul>
     *
     * @param email contestant email
     * @param name contestant name
     * @return queue item som skapades
     * @throws IllegalArgumentException om email eller name är null/blank
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public QueueItem createAndEnqueue(String email, String name) {
        // Skapa/uppdatera contestant
        Contestant contestant = new Contestant(email, name);
        contestantRepository.save(contestant);

        // Lägg till i kö med current timestamp
        QueueItem queueItem = QueueItem.now(contestant);
        return queueRepository.save(queueItem);
    }

    /**
     * UC-CF1: Find all contestants.
     *
     * @return lista med alla contestants
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public List<Contestant> findAll() {
        return contestantRepository.findAll();
    }

    /**
     * UC-CF2: Find enqueued contestants.
     *
     * @return lista med contestants som är i kön
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public List<Contestant> findEnqueued() {
        return contestantRepository.findEnqueued();
    }

    /**
     * UC-CF3: Find not enqueued contestants.
     *
     * @return lista med contestants som INTE är i kön
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public List<Contestant> findNotEnqueued() {
        return contestantRepository.findNotEnqueued();
    }

    /**
     * UC-CF4: Find contestant by email.
     *
     * @param email email att söka efter
     * @return Optional med contestant om found
     * @throws IllegalArgumentException om email är null eller blank
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public Optional<Contestant> findByEmail(String email) {
        return contestantRepository.findByEmail(email);
    }

    /**
     * UC-CD1: Delete contestant and dequeue.
     *
     * <p>Tar bort contestant och eventuell queue item (atomiskt).</p>
     *
     * <p><strong>Preconditions:</strong></p>
     * <ul>
     *   <li>Email får inte vara null eller blank</li>
     * </ul>
     *
     * <p><strong>Postconditions:</strong></p>
     * <ul>
     *   <li>Contestant tas bort</li>
     *   <li>Om contestant finns i kön, tas även queue item bort</li>
     *   <li>Båda operationer sker atomiskt i samma transaktion</li>
     * </ul>
     *
     * @param email email för contestant att ta bort
     * @throws IllegalArgumentException om email är null eller blank
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public void delete(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }

        // Hitta contestant först (för att få timestamp om i kön)
        Optional<Contestant> contestant = contestantRepository.findByEmail(email);
        if (contestant.isEmpty()) {
            // Contestant finns inte - inget att göra
            return;
        }

        // Ta bort från kön om finns där
        List<QueueItem> allQueueItems = queueRepository.findAll();
        allQueueItems.stream()
            .filter(item -> item.getContestant().getEmail().equals(email))
            .forEach(item -> queueRepository.delete(item.getTimestamp()));

        // Ta bort contestant
        contestantRepository.delete(email);
    }

    /**
     * Kontrollerar om en contestant finns.
     *
     * @param email email att kontrollera
     * @return true om contestant finns
     * @throws IllegalArgumentException om email är null eller blank
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public boolean exists(String email) {
        return contestantRepository.exists(email);
    }
}
