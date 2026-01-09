package se.pumfoilgame.infrastructure.persistence.repository;

import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.model.QueueItem;
import se.pumfoilgame.domain.port.QueueRepository;
import se.pumfoilgame.infrastructure.persistence.entity.QueueItemEntity;
import se.pumfoilgame.infrastructure.persistence.mapper.QueueItemMapper;

import java.util.List;
import java.util.Optional;

/**
 * MongoDB implementation av QueueRepository med Panache.
 *
 * <p>Detta är en adapter i infrastructure-lagret som implementerar
 * repository-porten från domain-lagret.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>CRUD operations för queue items</li>
 *   <li>FIFO-ordning (sorterat på timestamp)</li>
 *   <li>Mapping mellan domain och entity</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>ApplicationScoped för singleton lifecycle</li>
 *   <li>Använder composition för Panache operations</li>
 *   <li>Timestamp är unique business identifier (ska ha unique index)</li>
 * </ul>
 */
@ApplicationScoped
public class MongoQueueRepository implements QueueRepository {

    /**
     * Inre Panache repository class för att undvika method name collision.
     */
    @ApplicationScoped
    public static class QueueItemEntityRepository implements PanacheMongoRepository<QueueItemEntity> {
    }

    @Inject
    QueueItemEntityRepository repository;

    /**
     * Hämta alla queue items sorterade på timestamp (FIFO).
     *
     * @return lista med queue items i kronologisk ordning
     */
    @Override
    public List<QueueItem> findAll() {
        return repository.listAll(Sort.by("timestamp", Sort.Direction.Ascending)).stream()
            .map(QueueItemMapper::toDomain)
            .toList();
    }

    /**
     * Hitta queue item via timestamp.
     *
     * @param timestamp timestamp att söka efter
     * @return Optional med queue item om found, annars empty
     * @throws IllegalArgumentException om timestamp är negativ
     */
    @Override
    public Optional<QueueItem> findByTimestamp(long timestamp) {
        if (timestamp < 0) {
            throw new IllegalArgumentException("Timestamp cannot be negative");
        }
        return repository.find("timestamp", timestamp)
            .firstResultOptional()
            .map(QueueItemMapper::toDomain);
    }

    /**
     * Hämta första queue item (äldsta timestamp).
     *
     * @return Optional med första item om kön inte är tom, annars empty
     */
    @Override
    public Optional<QueueItem> findFirst() {
        return repository.findAll(Sort.by("timestamp", Sort.Direction.Ascending))
            .firstResultOptional()
            .map(QueueItemMapper::toDomain);
    }

    /**
     * Spara queue item.
     *
     * <p>Timestamp måste vara unique - duplicates kastas exception.</p>
     *
     * @param queueItem item att spara
     * @return sparad queue item
     * @throws IllegalArgumentException om queueItem är null eller timestamp finns redan
     */
    @Override
    public QueueItem save(QueueItem queueItem) {
        if (queueItem == null) {
            throw new IllegalArgumentException("QueueItem cannot be null");
        }

        // Kontrollera att timestamp är unique
        if (repository.count("timestamp", queueItem.getTimestamp()) > 0) {
            throw new IllegalArgumentException(
                "QueueItem with timestamp " + queueItem.getTimestamp() + " already exists"
            );
        }

        QueueItemEntity entity = QueueItemMapper.toEntity(queueItem);
        repository.persist(entity);
        return QueueItemMapper.toDomain(entity);
    }

    /**
     * Ta bort queue item via timestamp.
     *
     * @param timestamp timestamp för item att ta bort
     * @throws IllegalArgumentException om timestamp är negativ
     */
    @Override
    public void delete(long timestamp) {
        if (timestamp < 0) {
            throw new IllegalArgumentException("Timestamp cannot be negative");
        }
        repository.delete("timestamp", timestamp);
    }

    /**
     * Ta bort alla queue items.
     */
    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    /**
     * Kolla om kön är tom.
     *
     * @return true om kön är tom, annars false
     */
    @Override
    public boolean isEmpty() {
        return repository.count() == 0;
    }

    /**
     * Räkna antal items i kön.
     *
     * @return antal items
     */
    @Override
    public long count() {
        return repository.count();
    }
}
