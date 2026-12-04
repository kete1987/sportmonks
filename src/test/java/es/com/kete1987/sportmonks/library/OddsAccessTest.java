package es.com.kete1987.sportmonks.library;

import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import org.junit.jupiter.api.Test;
import org.opentest4j.TestAbortedException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Without odds in the plan the odds integration tests must be skipped, not failed (see {@link OddsAccess}). */
class OddsAccessTest {

    @Test
    void forbiddenSkipsTheTest() {
        assertThrows(TestAbortedException.class, () -> OddsAccess.orSkip(() -> {
            throw new SportMonksException(403, "{\"message\":\"no access\"}", null, null);
        }));
    }

    @Test
    void otherStatusesStillFail() {
        SportMonksException e = assertThrows(SportMonksException.class, () -> OddsAccess.orSkip(() -> {
            throw new SportMonksException(404, "{\"message\":\"not found\"}", null, null);
        }));

        assertEquals(404, e.getStatusCode());
    }

    @Test
    void successReturnsTheValue() throws IOException, SportMonksException {
        Object value = new Object();

        assertSame(value, OddsAccess.orSkip(() -> value));
    }

    @Test
    void rawForbiddenSkipsAndOtherStatusesFail() {
        assertThrows(TestAbortedException.class, () -> OddsAccess.rawOrSkip(() -> {
            throw new JsonCoverage.HttpStatusException(403, "odds/markets");
        }));
        JsonCoverage.HttpStatusException e = assertThrows(JsonCoverage.HttpStatusException.class,
                () -> OddsAccess.rawOrSkip(() -> {
                    throw new JsonCoverage.HttpStatusException(500, "odds/markets");
                }));

        assertEquals(500, e.getStatusCode());
    }
}
