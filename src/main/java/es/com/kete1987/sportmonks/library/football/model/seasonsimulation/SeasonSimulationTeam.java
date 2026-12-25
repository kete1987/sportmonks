package es.com.kete1987.sportmonks.library.football.model.seasonsimulation;

import com.google.gson.annotations.SerializedName;
import es.com.kete1987.sportmonks.library.common.util.ModelCollections;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Forecast of one team in a {@link SeasonSimulation}. The maps are keyed by final position (1 is the
 * champion), in ascending order, and their probabilities go from 0 to 1 with 4 decimals.
 *
 * Every field may be absent or null in an API response.
 */
public class SeasonSimulationTeam {
    @Nullable
    @SerializedName("team_id")
    private Long teamId;
    @Nullable
    @SerializedName("position_probs")
    private Map<Integer, Double> positionProbabilities;
    @Nullable
    @SerializedName("position_probs_cumulative")
    private Map<Integer, Double> cumulativePositionProbabilities;
    @Nullable
    @SerializedName("projected_finish")
    private ProjectedRange projectedFinish;
    @Nullable
    @SerializedName("projected_points")
    private ProjectedRange projectedPoints;
    @Nullable
    @SerializedName("projected_points_per_game")
    private ProjectedRange projectedPointsPerGame;

    /** @return the team ID, or null when unavailable. */
    @Nullable
    public Long getTeamId() {
        return teamId;
    }

    /** @return the probability of finishing exactly in each position, or null when unavailable. */
    @Nullable
    public Map<Integer, Double> getPositionProbabilities() {
        return ModelCollections.unmodifiableMap(positionProbabilities);
    }

    /**
     * @return the probability of finishing in each position or better, or null when unavailable. The
     * value at 4 is the chance of a top 4 finish.
     */
    @Nullable
    public Map<Integer, Double> getCumulativePositionProbabilities() {
        return ModelCollections.unmodifiableMap(cumulativePositionProbabilities);
    }

    /** @return the projected final position, the only range with a {@link ProjectedRange#getMode()}. */
    @Nullable
    public ProjectedRange getProjectedFinish() {
        return projectedFinish;
    }

    /** @return the projected points at the end of the season, or null when unavailable. */
    @Nullable
    public ProjectedRange getProjectedPoints() {
        return projectedPoints;
    }

    /** @return the projected points per game over the whole season, or null when unavailable. */
    @Nullable
    public ProjectedRange getProjectedPointsPerGame() {
        return projectedPointsPerGame;
    }
}
