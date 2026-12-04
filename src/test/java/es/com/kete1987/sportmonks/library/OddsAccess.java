package es.com.kete1987.sportmonks.library;

import com.google.gson.JsonElement;
import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;

/**
 * Odds are not part of every Sportmonks plan: without them the odds routes answer 403. The
 * integration tests that need odds data run their calls through this class, so with such a plan
 * they are skipped instead of failing. Any other error (404, 422, a wrong model) still fails.
 */
final class OddsAccess {
    static final int FORBIDDEN = 403;
    static final String NO_ODDS = "The subscription does not include odds (403)";

    @FunctionalInterface
    interface Call<T> {
        T get() throws IOException, SportMonksException;
    }

    @FunctionalInterface
    interface RawCall {
        JsonElement get() throws IOException, InterruptedException;
    }

    private OddsAccess() {
    }

    /** Returns what {@code call} returns, or skips the test when the API answers 403. */
    static <T> T orSkip(Call<T> call) throws IOException, SportMonksException {
        try {
            return call.get();
        } catch (SportMonksException e) {
            if (e.getStatusCode() == FORBIDDEN) {
                Assumptions.abort(NO_ODDS + ": " + e.getMessage());
            }
            throw e;
        }
    }

    /** {@link #orSkip(Call)} for the raw JSON that {@link JsonCoverage} fetches. */
    static JsonElement rawOrSkip(RawCall call) throws IOException, InterruptedException {
        try {
            return call.get();
        } catch (JsonCoverage.HttpStatusException e) {
            if (e.getStatusCode() == FORBIDDEN) {
                Assumptions.abort(NO_ODDS + ": " + e.getMessage());
            }
            throw e;
        }
    }
}
