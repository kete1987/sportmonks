package es.com.kete1987.sportmonks.library;

import com.google.gson.JsonElement;
import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import es.com.kete1987.sportmonks.library.core.model.type.Type;
import es.com.kete1987.sportmonks.library.football.model.match.LineUpData;
import es.com.kete1987.sportmonks.library.football.model.match.MatchDetail;
import es.com.kete1987.sportmonks.library.football.model.match.Trend;
import es.com.kete1987.sportmonks.library.football.util.LineUpType;
import es.com.kete1987.sportmonks.library.football.util.MetadataType;
import es.com.kete1987.sportmonks.library.football.util.StatisticsType;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Includes {@code trends} and {@code predictedLineups} and the metadata helpers (issue #110) against
 * the real API, on fixture 19732612 (Real Betis - Rayo Vallecano, 2026-11-28), which kept both
 * includes after the match. The tests of each include are skipped when the plan answers 403
 * (see {@link PlanAccess}).
 *
 * Skipped unless {@code SPORTMONKS_API_KEY} is set; run with {@code mvn test -Pintegration}.
 */
class GrowthIncludesIntegrationTest {
    private static final long FIXTURE = 19732612L;
    private static final long BETIS = 485L;
    private static final String TRENDS = "trends";
    private static final String PREDICTED_LINEUPS = "predictedLineups";
    private static String key;
    private static SportMonksAPI api;

    @BeforeAll
    static void setUp() {
        key = System.getenv("SPORTMONKS_API_KEY");
        Assumptions.assumeTrue(key != null && !key.isEmpty(), "SPORTMONKS_API_KEY not set");
        api = new SportMonksAPI(key);
    }

    private static void assertCovered(String include, String includes) throws IOException, InterruptedException {
        JsonElement data = PlanAccess.rawOrSkip(include,
                () -> JsonCoverage.fetchData(key, "football/fixtures/" + FIXTURE + "?include=" + includes));
        List<String> missing = JsonCoverage.missing(data, MatchDetail.class);
        assertTrue(missing.isEmpty(), "MatchDetail does not model: " + missing);
    }

    @Test
    void trendsIncludeIsFullyModelled() throws IOException, InterruptedException {
        assertCovered(TRENDS, TRENDS);
    }

    @Test
    void predictedLineupsIncludeIsFullyModelled() throws IOException, InterruptedException {
        assertCovered(PREDICTED_LINEUPS, PREDICTED_LINEUPS + ";metadata;participants");
    }

    @Test
    void trendsOfAFinishedFixture() throws IOException, SportMonksException {
        MatchDetail match = PlanAccess.orSkip(TRENDS, () -> api.getMatchDetail(String.valueOf(FIXTURE), TRENDS));

        List<Trend> trends = match.getTrends();
        assertNotNull(trends);
        assertFalse(trends.isEmpty());
        for (Trend trend : trends) {
            assertEquals(FIXTURE, trend.getFixtureId());
            assertNotNull(trend.getMinute());
            assertNotNull(trend.getTypeId());
            assertNotNull(trend.getValue());
        }
        long decimals = trends.stream().filter(t -> t.getValue() % 1 != 0).count();
        System.out.println(trends.size() + " trend rows, " + decimals + " with decimals");

        List<Trend> possession = match.getTrendSeries(BETIS, StatisticsType.BALL_POSSESSION);
        assertFalse(possession.isEmpty());
        for (int i = 1; i < possession.size(); i++) {
            assertTrue(possession.get(i - 1).getMinute() < possession.get(i).getMinute());
        }
    }

    @Test
    void predictedLineupsAndMetadataOfAFixture() throws IOException, SportMonksException {
        MatchDetail match = PlanAccess.orSkip(PREDICTED_LINEUPS, () -> api.getMatchDetail(String.valueOf(FIXTURE),
                PREDICTED_LINEUPS, "metadata", "participants"));

        List<LineUpData> predicted = match.getPredictedLineups();
        assertNotNull(predicted);
        Assumptions.assumeFalse(predicted.isEmpty(), "Sportmonks no longer keeps the predicted lineup of " + FIXTURE);
        assertTrue(predicted.stream().allMatch(p -> p.getTypeId() == LineUpType.PREDICTED));
        assertEquals(11, match.getPredictedLineupByTeamId(BETIS).size());

        assertEquals(Boolean.TRUE, match.isLineupConfirmed());
        assertNotNull(match.getMetadataHomeFormation());
        assertNotNull(match.getMetadataAwayFormation());
        assertEquals(match.getMetadataHomeFormation(), match.getMetadataFormationByTeamId(BETIS));
    }

    @Test
    void metadataTypeConstantsExistInTheTypeCatalogue() throws IOException, SportMonksException {
        Type formation = api.getTypeById(MetadataType.FORMATION);
        Type confirmed = api.getTypeById(MetadataType.LINEUP_CONFIRMED);
        Type predicted = api.getTypeById(LineUpType.PREDICTED);

        System.out.println("159 " + formation.getDeveloperName() + ", 572 " + confirmed.getDeveloperName()
                + ", 111384 " + predicted.getDeveloperName());
        assertEquals((long) MetadataType.FORMATION, formation.getId());
        assertEquals((long) MetadataType.LINEUP_CONFIRMED, confirmed.getId());
        assertEquals((long) LineUpType.PREDICTED, predicted.getId());
    }
}
