package se.pumfoilgame.domain.port;

import se.pumfoilgame.domain.model.Contestant;

import java.util.List;
import java.util.Optional;

/**
 * Repository port för Contestant aggregate.
 *
 * <p>Detta är en port (interface) enligt Hexagonal Architecture som definierar
 * operationer för persistence av Contestants. Implementationen finns i infrastructure-lagret.</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>CRUD-operationer för Contestants</li>
 *   <li>Filtering baserat på queue-status (enqueued/not enqueued)</li>
 *   <li>Lookup via email (unique identifier)</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 *   <li>Collection-like interface (Repository pattern)</li>
 *   <li>Returnerar domain objects (Contestant), inte entities</li>
 *   <li>Ingen dependency på infrastructure</li>
 * </ul>
 */
public interface ContestantRepository {

    /**
     * Hämtar alla contestants i systemet.
     *
     * @return lista av alla contestants, tom lista om inga finns
     */
    List<Contestant> findAll();

    /**
     * Hämtar alla contestants som finns i kön.
     *
     * <p>En contestant är "enqueued" om det finns en QueueItem för den.</p>
     *
     * @return lista av enqueued contestants, tom lista om inga finns
     */
    List<Contestant> findEnqueued();

    /**
     * Hämtar alla contestants som INTE finns i kön.
     *
     * <p>En contestant är "not enqueued" om det INTE finns en QueueItem för den.</p>
     *
     * @return lista av not enqueued contestants, tom lista om inga finns
     */
    List<Contestant> findNotEnqueued();

    /**
     * Hämtar en contestant via email.
     *
     * @param email contestant's email (unique identifier)
     * @return Optional med contestant om hittad, annars Optional.empty()
     * @throws IllegalArgumentException om email är null eller blank
     */
    Optional<Contestant> findByEmail(String email);

    /**
     * Sparar en contestant (insert eller update).
     *
     * <p>Om en contestant med samma email redan finns, uppdateras den.
     * Annars skapas en ny.</p>
     *
     * @param contestant contestant att spara
     * @return den sparade contestant
     * @throws IllegalArgumentException om contestant är null
     */
    Contestant save(Contestant contestant);

    /**
     * Tar bort en contestant via email.
     *
     * <p><strong>Business Rule:</strong> Denna operation tar endast bort
     * contestant-posten. Relaterade QueueItems måste hanteras separat
     * av use case-lagret.</p>
     *
     * @param email email för contestant att ta bort
     * @throws IllegalArgumentException om email är null eller blank
     */
    void delete(String email);

    /**
     * Kontrollerar om en contestant finns i systemet.
     *
     * @param email contestant's email
     * @return true om contestant finns, annars false
     * @throws IllegalArgumentException om email är null eller blank
     */
    boolean exists(String email);
}
