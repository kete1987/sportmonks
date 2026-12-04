package es.com.kete1987.sportmonks.library.football.model.match;

import com.google.gson.annotations.SerializedName;
import es.com.kete1987.sportmonks.library.football.model.coach.Coach;
import es.com.kete1987.sportmonks.library.football.model.comments.Comment;
import es.com.kete1987.sportmonks.library.football.model.league.League;
import es.com.kete1987.sportmonks.library.football.model.rounds.Round;
import es.com.kete1987.sportmonks.library.football.model.season.SeasonData;
import es.com.kete1987.sportmonks.library.football.model.sport.Sport;
import es.com.kete1987.sportmonks.library.football.model.stage.Stage;
import es.com.kete1987.sportmonks.library.football.model.stage.StageAggregate;
import es.com.kete1987.sportmonks.library.football.model.standings.StandingsGroup;
import es.com.kete1987.sportmonks.library.football.model.team.Team;
import es.com.kete1987.sportmonks.library.football.model.venue.Venue;
import es.com.kete1987.sportmonks.library.odds.model.Odd;
import com.google.gson.JsonElement;
import es.com.kete1987.sportmonks.library.football.util.LineUpType;
import es.com.kete1987.sportmonks.library.football.util.MatchStatus;
import es.com.kete1987.sportmonks.library.football.util.MetadataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
import es.com.kete1987.sportmonks.library.common.util.ModelCollections;
import org.jetbrains.annotations.Nullable;

public class MatchDetail extends Match {
    private Venue venue;
    private State state;
    private List<LineUpData> lineups;
    @Nullable
    private List<Formation> formations;
    private List<EventData> events;
    private List<StatisticsData> statistics;
    private List<Period> periods;
    private List<Team> participants;
    private List<Scores> scores;

    private List<Comment> comments;

    @Nullable
    private List<FixtureMetadata> metadata;
    @Nullable
    private List<FixtureSidelined> sidelined;
    @Nullable
    private List<FixtureReferee> referees;
    @Nullable
    private List<Coach> coaches;
    @Nullable
    private List<EventData> timeline;
    @Nullable
    @SerializedName(value = "weatherreport", alternate = {"weatherReport", "weather_report"})
    private WeatherReport weatherReport;
    @Nullable
    private Sport sport;
    @Nullable
    private League league;
    @Nullable
    private SeasonData season;
    @Nullable
    private Stage stage;
    @Nullable
    private Round round;
    @Nullable
    private StandingsGroup group;
    @Nullable
    private StageAggregate aggregate;
    @Nullable
    @SerializedName(value = "tvstations", alternate = {"tvStations", "tv_stations"})
    private List<FixtureTvStation> tvStations;
    @Nullable
    private List<Odd> odds;
    @Nullable
    private List<Trend> trends;
    @Nullable
    @SerializedName(value = "predictedlineups", alternate = {"predictedLineups", "predicted_lineups"})
    private List<LineUpData> predictedLineups;

    public MatchDetail() {
    }

    // MatchDetail adds enrichment fields (lineups, scores, etc.) but identity
    // is still determined by the match id inherited from Match.
    @Override
    public boolean equals(Object o) {
        return super.equals(o);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    public Venue getVenue() {
        return venue;
    }

    public State getState() {
        return state;
    }

    public List<LineUpData> getLineups() {
        return ModelCollections.unmodifiable(lineups);
    }

    /**
     * @return unmodifiable formations in API order, null when absent or explicitly null,
     *         or an empty list when the API returns an empty relation.
     *         Match {@link Formation#getParticipantId()} to {@link LineUpData#getTeamId()}.
     */
    @Nullable
    public List<Formation> getFormations() {
        return ModelCollections.unmodifiable(formations);
    }

    public List<LineUpData> getLineupLocalTeam() {
        if (lineups == null || getHomeTeam() == null) {
            return Collections.emptyList();
        }
        List<LineUpData> list = new ArrayList<>();
        int homeTeamId = getHomeTeam().getId().intValue();
        for (LineUpData lud : lineups) {
            if (lud.getTypeId().intValue() == LineUpType.LINEUP && lud.getTeamId().intValue() == homeTeamId) {
                list.add(lud);
            }
        }
        return list;
    }

    public List<LineUpData> getLineupVisitorTeam() {
        if (lineups == null || getAwayTeam() == null) {
            return Collections.emptyList();
        }
        List<LineUpData> list = new ArrayList<>();
        int awayTeamId = getAwayTeam().getId().intValue();
        for (LineUpData lud : lineups) {
            if (lud.getTypeId().intValue() == LineUpType.LINEUP && lud.getTeamId().intValue() == awayTeamId) {
                list.add(lud);
            }
        }
        return list;
    }

    public List<LineUpData> getBenchLocalTeam() {
        if (lineups == null || getHomeTeam() == null) {
            return Collections.emptyList();
        }
        List<LineUpData> list = new ArrayList<>();
        int homeTeamId = getHomeTeam().getId().intValue();
        for (LineUpData lud : lineups) {
            if (lud.getTypeId().intValue() == LineUpType.BENCH && lud.getTeamId().intValue() == homeTeamId) {
                list.add(lud);
            }
        }
        return list;
    }

    public List<LineUpData> getBenchVisitorTeam() {
        if (lineups == null || getAwayTeam() == null) {
            return Collections.emptyList();
        }
        List<LineUpData> list = new ArrayList<>();
        int awayTeamId = getAwayTeam().getId().intValue();
        for (LineUpData lud : lineups) {
            if (lud.getTypeId().intValue() == LineUpType.BENCH && lud.getTeamId().intValue() == awayTeamId) {
                list.add(lud);
            }
        }
        return list;
    }

    public List<EventData> getEvents() {
        return ModelCollections.unmodifiable(events);
    }

    public List<StatisticsData> getStatistics() {
        return ModelCollections.unmodifiable(statistics);
    }

    public StatisticsData getStatisticDataByTypeAndTeamId(int teamId, int type) {
        if (statistics == null) {
            return null;
        }
        for (StatisticsData sd : statistics) {
            if (sd.getParticipantId().intValue() == teamId && sd.getTypeId().intValue() == type)
                return sd;
        }
        return null;
    }

    public List<Period> getPeriods() {
        return ModelCollections.unmodifiable(periods);
    }

    public List<Team> getParticipants() {
        return ModelCollections.unmodifiable(participants);
    }

    public Team getHomeTeam() {
        if (participants == null) {
            return null;
        }
        for (Team team : participants) {
            if (team.getMeta() != null && team.getMeta().getLocation().equals("home"))
                return team;
        }
        return null;
    }

    public Team getAwayTeam() {
        if (participants == null) {
            return null;
        }
        for (Team team : participants) {
            if (team.getMeta() != null && team.getMeta().getLocation().equals("away"))
                return team;
        }
        return null;
    }

    public List<Scores> getScores() {
        return ModelCollections.unmodifiable(scores);
    }

    public List<Comment> getComments() {
        return ModelCollections.unmodifiable(comments);
    }

    /**
     * @return unmodifiable metadata entries (include {@code metadata}), null when the include was
     *         not requested or is null, or an empty list when the API returns an empty relation.
     */
    @Nullable
    public List<FixtureMetadata> getMetadata() {
        return ModelCollections.unmodifiable(metadata);
    }

    /**
     * @param typeId metadata type ID (e.g. 159 for formations)
     * @return the first metadata entry of that type, or null when absent or not included
     */
    @Nullable
    public FixtureMetadata getMetadataByTypeId(long typeId) {
        if (metadata == null) {
            return null;
        }
        for (FixtureMetadata entry : metadata) {
            if (entry != null && entry.getTypeId() != null && entry.getTypeId() == typeId) {
                return entry;
            }
        }
        return null;
    }

    /**
     * Reads metadata type {@link MetadataType#LINEUP_CONFIRMED} (572), {@code {"confirmed": true|false}}.
     *
     * @return whether the official lineup is confirmed, or null when {@code metadata} was not
     *         included, the entry is missing or its value is not a boolean
     */
    @Nullable
    public Boolean isLineupConfirmed() {
        FixtureMetadata entry = getMetadataByTypeId(MetadataType.LINEUP_CONFIRMED);
        JsonElement confirmed = entry == null ? null : entry.getValue("confirmed");
        Boolean result = null;
        if (confirmed != null && confirmed.isJsonPrimitive() && confirmed.getAsJsonPrimitive().isBoolean()) {
            result = confirmed.getAsBoolean();
        }
        return result;
    }

    /**
     * @return the home team formation from metadata type {@link MetadataType#FORMATION} (159), e.g.
     *         {@code "4-2-3-1"}, or null when {@code metadata} was not included or has no such value.
     *         Before kick-off it is the predicted formation.
     */
    @Nullable
    public String getMetadataHomeFormation() {
        return getMetadataFormation("home");
    }

    /**
     * @return the away team formation from metadata type {@link MetadataType#FORMATION} (159), or
     *         null when {@code metadata} was not included or has no such value
     */
    @Nullable
    public String getMetadataAwayFormation() {
        return getMetadataFormation("away");
    }

    /**
     * Formation of one team from metadata type {@link MetadataType#FORMATION} (159). The metadata
     * only says home or away, so the team is resolved with the {@code participants} include.
     *
     * @param teamId team (participant) ID
     * @return its formation, or null when {@code metadata} or {@code participants} were not included,
     *         the team does not play this fixture or there is no such value
     */
    @Nullable
    public String getMetadataFormationByTeamId(long teamId) {
        Team home = getHomeTeam();
        if (home != null && home.getId() != null && home.getId() == teamId) {
            return getMetadataHomeFormation();
        }
        Team away = getAwayTeam();
        if (away != null && away.getId() != null && away.getId() == teamId) {
            return getMetadataAwayFormation();
        }
        return null;
    }

    @Nullable
    private String getMetadataFormation(String location) {
        FixtureMetadata entry = getMetadataByTypeId(MetadataType.FORMATION);
        return entry == null ? null : entry.getValueAsString(location);
    }

    /**
     * @return unmodifiable trend rows in API order (include {@code trends}), null when the include
     *         was not requested or is null, or an empty list when the API returns an empty relation
     *         (e.g. a fixture that has not started). See {@link #getTrendSeries(long, long)}.
     */
    @Nullable
    public List<Trend> getTrends() {
        return ModelCollections.unmodifiable(trends);
    }

    /**
     * Series of one statistic for one team, ready to plot. Rows are ordered by minute; when a minute
     * repeats, only the row with the highest {@link Trend#getId()} (the latest update) is kept. Rows
     * without minute are skipped.
     *
     * <p>The series is sparse: the API only sends the minutes where the cumulative value changed,
     * so each value holds until the next row. Plot it as a step chart, not one point per minute.</p>
     *
     * @param participantId team (participant) ID
     * @param typeId        statistic type ID, e.g.
     *                      {@link es.com.kete1987.sportmonks.library.football.util.StatisticsType#BALL_POSSESSION}
     * @return an unmodifiable series, empty (never null) when {@code trends} was not included or has
     *         no rows for that team and type
     */
    public List<Trend> getTrendSeries(long participantId, long typeId) {
        if (trends == null) {
            return Collections.emptyList();
        }
        TreeMap<Integer, Trend> byMinute = new TreeMap<>();
        for (Trend trend : trends) {
            if (trend == null || trend.getMinute() == null
                    || trend.getParticipantId() == null || trend.getParticipantId() != participantId
                    || trend.getTypeId() == null || trend.getTypeId() != typeId) {
                continue;
            }
            byMinute.merge(trend.getMinute(), trend, MatchDetail::latest);
        }
        return Collections.unmodifiableList(new ArrayList<>(byMinute.values()));
    }

    private static Trend latest(Trend current, Trend candidate) {
        if (candidate.getId() == null) {
            return current;
        }
        return current.getId() == null || candidate.getId() > current.getId() ? candidate : current;
    }

    /**
     * @return unmodifiable predicted starting elevens in API order (include {@code predictedLineups}),
     *         null when the include was not requested or is null, or an empty list when the API has no
     *         prediction for this fixture. Every row has type {@link LineUpType#PREDICTED} and the same
     *         fields as {@link #getLineups()}; the API names the JSON key {@code predictedlineups}.
     *         Use {@link #isLineupConfirmed()} to know whether the official lineup is out.
     */
    @Nullable
    public List<LineUpData> getPredictedLineups() {
        return ModelCollections.unmodifiable(predictedLineups);
    }

    /**
     * @param teamId team (participant) ID
     * @return that team's predicted eleven in API order, empty (never null) when
     *         {@code predictedLineups} was not included or has no rows for the team
     */
    public List<LineUpData> getPredictedLineupByTeamId(long teamId) {
        if (predictedLineups == null) {
            return Collections.emptyList();
        }
        List<LineUpData> list = new ArrayList<>();
        for (LineUpData player : predictedLineups) {
            if (player != null && player.getTeamId() != null && player.getTeamId() == teamId) {
                list.add(player);
            }
        }
        return Collections.unmodifiableList(list);
    }

    /**
     * @return unmodifiable sidelined players (include {@code sidelined}), null when the include was
     *         not requested or is null, or an empty list when the API returns an empty relation.
     */
    @Nullable
    public List<FixtureSidelined> getSidelined() {
        return ModelCollections.unmodifiable(sidelined);
    }

    /**
     * @return unmodifiable match officials (include {@code referees}), null when the include was
     *         not requested or is null, or an empty list when the API returns an empty relation.
     *         Use {@link FixtureReferee#getTypeId()} with
     *         {@link es.com.kete1987.sportmonks.library.football.util.RefereeType} to tell roles apart.
     */
    @Nullable
    public List<FixtureReferee> getReferees() {
        return ModelCollections.unmodifiable(referees);
    }

    /**
     * @return the main referee assignment, or null when absent or {@code referees} was not included
     */
    @Nullable
    public FixtureReferee getMainReferee() {
        if (referees == null) {
            return null;
        }
        for (FixtureReferee referee : referees) {
            if (referee != null && referee.isMainReferee()) {
                return referee;
            }
        }
        return null;
    }

    /**
     * @return unmodifiable coaches (include {@code coaches}), null when the include was not
     *         requested or is null, or an empty list when the API returns an empty relation.
     *         {@link Coach#getMeta()} links each coach to its team.
     */
    @Nullable
    public List<Coach> getCoaches() {
        return ModelCollections.unmodifiable(coaches);
    }

    /**
     * @return unmodifiable timeline events in API order (include {@code timeline}), null when the
     *         include was not requested or is null, or an empty list when the API returns an empty
     *         relation. Same shape as {@link #getEvents()}, with {@code section} {@code "timeline"}.
     */
    @Nullable
    public List<EventData> getTimeline() {
        return ModelCollections.unmodifiable(timeline);
    }

    /**
     * @return the weather report (include {@code weatherReport}), or null when the include was not
     *         requested or the API has no report for this fixture. See {@link WeatherReport} for
     *         the verification status of its shape.
     */
    @Nullable
    public WeatherReport getWeatherReport() {
        return weatherReport;
    }

    /** @return the sport (include {@code sport}), or null when the include was not requested. */
    @Nullable
    public Sport getSport() {
        return sport;
    }

    /** @return the league (include {@code league}), or null when the include was not requested. */
    @Nullable
    public League getLeague() {
        return league;
    }

    /** @return the season (include {@code season}), or null when the include was not requested. */
    @Nullable
    public SeasonData getSeason() {
        return season;
    }

    /** @return the stage (include {@code stage}), or null when the include was not requested. */
    @Nullable
    public Stage getStage() {
        return stage;
    }

    /** @return the round (include {@code round}), or null when absent or the fixture has no round. */
    @Nullable
    public Round getRound() {
        return round;
    }

    /** @return the cup group (include {@code group}), or null when the fixture belongs to no group. */
    @Nullable
    public StandingsGroup getGroup() {
        return group;
    }

    /** @return the two-leg aggregate (include {@code aggregate}), or null when the fixture has none. */
    @Nullable
    public StageAggregate getAggregate() {
        return aggregate;
    }

    /**
     * @return unmodifiable TV broadcasts (include {@code tvStations}), null when the include was not
     *         requested or is null, or an empty list when the API returns an empty relation. Each
     *         row is a pivot with the station id and the country id; the API names the JSON key
     *         {@code tvstations}.
     */
    @Nullable
    public List<FixtureTvStation> getTvStations() {
        return ModelCollections.unmodifiable(tvStations);
    }

    /**
     * @return unmodifiable pre-match odds (include {@code odds}), null when the include was not
     *         requested or is null, or an empty list when the API returns an empty relation. A
     *         top-flight fixture carries thousands of rows, so request it only when needed.
     */
    @Nullable
    public List<Odd> getOdds() {
        return ModelCollections.unmodifiable(odds);
    }

    public int getCurrentLocalTeamGoals() {
        if (scores != null) {
            for (Scores score : scores) {
                if (score.getDescription().equalsIgnoreCase("CURRENT") && score.getScore() != null && score.getScore().getParticipant().equalsIgnoreCase("home"))
                    return score.getScore().getGoals().intValue();
            }
        }
        return 0;
    }

    public int getCurrentVisitorTeamGoals() {
        if (scores != null) {
            for (Scores score : scores) {
                if (score.getDescription().equalsIgnoreCase("CURRENT") && score.getScore() != null && score.getScore().getParticipant().equalsIgnoreCase("away"))
                    return score.getScore().getGoals().intValue();
            }
        }
        return 0;
    }

    public int getPenaltyLocalTeamGoals() {
        return getPenaltyTeamGoals("home");
    }

    public int getPenaltyVisitorTeamGoals() {
        return getPenaltyTeamGoals("away");
    }

    private int getPenaltyTeamGoals(String participant) {
        if (scores != null) {
            for (Scores score : scores) {
                if ("PENALTY_SHOOTOUT".equalsIgnoreCase(score.getDescription())
                        && score.getScore() != null
                        && participant.equalsIgnoreCase(score.getScore().getParticipant()))
                    return score.getScore().getGoals().intValue();
            }
        }
        return 0;
    }

    public boolean hasPenaltyShootout() {
        if (scores != null) {
            for (Scores score : scores) {
                if ("PENALTY_SHOOTOUT".equalsIgnoreCase(score.getDescription()))
                    return true;
            }
        }
        return false;
    }

    public boolean isLiveMatch() {
        return state != null && MatchStatus.isLiveMatch(state.getId().intValue());
    }

    public boolean isMatchFinished() {
        return state != null && MatchStatus.isMatchFinished(state.getId().intValue());
    }

    public Period getCurrentPeriod() {
        if (periods != null && !periods.isEmpty()) {
            for (Period period : periods) {
                if (period.getTypeId() != null && state != null && state.getType() != null && state.getType().getId() != null) {
                    if (period.getTypeId().equals(state.getType().getId())) {
                        return period;
                    }
                }
            }
        }
        return null;
    }
}
