package se.pumfoilgame.api.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import se.pumfoilgame.api.mapper.DTOMapper;
import se.pumfoilgame.application.QueueApplicationService;
import se.pumfoilgame.domain.model.QueueItem;
import se.pumfoilgame.dto.QueueItemDTO;

import java.util.List;

/**
 * REST Resource för Queue management.
 *
 * <p>Exponerar endpoints för att hantera kön enligt Go-backendets API.</p>
 *
 * <p><strong>Endpoints:</strong></p>
 * <ul>
 *   <li>GET /queue - Hämta hela kön (FIFO-sorterad)</li>
 *   <li>DELETE /queue/{timestamp} - Ta bort item från kö</li>
 * </ul>
 */
@Path("/queue")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class QueueResource {

    @Inject
    QueueApplicationService queueService;

    /**
     * GET /queue
     *
     * <p>Hämtar hela kön sorterad efter timestamp (FIFO).</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Returnerar alltid 200 OK, även om kön är tom</li>
     *   <li>Tom kö returnerar tom array []</li>
     * </ul>
     *
     * @return lista med queue items i FIFO-ordning
     */
    @GET
    public Response getQueue() {
        List<QueueItem> queueItems = queueService.findAll();

        List<QueueItemDTO> dtos = queueItems.stream()
            .map(DTOMapper::toDTO)
            .toList();

        return Response.ok(dtos).build();
    }

    /**
     * DELETE /queue/{timestamp}
     *
     * <p>Tar bort ett specifikt item från kön via timestamp.</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Returnerar 200 OK om item fanns och togs bort</li>
     *   <li>Returnerar 404 Not Found om timestamp inte finns</li>
     * </ul>
     *
     * @param timestamp timestamp för item att ta bort
     * @return 200 OK om success, 404 om inte hittat
     */
    @DELETE
    @Path("/{timestamp}")
    public Response deleteQueueItem(@PathParam("timestamp") long timestamp) {
        // Kontrollera om item finns först
        var existing = queueService.findAll().stream()
            .filter(item -> item.getTimestamp() == timestamp)
            .findFirst();

        if (existing.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        queueService.delete(timestamp);
        return Response.ok().build();
    }
}
