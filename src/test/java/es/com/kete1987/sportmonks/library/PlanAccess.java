package es.com.kete1987.sportmonks.library;

import com.google.gson.JsonElement;
import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;

/**
 * Like {@link OddsAccess}, for includes that only some plans have (e.g. {@code trends} and
 * {@code predictedLineups}, from the Growth plan on): without them the API answers 403 (code 5002),
 * so the integration tests that need them are skipped instead of failing. Any other error still fails.
 */
final class PlanAccess {

    private PlanAccess() {
    }

    /** Returns what {@code call} returns, or skips the test when the API answers 403. */
    static <T> T orSkip(String what, OddsAccess.Call<T> call) throws IOException, SportMonksException {
        try {
            return call.get();
        } catch (SportMonksException e) {
            if (e.getStatusCode() == OddsAccess.FORBIDDEN) {
                Assumptions.abort(notInPlan(what) + " (code " + e.getErrorCode() + "): " + e.getMessage());
            }
            throw e;
        }
    }

    /** {@link #orSkip(String, OddsAccess.Call)} for the raw JSON that {@link JsonCoverage} fetches. */
    static JsonElement rawOrSkip(String what, OddsAccess.RawCall call) throws IOException, InterruptedException {
        try {
            return call.get();
        } catch (JsonCoverage.HttpStatusException e) {
            if (e.getStatusCode() == OddsAccess.FORBIDDEN) {
                Assumptions.abort(notInPlan(what) + ": " + e.getMessage());
            }
            throw e;
        }
    }

    static String notInPlan(String what) {
        return "The subscription does not include " + what + " (403)";
    }
}
