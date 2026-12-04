package es.com.kete1987.sportmonks.library;

import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import es.com.kete1987.sportmonks.library.football.model.match.LineUpData;
import es.com.kete1987.sportmonks.library.football.model.match.MatchDetail;
import es.com.kete1987.sportmonks.library.football.model.match.Trend;
import es.com.kete1987.sportmonks.library.football.util.LineUpType;
import es.com.kete1987.sportmonks.library.football.util.StatisticsType;
import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockResponse;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Includes {@code trends}, {@code predictedLineups} and the metadata helpers (issue #110), with real
 * responses saved on 2026-12-04:
 * <ul>
 *   <li>{@code partido_terminado_inc_trends.json}: Real Betis (485, home) - Rayo Vallecano (377),
 *       fixture 19732612, whole response (1,342 trend rows).</li>
 *   <li>{@code partido_proximo_inc_trends.json}: Racing - Deportivo, fixture 19732596, not started.</li>
 *   <li>{@code partido_proximo_inc_predictedLineups.json}: the same Racing (9818, home) - Deportivo
 *       (429) fixture, 22 predicted players.</li>
 *   <li>{@code partido_proximo_alineacion_prevista.json}: the real {@code predictedLineups},
 *       {@code metadata} and {@code participants} responses of that fixture, joined in one body.</li>
 *   <li>{@code partido_terminado_inc_metadata.json}: Betis - Rayo, lineup confirmed.</li>
 * </ul>
 */
class MatchDetailGrowthIncludesApiTest extends BaseApiTest {
    private static final long BETIS = 485L;
    private static final long RAYO = 377L;
    private static final long RACING = 9818L;
    private static final long DEPORTIVO = 429L;

    @Test
    void trends_areParsedWithEveryField() throws IOException, SportMonksException, InterruptedException {
        enqueue("partido_terminado_inc_trends.json");

        MatchDetail match = api.getMatchDetail("19732612", "trends");

        HttpUrl url = server.takeRequest().getRequestUrl();
        assertEquals("/fixtures/19732612", url.encodedPath());
        assertEquals("trends", url.queryParameter("include"));
        List<Trend> trends = match.getTrends();
        assertEquals(1342, trends.size());
        Trend first = trends.get(0);
        assertEquals(579970431L, first.getId());
        assertEquals(19732612L, first.getFixtureId());
        assertEquals(RAYO, first.getParticipantId());
        assertEquals(42L, first.getTypeId());
        assertEquals(7259078L, first.getPeriodId());
        assertEquals(12.0, first.getValue());
        assertEquals(93, first.getMinute());
        assertEquals(44, trends.stream().map(Trend::getTypeId).distinct().count());
        Trend extra = new Trend();
        assertThrows(UnsupportedOperationException.class, () -> trends.add(extra));
        // Other includes were not requested.
        assertNull(match.getPredictedLineups());
        assertNull(match.getMetadata());
    }

    @Test
    void trendSeries_isOrderedByMinuteAndKeepsTheLatestRowOfARepeatedMinute()
            throws IOException, SportMonksException {
        enqueue("partido_terminado_inc_trends.json");

        MatchDetail match = api.getMatchDetail("19732612", "trends");

        // Rayo's possession has 42 rows, two of them in minute 5 (37 then 25) and two in minute 7.
        List<Trend> rayo = match.getTrendSeries(RAYO, StatisticsType.BALL_POSSESSION);
        assertEquals(40, rayo.size());
        assertEquals(1, rayo.get(0).getMinute());
        assertEquals(33.0, rayo.get(0).getValue());
        assertEquals(93, rayo.get(rayo.size() - 1).getMinute());
        assertEquals(45.0, rayo.get(rayo.size() - 1).getValue());
        Trend minute5 = atMinute(rayo, 5);
        assertEquals(579893717L, minute5.getId());
        assertEquals(25.0, minute5.getValue());
        // In minute 7 the API sends the newest row first: the highest id wins, not the last position.
        assertEquals(37.0, atMinute(rayo, 7).getValue());
        assertEquals(579895208L, atMinute(rayo, 7).getId());

        List<Trend> betis = match.getTrendSeries(BETIS, StatisticsType.BALL_POSSESSION);
        assertEquals(41, betis.size());
        assertEquals(0, betis.get(0).getMinute());
        assertEquals(75.0, atMinute(betis, 5).getValue());
        assertEquals(63.0, atMinute(betis, 7).getValue());
        assertEquals(49.0, atMinute(betis, 45).getValue());

        for (List<Trend> series : List.of(rayo, betis)) {
            for (int i = 1; i < series.size(); i++) {
                assertTrue(series.get(i - 1).getMinute() < series.get(i).getMinute(),
                        "Minutes must be strictly increasing: " + series.get(i - 1).getMinute()
                                + " then " + series.get(i).getMinute());
            }
            assertTrue(series.stream().allMatch(t -> t.getTypeId() == StatisticsType.BALL_POSSESSION));
        }
        Trend extra = new Trend();
        assertThrows(UnsupportedOperationException.class, () -> rayo.add(extra));

        List<Trend> betisShots = match.getTrendSeries(BETIS, StatisticsType.SHOTS_TOTAL);
        assertEquals(10, betisShots.size());
        assertEquals(13.0, atMinute(betisShots, 51).getValue());
        assertTrue(match.getTrendSeries(RACING, StatisticsType.BALL_POSSESSION).isEmpty());
    }

    @Test
    void trends_decimalValueAndMissingFieldsDoNotBreakTheSeries() throws IOException, SportMonksException {
        // Built from the first real row: the sample has no decimal values, which the API documents for
        // percentages; it also adds rows without minute or id.
        server.enqueue(new MockResponse().setBody("{\"data\":{\"id\":19732612,\"trends\":["
                + "{\"id\":579970431,\"fixture_id\":19732612,\"participant_id\":377,\"type_id\":45,"
                + "\"period_id\":7259078,\"value\":45.5,\"minute\":93},"
                + "{\"id\":579970432,\"fixture_id\":19732612,\"participant_id\":377,\"type_id\":45,"
                + "\"period_id\":7259078,\"value\":46,\"minute\":null},"
                + "{\"id\":null,\"fixture_id\":19732612,\"participant_id\":377,\"type_id\":45,"
                + "\"period_id\":7259078,\"value\":47,\"minute\":93},"
                + "null,"
                + "{\"participant_id\":null,\"type_id\":45,\"minute\":1}]}}"));

        MatchDetail match = api.getMatchDetail("19732612", "trends");

        assertEquals(5, match.getTrends().size());
        List<Trend> series = match.getTrendSeries(RAYO, StatisticsType.BALL_POSSESSION);
        assertEquals(1, series.size());
        assertEquals(45.5, series.get(0).getValue());
    }

    @Test
    void trends_notStartedFixtureReturnsAnEmptyList() throws IOException, SportMonksException {
        enqueue("partido_proximo_inc_trends.json");

        MatchDetail match = api.getMatchDetail("19732596", "trends");

        assertNotNull(match.getTrends());
        assertTrue(match.getTrends().isEmpty());
        assertTrue(match.getTrendSeries(RACING, StatisticsType.BALL_POSSESSION).isEmpty());
    }

    @Test
    void predictedLineups_reuseLineUpData() throws IOException, SportMonksException, InterruptedException {
        enqueue("partido_proximo_inc_predictedLineups.json");

        MatchDetail match = api.getMatchDetail("19732596", "predictedLineups");

        assertEquals("predictedLineups", server.takeRequest().getRequestUrl().queryParameter("include"));
        List<LineUpData> predicted = match.getPredictedLineups();
        assertEquals(22, predicted.size());
        assertTrue(predicted.stream().allMatch(p -> p.getTypeId() == LineUpType.PREDICTED));
        LineUpData keeper = predicted.get(0);
        assertEquals(470136L, keeper.getId());
        assertEquals(1L, keeper.getSportId());
        assertEquals(19732596L, keeper.getFixtureId());
        assertEquals(25922183L, keeper.getPlayerId());
        assertEquals(RACING, keeper.getTeamId());
        assertEquals("1:1", keeper.getFormationField());
        assertEquals(24L, keeper.getPositionId());
        assertEquals(24L, keeper.getDetailedPositionId());
        assertEquals(1L, keeper.getFormationPosition());
        assertEquals("Julen Agirrezabala", keeper.getPlayerName());
        assertEquals(13L, keeper.getJerseyNumber());
        LineUpData extra = new LineUpData();
        assertThrows(UnsupportedOperationException.class, () -> predicted.add(extra));

        List<LineUpData> racing = match.getPredictedLineupByTeamId(RACING);
        List<LineUpData> deportivo = match.getPredictedLineupByTeamId(DEPORTIVO);
        assertEquals(11, racing.size());
        assertEquals(11, deportivo.size());
        assertEquals(keeper, racing.get(0));
        assertTrue(deportivo.stream().allMatch(p -> p.getTeamId() == DEPORTIVO));
        assertTrue(match.getPredictedLineupByTeamId(BETIS).isEmpty());
        // The official lineups were not requested and the predicted rows never go there.
        assertNull(match.getLineups());
        assertTrue(match.getLineupLocalTeam().isEmpty());
        assertNull(match.getTrends());
    }

    @Test
    void predictedLineups_absentIncludeIsNullAndHelpersAreEmpty() throws IOException, SportMonksException {
        enqueue("partido_terminado_inc_trends.json");

        MatchDetail match = api.getMatchDetail("19732612", "trends");

        assertNull(match.getPredictedLineups());
        assertTrue(match.getPredictedLineupByTeamId(BETIS).isEmpty());
    }

    @Test
    void metadata_upcomingFixtureIsNotConfirmedAndHasPredictedFormations() throws IOException, SportMonksException {
        enqueue("partido_proximo_alineacion_prevista.json");

        MatchDetail match = api.getMatchDetail("19732596", "predictedLineups", "metadata", "participants");

        assertEquals(Boolean.FALSE, match.isLineupConfirmed());
        assertEquals("4-2-3-1", match.getMetadataHomeFormation());
        assertEquals("4-4-2", match.getMetadataAwayFormation());
        assertEquals("4-2-3-1", match.getMetadataFormationByTeamId(RACING));
        assertEquals("4-4-2", match.getMetadataFormationByTeamId(DEPORTIVO));
        assertNull(match.getMetadataFormationByTeamId(BETIS));
        assertEquals(List.of(RACING, DEPORTIVO), match.getPredictedLineups().stream()
                .map(LineUpData::getTeamId).distinct().collect(Collectors.toList()));
    }

    @Test
    void metadata_finishedFixtureIsConfirmed() throws IOException, SportMonksException {
        enqueue("partido_terminado_inc_metadata.json");

        MatchDetail match = api.getMatchDetail("19732612", "metadata");

        assertEquals(Boolean.TRUE, match.isLineupConfirmed());
        assertEquals("4-2-3-1", match.getMetadataHomeFormation());
        assertEquals("4-2-3-1", match.getMetadataAwayFormation());
        // Without participants the team cannot be resolved: null, never an exception.
        assertNull(match.getMetadataFormationByTeamId(BETIS));
    }

    @Test
    void metadata_helpersReturnNullWhenAbsentOrMalformed() throws IOException, SportMonksException {
        enqueue("partido_terminado_inc_trends.json");
        server.enqueue(new MockResponse().setBody("{\"data\":{\"id\":1,\"metadata\":["
                + "{\"id\":1,\"type_id\":572,\"value_type\":\"object\",\"values\":{\"confirmed\":\"yes\"}},"
                + "{\"id\":2,\"type_id\":159,\"value_type\":\"object\",\"values\":{\"home\":null}}]}}"));
        server.enqueue(new MockResponse().setBody("{\"data\":{\"id\":1,\"metadata\":["
                + "{\"id\":1,\"type_id\":572,\"value_type\":\"string\",\"values\":\"confirmed\"},"
                + "{\"id\":2,\"type_id\":159,\"value_type\":\"string\",\"values\":\"4-4-2\"}]}}"));

        MatchDetail withoutMetadata = api.getMatchDetail("19732612", "trends");
        MatchDetail malformed = api.getMatchDetail("1", "metadata");
        MatchDetail primitives = api.getMatchDetail("1", "metadata");

        for (MatchDetail match : List.of(withoutMetadata, malformed, primitives)) {
            assertNull(match.isLineupConfirmed());
            assertNull(match.getMetadataHomeFormation());
            assertNull(match.getMetadataAwayFormation());
            assertNull(match.getMetadataFormationByTeamId(BETIS));
        }
    }

    private static Trend atMinute(List<Trend> series, int minute) {
        return series.stream().filter(t -> t.getMinute() == minute).findFirst()
                .orElseThrow(() -> new AssertionError("No value at minute " + minute));
    }
}
