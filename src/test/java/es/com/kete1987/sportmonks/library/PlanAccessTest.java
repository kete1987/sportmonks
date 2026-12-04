package es.com.kete1987.sportmonks.library;

import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import org.junit.jupiter.api.Test;
import org.opentest4j.TestAbortedException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Includes missing from the plan must skip their integration tests, not fail them (see {@link PlanAccess}). */
class PlanAccessTest {

    @Test
    void forbiddenSkipsTheTestAndNamesTheInclude() {
        TestAbortedException e = assertThrows(TestAbortedException.class, () -> PlanAccess.orSkip("trends", () -> {
            throw new SportMonksException(403, "{\"message\":\"no access\",\"code\":5002}", 5002, null);
        }));

        assertTrue(e.getMessage().contains("does not include trends (403) (code 5002)"), e.getMessage());
    }

    @Test
    void otherStatusesStillFail() {
        SportMonksException e = assertThrows(SportMonksException.class, () -> PlanAccess.orSkip("trends", () -> {
            throw new SportMonksException(404, "{\"message\":\"not found\"}", null, null);
        }));

        assertEquals(404, e.getStatusCode());
    }

    @Test
    void successReturnsTheValue() throws IOException, SportMonksException {
        Object value = new Object();

        assertSame(value, PlanAccess.orSkip("trends", () -> value));
    }

    @Test
    void rawForbiddenSkipsAndOtherStatusesFail() {
        assertThrows(TestAbortedException.class, () -> PlanAccess.rawOrSkip("predictedLineups", () -> {
            throw new JsonCoverage.HttpStatusException(403, "football/fixtures/1");
        }));
        JsonCoverage.HttpStatusException e = assertThrows(JsonCoverage.HttpStatusException.class,
                () -> PlanAccess.rawOrSkip("predictedLineups", () -> {
                    throw new JsonCoverage.HttpStatusException(500, "football/fixtures/1");
                }));

        assertEquals(500, e.getStatusCode());
    }
}
