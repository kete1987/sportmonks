package es.com.kete1987.sportmonks.library;

import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import es.com.kete1987.sportmonks.library.football.model.seasonsimulation.ProjectedRange;
import es.com.kete1987.sportmonks.library.football.model.seasonsimulation.SeasonSimulation;
import es.com.kete1987.sportmonks.library.football.model.seasonsimulation.SeasonSimulationTeam;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Season simulations (issue #118), with real responses of La Liga 2026/2027 recorded on 2026-12-25
 * (only the {@code subscription} block was removed).
 */
class SeasonSimulationApiTest extends BaseApiTest {
    private static final long LA_LIGA = 27965L;
    private static final long BARCELONA = 83L;
    private static final double EXACT = 0.0;

    @Test
    void latestSimulation_isParsedWithItsIncludes() throws IOException, SportMonksException, InterruptedException {
        enqueue("season_simulation_laliga_27965.json");

        SeasonSimulation simulation = api.getSeasonSimulation(LA_LIGA, "participants", "season", "league");

        assertEquals("/season-simulations/seasons/27965?include=participants%3Bseason%3Bleague",
                server.takeRequest().getPath().replace(";", "%3B"));
        assertEquals(LA_LIGA, simulation.getSeasonId());
        assertEquals(564L, simulation.getLeagueId());
        assertEquals("2026-12-25", simulation.getSimulatedOn());
        assertEquals("2026-12-25 06:36:31", simulation.getPredictedAt());
        assertEquals("points, goal_difference, goals_for, team_id", simulation.getStandingsTiebreak());
        assertEquals(20, simulation.getTeams().size());
        assertEquals(20, simulation.getParticipants().size());
        assertEquals("FC Barcelona", simulation.getParticipants().get(0).getName());
        assertEquals("2026/2027", simulation.getSeason().getName());
        assertEquals("La Liga", simulation.getLeague().getName());
    }

    @Test
    void teamForecast_isKeyedByPosition() throws IOException, SportMonksException {
        enqueue("season_simulation_laliga_27965.json");

        SeasonSimulationTeam team = api.getSeasonSimulation(LA_LIGA).getTeams().get(0);

        assertEquals(BARCELONA, team.getTeamId());
        assertEquals(0.9558, team.getPositionProbabilities().get(1), EXACT);
        assertEquals(0.0, team.getPositionProbabilities().get(20), EXACT);
        assertEquals(0.9996, team.getCumulativePositionProbabilities().get(2), EXACT);
        assertRange(team.getProjectedFinish(), 1.0, 1.0, 1.04);
        assertEquals(1, team.getProjectedFinish().getMode());
        assertRange(team.getProjectedPoints(), 93.0, 107.0, 100.9);
        assertNull(team.getProjectedPoints().getMode());
        assertRange(team.getProjectedPointsPerGame(), 2.45, 2.82, 2.65);
    }

    @Test
    void positions_keepAscendingOrder() throws IOException, SportMonksException {
        enqueue("season_simulation_laliga_27965.json");
        List<Integer> positions = IntStream.rangeClosed(1, 20).boxed().collect(Collectors.toList());

        SeasonSimulation simulation = api.getSeasonSimulation(LA_LIGA);

        assertEquals(positions, new ArrayList<>(simulation.getPointsByPosition().keySet()));
        assertRange(simulation.getPointsByPosition().get(1), 94.0, 107.0, 101.0);
        for (SeasonSimulationTeam team : simulation.getTeams()) {
            assertEquals(positions, new ArrayList<>(team.getPositionProbabilities().keySet()));
            assertEquals(positions, new ArrayList<>(team.getCumulativePositionProbabilities().keySet()));
        }
    }

    @Test
    void maps_areUnmodifiable() throws IOException, SportMonksException {
        enqueue("season_simulation_laliga_27965.json");

        SeasonSimulation simulation = api.getSeasonSimulation(LA_LIGA);
        Map<Integer, ProjectedRange> points = simulation.getPointsByPosition();
        Map<Integer, Double> probabilities = simulation.getTeams().get(0).getPositionProbabilities();

        assertThrows(UnsupportedOperationException.class, points::clear);
        assertThrows(UnsupportedOperationException.class, probabilities::clear);
    }

    @Test
    void simulationByDate_withoutIncludes() throws IOException, SportMonksException, InterruptedException {
        enqueue("season_simulation_laliga_27965_by_date.json");

        SeasonSimulation simulation = api.getSeasonSimulationByDate(LA_LIGA, "2026-12-23");

        assertEquals("/season-simulations/seasons/27965/date/2026-12-23", server.takeRequest().getPath());
        assertEquals("2026-12-23", simulation.getSimulatedOn());
        assertEquals(20, simulation.getTeams().size());
        assertNull(simulation.getParticipants());
        assertNull(simulation.getSeason());
        assertNull(simulation.getLeague());
    }

    @Test
    void noSimulation_returnsNull() throws IOException, SportMonksException {
        enqueue("season_simulation_empty.json");
        enqueue("season_simulation_empty.json");

        assertNull(api.getSeasonSimulation(27897L));
        assertNull(api.getSeasonSimulationByDate(LA_LIGA, "2026-12-01"));
    }

    private static void assertRange(ProjectedRange range, double lower, double upper, double expected) {
        assertNotNull(range);
        assertEquals(lower, range.getLower(), EXACT);
        assertEquals(upper, range.getUpper(), EXACT);
        assertEquals(expected, range.getExpected(), EXACT);
    }
}
