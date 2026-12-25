package es.com.kete1987.sportmonks.library;

import com.google.gson.JsonElement;
import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import es.com.kete1987.sportmonks.library.football.model.season.SeasonData;
import es.com.kete1987.sportmonks.library.football.model.seasonsimulation.ProjectedRange;
import es.com.kete1987.sportmonks.library.football.model.seasonsimulation.SeasonSimulation;
import es.com.kete1987.sportmonks.library.football.model.seasonsimulation.SeasonSimulationTeam;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Season simulations (issue #118) against the real API, on the current La Liga season. They are in
 * beta on every plan until 2027-03-01; once the plan answers 403 the tests are skipped
 * (see {@link PlanAccess}).
 *
 * Skipped unless {@code SPORTMONKS_API_KEY} is set; run with {@code mvn test -Pintegration}.
 */
class SeasonSimulationIntegrationTest {
    private static final long LA_LIGA = 564L;
    private static final String WHAT = "season simulations";
    private static String key;
    private static SportMonksAPI api;
    private static long seasonId;

    @BeforeAll
    static void setUp() throws IOException, SportMonksException {
        key = System.getenv("SPORTMONKS_API_KEY");
        Assumptions.assumeTrue(key != null && !key.isEmpty(), "SPORTMONKS_API_KEY not set");
        api = new SportMonksAPI(key);
        SeasonData season = api.getLeagueById(LA_LIGA, "currentSeason").getCurrentseason();
        Assumptions.assumeTrue(season != null, "La Liga has no current season");
        seasonId = season.getId();
    }

    @Test
    void simulationIsFullyModelled() throws IOException, InterruptedException {
        JsonElement data = PlanAccess.rawOrSkip(WHAT, () -> JsonCoverage.fetchData(key,
                "football/season-simulations/seasons/" + seasonId + "?include=participants;season;league"));
        Assumptions.assumeTrue(data != null, "No simulation for season " + seasonId);

        List<String> missing = JsonCoverage.missing(data, SeasonSimulation.class);
        // JsonCoverage does not look inside maps
        JsonElement champion = data.getAsJsonObject().getAsJsonObject("points_by_position").get("1");
        missing.addAll(JsonCoverage.missing(champion, ProjectedRange.class));
        assertTrue(missing.isEmpty(), "SeasonSimulation does not model: " + missing);
    }

    @Test
    void latestSimulationAndTheSameDayMatch() throws IOException, SportMonksException {
        SeasonSimulation latest = PlanAccess.orSkip(WHAT, () -> api.getSeasonSimulation(seasonId));
        Assumptions.assumeTrue(latest != null, "No simulation for season " + seasonId);

        assertEquals(LA_LIGA, latest.getLeagueId());
        assertFalse(latest.getTeams().isEmpty());
        int positions = latest.getTeams().size();
        assertEquals(positions, latest.getPointsByPosition().size());
        for (SeasonSimulationTeam team : latest.getTeams()) {
            assertEquals(positions, team.getPositionProbabilities().size());
            assertEquals(1.0, team.getCumulativePositionProbabilities().get(positions), 0.0001);
            assertNotNull(team.getProjectedFinish().getMode());
            assertNotNull(team.getProjectedPoints().getExpected());
        }

        SeasonSimulation sameDay = api.getSeasonSimulationByDate(seasonId, latest.getSimulatedOn());
        assertEquals(latest.getSimulatedOn(), sameDay.getSimulatedOn());
    }

    @Test
    void beforeTheFirstSimulationThereIsNone() throws IOException, SportMonksException {
        assertNull(PlanAccess.orSkip(WHAT, () -> api.getSeasonSimulationByDate(seasonId, "2026-12-01")));
    }
}
