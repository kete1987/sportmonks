package es.com.kete1987.sportmonks.library.football.model.seasonsimulation;

import org.jetbrains.annotations.Nullable;

/**
 * A projected value of a {@link SeasonSimulation} with its 90% range: in 90% of the simulated seasons
 * the value fell between {@link #getLower()} and {@link #getUpper()} (5th to 95th percentile).
 *
 * Every field may be absent or null in an API response.
 */
public class ProjectedRange {
    @Nullable
    private Integer mode;
    @Nullable
    private Double lower;
    @Nullable
    private Double upper;
    @Nullable
    private Double expected;

    /** @return the most frequent value; only sent for the projected finishing position, null otherwise. */
    @Nullable
    public Integer getMode() {
        return mode;
    }

    /** @return the low end of the 90% range, or null when unavailable. */
    @Nullable
    public Double getLower() {
        return lower;
    }

    /** @return the high end of the 90% range, or null when unavailable. */
    @Nullable
    public Double getUpper() {
        return upper;
    }

    /** @return the average over the simulated seasons, or null when unavailable. */
    @Nullable
    public Double getExpected() {
        return expected;
    }
}
