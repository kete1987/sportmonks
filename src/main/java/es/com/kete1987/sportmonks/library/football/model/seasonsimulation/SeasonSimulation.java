package es.com.kete1987.sportmonks.library.football.model.seasonsimulation;

import com.google.gson.annotations.SerializedName;
import es.com.kete1987.sportmonks.library.common.util.ModelCollections;
import es.com.kete1987.sportmonks.library.football.model.league.League;
import es.com.kete1987.sportmonks.library.football.model.season.SeasonData;
import es.com.kete1987.sportmonks.library.football.model.team.Team;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Daily simulation of how a league season will finish: the probability of every final position for
 * every team, projected points and the points it usually takes to finish in each position.
 *
 * <p>Limits of the forecast: it models the league as a single round-robin table, it ignores point
 * deductions, and teams level on points are always ranked as {@link #getStandingsTiebreak()} says,
 * which is not the order every league uses (La Liga looks at head-to-head results first).</p>
 *
 * Every field may be absent or null in an API response.
 */
public class SeasonSimulation {
    @Nullable
    @SerializedName("season_id")
    private Long seasonId;
    @Nullable
    @SerializedName("league_id")
    private Long leagueId;
    @Nullable
    @SerializedName("simulated_on")
    private String simulatedOn;
    @Nullable
    @SerializedName("predicted_at")
    private String predictedAt;
    @Nullable
    @SerializedName("standings_tiebreak")
    private String standingsTiebreak;
    @Nullable
    private List<SeasonSimulationTeam> teams;
    @Nullable
    @SerializedName("points_by_position")
    private Map<Integer, ProjectedRange> pointsByPosition;
    @Nullable
    private List<Team> participants;
    @Nullable
    private SeasonData season;
    @Nullable
    private League league;

    /** @return the season ID, or null when unavailable. */
    @Nullable
    public Long getSeasonId() {
        return seasonId;
    }

    /** @return the league ID, or null when unavailable. */
    @Nullable
    public Long getLeagueId() {
        return leagueId;
    }

    /** @return the UTC day of the simulation ({@code YYYY-MM-DD}); there is one per season and day. */
    @Nullable
    public String getSimulatedOn() {
        return simulatedOn;
    }

    /** @return when it was computed ({@code YYYY-MM-DD HH:MM:SS}), always UTC whatever the timezone. */
    @Nullable
    public String getPredictedAt() {
        return predictedAt;
    }

    /** @return the comma-separated criteria that rank the simulated tables, or null when unavailable. */
    @Nullable
    public String getStandingsTiebreak() {
        return standingsTiebreak;
    }

    /** @return the forecast of each team, sorted by projected points (best first), or null when unavailable. */
    @Nullable
    public List<SeasonSimulationTeam> getTeams() {
        return ModelCollections.unmodifiable(teams);
    }

    /** @return the points it usually takes to finish in each position, keyed by position, or null when unavailable. */
    @Nullable
    public Map<Integer, ProjectedRange> getPointsByPosition() {
        return ModelCollections.unmodifiableMap(pointsByPosition);
    }

    /** @return the teams of the season, or null if the {@code participants} include is absent. */
    @Nullable
    public List<Team> getParticipants() {
        return ModelCollections.unmodifiable(participants);
    }

    /** @return the season, or null if the {@code season} include is absent. */
    @Nullable
    public SeasonData getSeason() {
        return season;
    }

    /** @return the league, or null if the {@code league} include is absent. */
    @Nullable
    public League getLeague() {
        return league;
    }
}
