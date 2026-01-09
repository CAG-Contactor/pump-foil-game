package se.pumfoilgame.infrastructure.persistence.repository;

import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.model.LeaderboardEntry;
import se.pumfoilgame.domain.port.LeaderboardRepository;
import se.pumfoilgame.infrastructure.persistence.entity.LeaderboardEntryEntity;
import se.pumfoilgame.infrastructure.persistence.mapper.LeaderboardEntryMapper;

import java.util.List;
import java.util.Optional;

/**
 * MongoDB implementation av LeaderboardRepository med Panache.
 *
 * <p>Detta är en adapter i infrastructure-lagret som implementerar
 * repository-porten från domain-lagret.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>CRUD operations för leaderboard entries</li>
 *   <li>Queries sorterade på endTime (bäst först)</li>
 *   <li>Top-N queries</li>
 *   <li>Mapping mellan domain och entity</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>ApplicationScoped för singleton lifecycle</li>
 *   <li>Använder composition för Panache operations</li>
 *   <li>ContestantEmail är unique business identifier (ska ha unique index)</li>
 *   <li>Index på endTime för sorteringsperformance</li>
 * </ul>
 */
@ApplicationScoped
public class MongoLeaderboardRepository implements LeaderboardRepository {

    /**
     * Inre Panache repository class för att undvika method name collision.
     */
    @ApplicationScoped
    public static class LeaderboardEntryEntityRepository implements PanacheMongoRepository<LeaderboardEntryEntity> {
    }

    @Inject
    LeaderboardEntryEntityRepository repository;

    /**
     * Hämta alla leaderboard entries sorterade på endTime (bäst först).
     *
     * @return lista med entries i rangordning
     */
    @Override
    public List<LeaderboardEntry> findAllSortedByEndTime() {
        return repository.listAll(Sort.by("endTime", Sort.Direction.Ascending)).stream()
            .map(LeaderboardEntryMapper::toDomain)
            .toList();
    }

    /**
     * Hitta leaderboard entry via contestant email.
     *
     * @param email contestant email att söka efter
     * @return Optional med entry om found, annars empty
     * @throws IllegalArgumentException om email är null eller blank
     */
    @Override
    public Optional<LeaderboardEntry> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        return repository.find("contestantEmail", email.trim())
            .firstResultOptional()
            .map(LeaderboardEntryMapper::toDomain);
    }

    /**
     * Hämta top N entries sorterade på endTime.
     *
     * @param limit antal entries att hämta
     * @return lista med top N entries
     * @throws IllegalArgumentException om limit är negativ eller noll
     */
    @Override
    public List<LeaderboardEntry> findTopN(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive");
        }
        return repository.find("", Sort.by("endTime", Sort.Direction.Ascending))
            .page(0, limit)
            .list()
            .stream()
            .map(LeaderboardEntryMapper::toDomain)
            .toList();
    }

    /**
     * Spara eller uppdatera leaderboard entry.
     *
     * <p>Om entry med samma contestant email redan finns, uppdateras resultat.
     * Annars skapas ny entry.</p>
     *
     * @param entry entry att spara
     * @return sparad entry
     * @throws IllegalArgumentException om entry är null
     */
    @Override
    public LeaderboardEntry save(LeaderboardEntry entry) {
        if (entry == null) {
            throw new IllegalArgumentException("LeaderboardEntry cannot be null");
        }

        // Hitta existing entity
        Optional<LeaderboardEntryEntity> existing =
            repository.find("contestantEmail", entry.getContestant().getEmail()).firstResultOptional();

        LeaderboardEntryEntity entity;
        if (existing.isPresent()) {
            // Uppdatera existing
            entity = existing.get();
            entity.contestantName = entry.getContestant().getName();
            entity.splitTime = entry.getResult().splitTime();
            entity.endTime = entry.getResult().endTime();
            repository.update(entity);
        } else {
            // Skapa ny
            entity = LeaderboardEntryMapper.toEntity(entry);
            repository.persist(entity);
        }

        return LeaderboardEntryMapper.toDomain(entity);
    }

    /**
     * Ta bort leaderboard entry via contestant email.
     *
     * @param email contestant email för entry att ta bort
     * @throws IllegalArgumentException om email är null eller blank
     */
    @Override
    public void delete(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        repository.delete("contestantEmail", email.trim());
    }

    /**
     * Ta bort alla leaderboard entries.
     */
    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    /**
     * Kolla om entry finns för contestant.
     *
     * @param email contestant email att kontrollera
     * @return true om entry finns, annars false
     * @throws IllegalArgumentException om email är null eller blank
     */
    @Override
    public boolean exists(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
        return repository.count("contestantEmail", email.trim()) > 0;
    }

    /**
     * Räkna antal entries i leaderboard.
     *
     * @return antal entries
     */
    @Override
    public long count() {
        return repository.count();
    }
}
