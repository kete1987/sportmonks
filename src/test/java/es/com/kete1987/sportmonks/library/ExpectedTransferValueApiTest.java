package es.com.kete1987.sportmonks.library;

import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import es.com.kete1987.sportmonks.library.football.model.expectedtransfervalue.ExpectedTransferValue;
import es.com.kete1987.sportmonks.library.football.model.player.Player;
import es.com.kete1987.sportmonks.library.football.model.squad.SquadPlayer;
import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockResponse;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Expected Transfer Value (issue #119). The fixtures are the examples of the Sportmonks documentation,
 * not real responses: the test subscription has no access (403).
 */
class ExpectedTransferValueApiTest extends BaseApiTest {
    private static final long YAMAL = 37656179L;
    private static final String INCLUDE = "expectedTransferValue";

    @Test
    void allValues_withLimit_stopAtTheFirstPage() throws IOException, SportMonksException, InterruptedException {
        enqueue("expected_transfer_values.json");

        List<ExpectedTransferValue> values = api.getAllExpectedTransferValues(3, "player");

        HttpUrl url = server.takeRequest().getRequestUrl();
        assertNotNull(url);
        assertEquals("/expected-transfer-values", url.encodedPath());
        assertEquals("player", url.queryParameter("include"));
        assertEquals("3", url.queryParameter("per_page"));
        assertEquals(1, server.getRequestCount());
        assertEquals(3, values.size());

        ExpectedTransferValue first = values.get(0);
        assertEquals(154421L, first.getPlayerId());
        assertEquals("2026-12", first.getMonth());
        assertEquals("2026-12-19", first.getAsOfDate());
        assertEquals(85_400_000L, first.getLowValue());
        assertEquals(133_000_000L, first.getValue());
        assertEquals(190_000_000L, first.getHighValue());
        assertEquals("EUR", first.getCurrency());
        assertEquals(Boolean.FALSE, first.isCarriedForward());
        assertEquals("Erling Haaland", first.getPlayer().getDisplayName());
    }

    @Test
    void allValues_followTheCursor() throws IOException, SportMonksException, InterruptedException {
        enqueue("expected_transfer_values.json");
        enqueue("expected_transfer_values_player.json");

        List<ExpectedTransferValue> values = api.getAllExpectedTransferValues("player");

        assertEquals(8, values.size());
        server.takeRequest();
        HttpUrl second = server.takeRequest().getRequestUrl();
        assertNotNull(second);
        assertEquals("WzEsMjUs", second.queryParameter("cursor"));
        assertEquals("player", second.queryParameter("include"));
    }

    @Test
    void valuesByPlayer_areTheMonthlyHistory() throws IOException, SportMonksException, InterruptedException {
        enqueue("expected_transfer_values_player.json");

        List<ExpectedTransferValue> history = api.getExpectedTransferValuesByPlayer(YAMAL);

        HttpUrl url = server.takeRequest().getRequestUrl();
        assertNotNull(url);
        assertEquals("/expected-transfer-values/players/37656179", url.encodedPath());
        assertEquals(5, history.size());
        assertEquals("2026-12", history.get(0).getMonth());
        ExpectedTransferValue july = history.get(2);
        assertEquals(Boolean.TRUE, july.isCarriedForward());
        assertEquals("2026-04-22", july.getAsOfDate());
        assertNull(july.getPlayer());
    }

    @Test
    void playerWithoutValues_returnsAnEmptyList() throws IOException, SportMonksException {
        enqueue("expected_transfer_values_empty.json");

        assertTrue(api.getExpectedTransferValuesByPlayer(1L).isEmpty());
    }

    @Test
    void playerInclude_carriesTheCurrentValue() throws IOException, SportMonksException, InterruptedException {
        enqueue("player_expected_transfer_value.json");

        Player player = api.getPlayerById(96611L, INCLUDE);

        HttpUrl url = server.takeRequest().getRequestUrl();
        assertNotNull(url);
        assertEquals(INCLUDE, url.queryParameter("include"));
        assertNotNull(player.getExpectedTransferValue());
        assertEquals(98_700_000L, player.getExpectedTransferValue().getValue());
    }

    @Test
    void playerInclude_isNullWithoutAValue() throws IOException, SportMonksException {
        server.enqueue(new MockResponse().setBody("{\"data\":{\"id\":1,\"expectedtransfervalue\":null}}"));

        assertNull(api.getPlayerById(1L, INCLUDE).getExpectedTransferValue());
    }

    @Test
    void squadInclude_reachesThePlayer() throws IOException, SportMonksException {
        server.enqueue(new MockResponse().setBody("{\"data\":[{\"player_id\":96611,\"player\":{\"id\":96611,"
                + "\"expectedtransfervalue\":{\"player_id\":96611,\"value\":98700000}}}]}"));

        List<SquadPlayer> squad = api.getSquadByTeam(3468L, "player.expectedTransferValue");

        assertFalse(squad.isEmpty());
        assertEquals(98_700_000L, squad.get(0).getPlayer().getExpectedTransferValue().getValue());
    }
}
