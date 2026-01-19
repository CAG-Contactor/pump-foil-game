package se.pumfoilgame.domain.port;

import se.pumfoilgame.domain.model.QueueItem;

import java.util.List;
import java.util.Optional;

/**
 * Repository port för QueueItem aggregate.
 *
 * <p>Detta är en port (interface) enligt Hexagonal Architecture som definierar
 * operationer för persistence av QueueItems (kön av väntande contestants).</p>
 *
 * <p><strong>Responsibilities:</strong></p>
 * <ul>
 *   <li>CRUD-operationer för QueueItems</li>
 *   <li>FIFO-ordning (sorterad efter timestamp)</li>
 *   <li>Lookup via timestamp (unique identifier)</li>
 * </ul>
 *
 * <p><strong>Business Rules:</strong></p>
 * <ul>
 *   <li>Kön är alltid sorterad efter timestamp (äldst först)</li>
 *   <li>Varje contestant kan bara finnas i kön en gång</li>
 *   <li>Timestamp är unik</li>
 * </ul>
 */
public interface QueueRepository {

    /**
     * Hämtar alla QueueItems sorterade efter timestamp (FIFO).
     *
     * <p>Returnerar alltid sorterad lista med äldsta item först (lägst timestamp).</p>
     *
     * @return lista av QueueItems i FIFO-ordning, tom lista om kön är tom
     */
    List<QueueItem> findAll();

    /**
     * Hämtar en QueueItem via timestamp.
     *
     * @param timestamp unique timestamp för QueueItem
     * @return Optional med QueueItem om hittad, annars Optional.empty()
     * @throws IllegalArgumentException om timestamp är negativ
     */
    Optional<QueueItem> findByTimestamp(long timestamp);

    /**
     * Hämtar första (äldsta) QueueItem i kön.
     *
     * <p>Detta är den QueueItem som har lägst timestamp och skulle
     * vara nästa att startas i ett spel.</p>
     *
     * @return Optional med första QueueItem om kön inte är tom, annars Optional.empty()
     */
    Optional<QueueItem> findFirst();

    /**
     * Sparar en QueueItem.
     *
     * <p><strong>Business Rule:</strong> Om en QueueItem med samma timestamp
     * redan finns, kastas exception (timestamps måste vara unika).</p>
     *
     * @param queueItem QueueItem att spara
     * @return den sparade QueueItem
     * @throws IllegalArgumentException om queueItem är null
     * @throws IllegalStateException om timestamp redan finns
     */
    QueueItem save(QueueItem queueItem);

    /**
     * Tar bort en QueueItem via timestamp.
     *
     * @param timestamp timestamp för QueueItem att ta bort
     * @throws IllegalArgumentException om timestamp är negativ
     */
    void delete(long timestamp);

    /**
     * Tar bort alla QueueItems (tömmer kön).
     *
     * <p>Används vid system-reset eller test-cleanup.</p>
     */
    void deleteAll();

    /**
     * Kontrollerar om kön är tom.
     *
     * @return true om inga QueueItems finns, annars false
     */
    boolean isEmpty();

    /**
     * Räknar antal QueueItems i kön.
     *
     * @return antal items i kön
     */
    long count();
}
