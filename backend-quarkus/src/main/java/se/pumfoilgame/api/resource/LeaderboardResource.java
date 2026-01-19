package se.pumfoilgame.api.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import se.pumfoilgame.api.mapper.DTOMapper;
import se.pumfoilgame.application.LeaderboardApplicationService;
import se.pumfoilgame.domain.model.LeaderboardEntry;
import se.pumfoilgame.dto.LeaderboardEntryDTO;

import java.util.List;

/**
 * REST Resource för Leaderboard.
 *
 * <p>Exponerar endpoints för att hämta ledartavlan enligt Go-backendets API.</p>
 *
 * <p><strong>Endpoints:</strong></p>
 * <ul>
 *   <li>GET /leaderboard?limit=N - Hämta ledartavla (hela eller top N)</li>
 * </ul>
 */
@Path("/leaderboard")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class LeaderboardResource {

    @Inject
    LeaderboardApplicationService leaderboardService;

    /**
     * GET /leaderboard?limit=N
     *
     * <p>Hämtar ledartavlan sorterad efter endTime (bäst först).</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Om limit saknas: returnera hela ledartavlan</li>
     *   <li>Om limit anges: returnera top N entries</li>
     *   <li>Returnerar alltid 200 OK, även om ledartavlan är tom</li>
     *   <li>Tom ledartavla returnerar tom array []</li>
     * </ul>
     *
     * @param limit optional antal entries att returnera
     * @return lista med leaderboard entries sorterad efter endTime
     */
    @GET
    public Response getLeaderboard(@QueryParam("limit") Integer limit) {
        List<LeaderboardEntry> entries;

        if (limit != null && limit > 0) {
            entries = leaderboardService.findTopN(limit);
        } else {
            entries = leaderboardService.findAll();
        }

        List<LeaderboardEntryDTO> dtos = entries.stream()
            .map(DTOMapper::toDTO)
            .toList();

        return Response.ok(dtos).build();
    }
}
