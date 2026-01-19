package se.pumfoilgame.api.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import se.pumfoilgame.api.mapper.DTOMapper;
import se.pumfoilgame.application.ContestantApplicationService;
import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.QueueItem;
import se.pumfoilgame.dto.ContestantDTO;
import se.pumfoilgame.dto.QueueItemDTO;

import java.util.List;

/**
 * REST Resource för Contestant management.
 *
 * <p>Exponerar endpoints för att hantera contestants enligt Go-backendets API.</p>
 *
 * <p><strong>Endpoints:</strong></p>
 * <ul>
 *   <li>GET /contestants?filter={ALL|ENQUEUED|NOT_ENQUEUED} - Hämta contestants</li>
 *   <li>POST /contestants - Skapa contestant och lägg i kö</li>
 *   <li>DELETE /contestants/{email} - Ta bort contestant</li>
 * </ul>
 */
@Path("/contestants")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ContestantResource {

    @Inject
    ContestantApplicationService contestantService;

    /**
     * GET /contestants?filter={ALL|ENQUEUED|NOT_ENQUEUED}
     *
     * <p>Hämtar contestants baserat på filter.</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Om filter saknas eller är "ALL": returnera alla contestants</li>
     *   <li>Om filter är "ENQUEUED": returnera endast de i kön</li>
     *   <li>Om filter är "NOT_ENQUEUED": returnera endast de INTE i kön</li>
     *   <li>Om resultatet är tomt: returnera 400 Bad Request (Go-quirk)</li>
     * </ul>
     *
     * @param filter optional filter (ALL, ENQUEUED, NOT_ENQUEUED)
     * @return lista med contestants eller 400 om tom
     */
    @GET
    public Response getContestants(@QueryParam("filter") @DefaultValue("ALL") String filter) {
        List<Contestant> contestants = switch (filter.toUpperCase()) {
            case "ENQUEUED" -> contestantService.findEnqueued();
            case "NOT_ENQUEUED" -> contestantService.findNotEnqueued();
            default -> contestantService.findAll();
        };

        // Go-backend quirk: returnerar 400 när listan är tom
        if (contestants.isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }

        List<ContestantDTO> dtos = contestants.stream()
            .map(DTOMapper::toDTO)
            .toList();

        return Response.ok(dtos).build();
    }

    /**
     * POST /contestants
     *
     * <p>Skapar en ny contestant och lägger direkt till i kön.</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Returnerar QueueItemDTO (inte ContestantDTO)</li>
     *   <li>Både create och enqueue sker atomiskt</li>
     * </ul>
     *
     * @param dto contestant data
     * @return QueueItemDTO för den skapade queue item
     */
    @POST
    public Response createContestant(ContestantDTO dto) {
        if (dto == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }

        QueueItem queueItem = contestantService.createAndEnqueue(dto.email(), dto.name());
        QueueItemDTO responseDTO = DTOMapper.toDTO(queueItem);

        return Response.ok(responseDTO).build();
    }

    /**
     * DELETE /contestants/{email}
     *
     * <p>Tar bort en contestant och eventuell queue item.</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Returnerar 200 OK även om contestant inte finns</li>
     *   <li>Tar även bort från kön om contestant finns där</li>
     * </ul>
     *
     * @param email email för contestant att ta bort
     * @return 200 OK
     */
    @DELETE
    @Path("/{email}")
    public Response deleteContestant(@PathParam("email") String email) {
        if (email == null || email.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }

        contestantService.delete(email);
        return Response.ok().build();
    }
}
