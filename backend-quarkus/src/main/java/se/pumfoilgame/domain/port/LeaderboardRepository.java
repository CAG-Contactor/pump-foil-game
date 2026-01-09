package se.pumfoilgame.domain.port;

import se.pumfoilgame.domain.model.LeaderboardEntry;

import java.util.List;
import java.util.Optional;

/**
 * Repository port för LeaderboardEntry aggregate.
 *
 * <p>Detta är en port (interface) enligt Hexagonal Architecture som definierar
 * operationer för persistence av LeaderboardEntries (ledartavlan).</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>CRUD-operationer för LeaderboardEntries</li>
 *   <li>Sortering efter endTime (bästa resultat först)</li>
 *   <li>Lookup via contestant email (unique identifier)</li>
 * </ul>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>Ledartavlan sorteras alltid efter endTime (lägst först = bäst)</li>
 *   <li>Varje contestant kan bara ha en post på ledartavlan</li>
 *   <li>Ledartavlan innehåller alltid bästa resultatet för varje contestant</li>
 * </ul>
 */
public interface LeaderboardRepository {

    /**
     * Hämtar alla LeaderboardEntries sorterade efter endTime (bäst först).
     *
     * <p>Returnerar alltid sorterad lista med bästa (lägsta) tiden först.</p>
     *
     * @return lista av LeaderboardEntries sorterad efter endTime, tom lista om inga finns
     */
    List<LeaderboardEntry> findAllSortedByEndTime();

    /**
     * Hämtar en LeaderboardEntry via contestant email.
     *
     * @param email contestant's email (unique identifier)
     * @return Optional med LeaderboardEntry om hittad, annars Optional.empty()
     * @throws IllegalArgumentException om email är null eller blank
     */
    Optional<LeaderboardEntry> findByEmail(String email);

    /**
     * Hämtar top N entries från ledartavlan.
     *
     * <p>Returnerar de N bästa (snabbaste) resultaten.</p>
     *
     * @param limit antal entries att returnera
     * @return lista av top N entries, sorterad efter endTime
     * @throws IllegalArgumentException om limit är negativ eller noll
     */
    List<LeaderboardEntry> findTopN(int limit);

    /**
     * Sparar en LeaderboardEntry (insert eller update).
     *
     * <p>Om en entry för samma contestant redan finns, uppdateras den.
     * Annars skapas en ny.</p>
     *
     * <p><strong>Business Rule:</strong> Denna metod sparar direkt utan att
     * kontrollera om resultatet är bättre. Det är use case-lagrets ansvar
     * att endast anropa save() för bättre resultat.</p>
     *
     * @param entry LeaderboardEntry att spara
     * @return den sparade LeaderboardEntry
     * @throws IllegalArgumentException om entry är null
     */
    LeaderboardEntry save(LeaderboardEntry entry);

    /**
     * Tar bort en LeaderboardEntry via contestant email.
     *
     * <p><strong>Note:</strong> Denna operation används sällan i produktionskod.
     * Primärt för test-cleanup.</p>
     *
     * @param email email för contestant vars entry ska tas bort
     * @throws IllegalArgumentException om email är null eller blank
     */
    void delete(String email);

    /**
     * Tar bort alla LeaderboardEntries (tömmer ledartavlan).
     *
     * <p>Används vid system-reset eller test-cleanup.</p>
     */
    void deleteAll();

    /**
     * Kontrollerar om en contestant har en post på ledartavlan.
     *
     * @param email contestant's email
     * @return true om contestant har en entry, annars false
     * @throws IllegalArgumentException om email är null eller blank
     */
    boolean exists(String email);

    /**
     * Räknar antal entries på ledartavlan.
     *
     * @return antal entries
     */
    long count();
}
