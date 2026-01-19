package se.pumfoilgame.application;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import se.pumfoilgame.domain.model.LeaderboardEntry;
import se.pumfoilgame.domain.port.LeaderboardRepository;

import java.util.List;
import java.util.Optional;

/**
 * Application Service för ledartavla (use cases).
 *
 * <p>Detta är en Application Service enligt Hexagonal Architecture som
 * orchestrerar use cases för ledartavlan.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>Hämta hela ledartavlan (sorterad efter endTime)</li>
 *   <li>Hämta top N entries</li>
 *   <li>Hantera transaktioner</li>
 * </ul>
 *
 * <p><strong>Use Cases:</strong></p>
 * <ul>
 *   <li>UC-LF1: Find all leaderboard entries (sorterad)</li>
 *   <li>UC-LF2: Find top N entries</li>
 *   <li>UC-LF3: Find entry by email</li>
 * </ul>
 */
@ApplicationScoped
public class LeaderboardApplicationService {

    private final LeaderboardRepository leaderboardRepository;

    @Inject
    public LeaderboardApplicationService(LeaderboardRepository leaderboardRepository) {
        this.leaderboardRepository = leaderboardRepository;
    }

    /**
     * UC-LF1: Find all leaderboard entries.
     *
     * <p>Returnerar hela ledartavlan sorterad efter endTime (bäst först).</p>
     *
     * @return lista med entries sorterad efter endTime
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public List<LeaderboardEntry> findAll() {
        return leaderboardRepository.findAllSortedByEndTime();
    }

    /**
     * UC-LF2: Find top N leaderboard entries.
     *
     * <p>Returnerar de N bästa entries sorterad efter endTime.</p>
     *
     * @param limit antal entries att returnera
     * @return lista med top N entries
     * @throws IllegalArgumentException om limit är negativ eller noll
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public List<LeaderboardEntry> findTopN(int limit) {
        return leaderboardRepository.findTopN(limit);
    }

    /**
     * UC-LF3: Find entry by email.
     *
     * <p>Hämtar en specifik entry via contestant email.</p>
     *
     * @param email contestant email
     * @return Optional med entry om found
     * @throws IllegalArgumentException om email är null eller blank
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public Optional<LeaderboardEntry> findByEmail(String email) {
        return leaderboardRepository.findByEmail(email);
    }

    /**
     * Räknar antal entries på ledartavlan.
     *
     * @return antal entries
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public long count() {
        return leaderboardRepository.count();
    }

    /**
     * Kontrollerar om en contestant har en entry på ledartavlan.
     *
     * @param email contestant email
     * @return true om entry finns
     * @throws IllegalArgumentException om email är null eller blank
     */
    // @Transactional - Disabled: requires MongoDB replica set
    public boolean exists(String email) {
        return leaderboardRepository.exists(email);
    }
}
