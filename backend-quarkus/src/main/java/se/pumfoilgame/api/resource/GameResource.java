package se.pumfoilgame.api.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import se.pumfoilgame.api.mapper.DTOMapper;
import se.pumfoilgame.application.GameApplicationService;
import se.pumfoilgame.application.LeaderboardApplicationService;
import se.pumfoilgame.domain.model.Contestant;
import se.pumfoilgame.domain.model.GameResult;
import se.pumfoilgame.domain.model.LeaderboardEntry;
import se.pumfoilgame.dto.ContestantDTO;
import se.pumfoilgame.dto.GameResultDTO;
import se.pumfoilgame.dto.LeaderboardEntryDTO;

import java.util.List;

/**
 * REST Resource för Game operations.
 *
 * <p>Exponerar endpoints för att hantera spelflödet enligt Go-backendets API.</p>
 *
 * <p><strong>Endpoints:</strong></p>
 * <ul>
 *   <li>POST /game-start - Starta nytt spel</li>
 *   <li>POST /game-finish - Avsluta pågående spel med resultat</li>
 *   <li>POST /game-abort - Avbryt pågående spel</li>
 * </ul>
 */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class GameResource {

    @Inject
    GameApplicationService gameService;

    @Inject
    LeaderboardApplicationService leaderboardService;

    /**
     * POST /game-start
     *
     * <p>Startar ett nytt spel genom att poppa första contestant från kön.</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Returnerar ContestantDTO för den som började spela</li>
     *   <li>400 Bad Request om kön är tom</li>
     *   <li>500 Internal Server Error om spel redan är aktivt</li>
     * </ul>
     *
     * @return ContestantDTO för contestant som började spela
     */
    @POST
    @Path("/game-start")
    public Response startGame() {
        try {
            Contestant contestant = gameService.startGame();
            ContestantDTO dto = DTOMapper.toDTO(contestant);
            return Response.ok(dto).build();
        } catch (IllegalStateException e) {

            // Kön är tom eller spel redan aktivt
            if (e.getMessage().contains("queue is empty")) {
                return Response.status(Response.Status.BAD_REQUEST)
                    .entity(e.getMessage())
                    .build();
            } else {
                return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(e.getMessage())
                    .build();
            }
        }
    }

    /**
     * POST /game-finish
     *
     * <p>Avslutar pågående spel med resultat och uppdaterar ledartavla.</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Accepterar GameResultDTO i request body</li>
     *   <li>Returnerar hela leaderboard som array</li>
     *   <li>500 Internal Server Error om inget spel är aktivt</li>
     * </ul>
     *
     * @param resultDTO spelresultatet
     * @return LeaderboardEntryDTO[] - hela leaderboard efter uppdatering
     */
    @POST
    @Path("/game-finish")
    public Response finishGame(GameResultDTO resultDTO) {
        if (resultDTO == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity("Game result cannot be null")
                .build();
        }

        try {
            // Hämta current contestant från game state
            Contestant currentContestant = gameService.getCurrentGameState()
                .currentContestant()
                .orElseThrow(() -> new IllegalStateException("No game in progress"));

            GameResult result = DTOMapper.toGameResult(resultDTO);
            gameService.finishGame(currentContestant, result);

            // Hämta och returnera uppdaterad leaderboard
            List<LeaderboardEntry> leaderboard = leaderboardService.findAll();
            List<LeaderboardEntryDTO> leaderboardDTOs = leaderboard.stream()
                .map(DTOMapper::toDTO)
                .toList();

            return Response.ok(leaderboardDTOs).build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(e.getMessage())
                .build();
        }
    }

    /**
     * POST /game-abort
     *
     * <p>Avbryter pågående spel utan resultat.</p>
     *
     * <p><strong>Go-backend behavior:</strong></p>
     * <ul>
     *   <li>Returnerar 200 OK om success</li>
     *   <li>500 Internal Server Error om inget spel är aktivt</li>
     * </ul>
     *
     * @return 200 OK om success
     */
    @POST
    @Path("/game-abort")
    public Response abortGame() {
        try {
            gameService.abortGame();
            return Response.ok().build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(e.getMessage())
                .build();
        }
    }
}
