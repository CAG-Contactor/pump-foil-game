package se.pumfoilgame.infrastructure.persistence.repository;

import com.mongodb.client.MongoClient;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.port.ContestantRepository;
import se.pumfoilgame.infrastructure.persistence.entity.ContestantEntity;
import se.pumfoilgame.infrastructure.persistence.entity.QueueItemEntity;
import se.pumfoilgame.infrastructure.persistence.mapper.ContestantMapper;

import java.util.List;
import java.util.Optional;

/**
 * MongoDB implementation av ContestantRepository med Panache.
 *
 * <p>Detta är en adapter i infrastructure-lagret som implementerar
 * repository-porten från domain-lagret.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>CRUD operations för contestants</li>
 *   <li>Queries för enqueued/not-enqueued contestants</li>
 *   <li>Mapping mellan domain och entity</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>ApplicationScoped för singleton lifecycle</li>
 *   <li>Använder composition för Panache operations</li>
 *   <li>Email är unique business identifier (ska ha unique index)</li>
 * </ul>
 */
@ApplicationScoped
public class MongoContestantRepository implements ContestantRepository {

    /**
     * Inre Panache repository class för att undvika method name collision.
     */
    @ApplicationScoped
    public static class ContestantEntityRepository implements PanacheMongoRepository<ContestantEntity> {
    }

    @Inject
    ContestantEntityRepository repository;

    @Inject
    MongoClient mongoClient;

    @org.eclipse.microprofile.config.inject.ConfigProperty(name = "quarkus.mongodb.database")
    String databaseName;

    /**
     * Hämta alla contestants.
     *
     * @return lista med alla contestants
     */
    @Override
    public List<Contestant> findAll() {
        return repository.listAll().stream()
            .map(ContestantMapper::toDomain)
            .toList();
    }

    /**
     * Hämta alla contestants som är i kön.
     *
     * <p>Query implementeras genom att hitta alla emails i queue-collection
     * och sedan hämta motsvarande contestants.</p>
     *
     * @return lista med contestants som är i kön
     */
    @Override
    public List<Contestant> findEnqueued() {
        // Hämta alla emails från queue-collection
        List<String> enqueuedEmails = mongoClient
            .getDatabase(databaseName)
            .getCollection("queue", QueueItemEntity.class)
            .find()
            .into(new java.util.ArrayList<>())
            .stream()
            .map(item -> item.contestantEmail)
            .toList();

        if (enqueuedEmails.isEmpty()) {
            return List.of();
        }

        // Hämta contestants med dessa emails
        return repository.list("email in ?1", enqueuedEmails).stream()
            .map(ContestantMapper::toDomain)
            .toList();
    }

    /**
     * Hämta alla contestants som INTE är i kön.
     *
     * <p>Query implementeras genom att hitta alla emails i queue-collection
     * och sedan hämta contestants som INTE har dessa emails.</p>
     *
     * @return lista med contestants som inte är i kön
     */
    @Override
    public List<Contestant> findNotEnqueued() {
        // Hämta alla emails från queue-collection
        List<String> enqueuedEmails = mongoClient
            .getDatabase(databaseName)
            .getCollection("queue", QueueItemEntity.class)
            .find()
            .into(new java.util.ArrayList<>())
            .stream()
            .map(item -> item.contestantEmail)
            .toList();

        if (enqueuedEmails.isEmpty()) {
            return findAll();
        }

        // Hämta contestants som INTE har dessa emails
        return repository.list("email nin ?1", enqueuedEmails).stream()
            .map(ContestantMapper::toDomain)
            .toList();
    }

    /**
     * Hitta contestant via email.
     *
     * @param email email att söka efter
     * @return Optional med contestant om found, annars empty
     * @throws IllegalArgumentException om email är null eller blank
     */
    @Override
    public Optional<Contestant> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        return repository.find("email", email.trim())
            .firstResultOptional()
            .map(ContestantMapper::toDomain);
    }

    /**
     * Spara eller uppdatera contestant.
     *
     * <p>Om contestant med samma email redan finns, uppdateras namn.
     * Annars skapas ny contestant.</p>
     *
     * @param contestant contestant att spara
     * @return sparad contestant
     * @throws IllegalArgumentException om contestant är null
     */
    @Override
    public Contestant save(Contestant contestant) {
        if (contestant == null) {
            throw new IllegalArgumentException("Contestant cannot be null");
        }

        // Hitta existing entity
        Optional<ContestantEntity> existing = repository.find("email", contestant.getEmail()).firstResultOptional();

        ContestantEntity entity;
        if (existing.isPresent()) {
            // Uppdatera existing
            entity = existing.get();
            entity.name = contestant.getName();
            repository.update(entity);
        } else {
            // Skapa ny
            entity = ContestantMapper.toEntity(contestant);
            repository.persist(entity);
        }

        return ContestantMapper.toDomain(entity);
    }

    /**
     * Ta bort contestant via email.
     *
     * @param email email för contestant att ta bort
     * @throws IllegalArgumentException om email är null eller blank
     */
    @Override
    public void delete(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        repository.delete("email", email.trim());
    }

    /**
     * Kolla om contestant finns.
     *
     * @param email email att kontrollera
     * @return true om contestant finns, annars false
     * @throws IllegalArgumentException om email är null eller blank
     */
    @Override
    public boolean exists(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        return repository.count("email", email.trim()) > 0;
    }
}
