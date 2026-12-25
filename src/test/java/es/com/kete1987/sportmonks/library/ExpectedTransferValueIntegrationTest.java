package es.com.kete1987.sportmonks.library;

import com.google.gson.JsonElement;
import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import es.com.kete1987.sportmonks.library.football.model.expectedtransfervalue.ExpectedTransferValue;
import es.com.kete1987.sportmonks.library.football.model.player.Player;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Expected Transfer Value (issue #119) against the real API. It is a paid add-on: while the plan
 * answers 403 every test is skipped (see {@link PlanAccess}), and they start validating the model the
 * day the subscription has access.
 *
 * Skipped unless {@code SPORTMONKS_API_KEY} is set; run with {@code mvn test -Pintegration}.
 */
class ExpectedTransferValueIntegrationTest {
    private static final long YAMAL = 37656179L;
    private static final String WHAT = "expected transfer values";
    private static String key;
    private static SportMonksAPI api;

    @BeforeAll
    static void setUp() {
        key = System.getenv("SPORTMONKS_API_KEY");
        Assumptions.assumeTrue(key != null && !key.isEmpty(), "SPORTMONKS_API_KEY not set");
        api = new SportMonksAPI(key);
    }

    private static void assertCovered(String path, Class<?> model) throws IOException, InterruptedException {
        JsonElement data = PlanAccess.rawOrSkip(WHAT, () -> JsonCoverage.fetchData(key, path));
        List<String> missing = JsonCoverage.missing(data, model);
        assertTrue(missing.isEmpty(), model.getSimpleName() + " does not model: " + missing);
    }

    @Test
    void valuesAreFullyModelled() throws IOException, InterruptedException {
        assertCovered("football/expected-transfer-values?per_page=5&include=player", ExpectedTransferValue.class);
    }

    @Test
    void playerIncludeIsFullyModelled() throws IOException, InterruptedException {
        assertCovered("football/players/" + YAMAL + "?include=expectedTransferValue", Player.class);
    }

    @Test
    void historyOfAPlayer() throws IOException, SportMonksException {
        List<ExpectedTransferValue> history =
                PlanAccess.orSkip(WHAT, () -> api.getExpectedTransferValuesByPlayer(YAMAL));

        assertFalse(history.isEmpty());
        for (ExpectedTransferValue month : history) {
            assertEquals(YAMAL, month.getPlayerId());
            assertTrue(month.getLowValue() <= month.getValue() && month.getValue() <= month.getHighValue());
        }
    }
}
