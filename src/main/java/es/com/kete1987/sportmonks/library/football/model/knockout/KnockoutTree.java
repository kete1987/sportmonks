package es.com.kete1987.sportmonks.library.football.model.knockout;

import es.com.kete1987.sportmonks.library.football.model.match.MatchDetail;
import es.com.kete1987.sportmonks.library.football.model.match.Scores;
import es.com.kete1987.sportmonks.library.football.model.season.KnockoutBracket;
import es.com.kete1987.sportmonks.library.football.model.stage.Stage;
import es.com.kete1987.sportmonks.library.football.model.stage.StageAggregate;
import es.com.kete1987.sportmonks.library.football.model.stage.StageType;
import es.com.kete1987.sportmonks.library.football.model.team.Team;
import es.com.kete1987.sportmonks.library.football.model.team.TeamMeta;
import es.com.kete1987.sportmonks.library.football.util.MatchStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Knock-out tree of a season, built only from the stages the API already returned: no request is
 * made. It is meant for competitions whose {@code seasons/{id}/brackets} endpoint
 * ({@link KnockoutBracket}) comes back empty, such as the Champions League or the Copa del Rey.
 *
 * <pre>{@code
 * List<Stage> stages = api.getStagesBySeasonId(seasonId,
 *         "fixtures.participants", "fixtures.aggregate", "fixtures.scores");
 * KnockoutTree tree = KnockoutTree.fromStages(stages);
 * }</pre>
 *
 * <ul>
 *   <li><b>Rounds:</b> only the stages with {@code type_id} 224 ({@link StageType#KNOCK_OUT}), in
 *       {@code sort_order}. League and qualifying stages are ignored.</li>
 *   <li><b>Ties:</b> the matches of a stage are grouped by {@code aggregate_id}; without it, by the
 *       pair of teams (two-legged ties the API sends without aggregate, such as the Copa del Rey
 *       preliminary round and semi-finals).</li>
 *   <li><b>Winner:</b> {@code aggregate.winner_participant_id}; otherwise, once every match is
 *       over, {@code participants[].meta.winner} of a single match, or the goals over both legs
 *       (only when every leg carries the {@code CURRENT} score of both teams).
 *       When they are level, the {@code meta.winner} of the last leg only if it went to extra time
 *       or penalties (away goals are not applied). As a last resort, the team of the tie that
 *       plays the next round of the tree. Null while it is not known.</li>
 *   <li><b>Links:</b> each team of a tie points to the tie it won in the previous round
 *       ({@link KnockoutTie#getHomeFrom()}, {@link KnockoutTie#getAwayFrom()}); null when the team
 *       enters the competition in that round. Pairings are never guessed: a round that is not
 *       drawn yet has no ties.</li>
 * </ul>
 */
public final class KnockoutTree {

    private static final String CURRENT = "CURRENT";
    private static final String PENALTY_SHOOTOUT = "PENALTY_SHOOTOUT";
    private static final String HOME = "home";
    private static final String AWAY = "away";

    private static final Comparator<MatchDetail> PLAYING_ORDER = Comparator
            .comparing(MatchDetail::getStartingAtTimestamp, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(MatchDetail::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private final List<KnockoutRound> rounds;

    private KnockoutTree(List<KnockoutRound> rounds) {
        this.rounds = Collections.unmodifiableList(rounds);
    }

    /**
     * Builds the tree with {@link Options#defaults()}.
     *
     * @param stages the stages of one season, with the includes {@code fixtures.participants},
     *               {@code fixtures.aggregate} and {@code fixtures.scores}; null counts as empty
     * @return the tree; never null, and empty when there is no knock-out stage
     */
    public static KnockoutTree fromStages(@Nullable List<Stage> stages) {
        return fromStages(stages, Options.defaults());
    }

    /**
     * @param stages  the stages of one season (see {@link #fromStages(List)})
     * @param options first round and whether rounds without matches are kept
     * @return the tree; never null
     * @throws IllegalArgumentException if {@link Options#getStartStageId()} is not a knock-out stage
     *                                  of {@code stages}
     */
    public static KnockoutTree fromStages(@Nullable List<Stage> stages, Options options) {
        Objects.requireNonNull(options, "options");
        List<KnockoutRound> all = new ArrayList<>();
        for (Stage stage : knockoutStages(stages)) {
            all.add(buildRound(stage));
        }
        int start = options.getStartStageId() != null
                ? indexOfStage(all, options.getStartStageId())
                : defaultStart(all);
        List<KnockoutRound> selected = all.subList(start, all.size());
        link(selected);

        List<KnockoutRound> result = new ArrayList<>();
        for (KnockoutRound round : selected) {
            if (options.isIncludeEmptyRounds() || !round.isEmpty()) {
                result.add(round);
            }
        }
        return new KnockoutTree(result);
    }

    /** @return the rounds from the first one of the tree to the final. Never null. */
    public List<KnockoutRound> getRounds() {
        return rounds;
    }

    /** @return the round of that stage, or null when it is not part of the tree. */
    @Nullable
    public KnockoutRound getRound(long stageId) {
        for (KnockoutRound round : rounds) {
            if (round.getStageId() == stageId) {
                return round;
            }
        }
        return null;
    }

    /** @return true when the tree has no rounds. */
    public boolean isEmpty() {
        return rounds.isEmpty();
    }

    // ------------------------------------------------------------------ rounds

    private static List<Stage> knockoutStages(@Nullable List<Stage> stages) {
        List<Stage> knockout = new ArrayList<>();
        if (stages == null) {
            return knockout;
        }
        Set<Long> seen = new LinkedHashSet<>();
        for (Stage stage : stages) {
            if (stage != null && stage.getId() != null
                    && Long.valueOf(StageType.KNOCK_OUT).equals(stage.getTypeId())
                    && seen.add(stage.getId())) {
                knockout.add(stage);
            }
        }
        Collections.sort(knockout);
        return knockout;
    }

    private static int indexOfStage(List<KnockoutRound> all, long stageId) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getStageId() == stageId) {
                return i;
            }
        }
        throw new IllegalArgumentException("Stage " + stageId + " is not a knock-out stage of the season");
    }

    /**
     * The first round of the longest chain that ends at the last round with matches and in which
     * every tie has at least one team coming from the round before. That first round is the one
     * whose winners feed the next round, not necessarily one that is fed itself: in the Copa del
     * Rey 2025/26 it is Round 1 (56 ties, most teams enter there), since every Round 2 tie comes
     * from it while most Round 1 ties do not come from the preliminary round.
     */
    private static int defaultStart(List<KnockoutRound> all) {
        if (all.isEmpty()) {
            return 0;
        }
        int start = all.size() - 1;
        while (start > 0 && all.get(start).isEmpty()) {
            start--;
        }
        while (start > 0 && !all.get(start - 1).isEmpty() && isFedBy(all.get(start), all.get(start - 1))) {
            start--;
        }
        return start;
    }

    private static boolean isFedBy(KnockoutRound round, KnockoutRound previous) {
        for (KnockoutTie tie : round.getTies()) {
            boolean hasTeams = tie.getHomeTeamId() != null || tie.getAwayTeamId() != null;
            if (hasTeams && parentOf(previous, tie.getHomeTeamId()) == null
                    && parentOf(previous, tie.getAwayTeamId()) == null) {
                return false;
            }
        }
        return true;
    }

    private static void link(List<KnockoutRound> rounds) {
        for (int i = 1; i < rounds.size(); i++) {
            KnockoutRound previous = rounds.get(i - 1);
            for (KnockoutTie tie : rounds.get(i).getTies()) {
                tie.setHomeFrom(linkParent(previous, tie.getHomeTeamId()));
                tie.setAwayFrom(linkParent(previous, tie.getAwayTeamId()));
            }
        }
    }

    /** The parent tie of the team; when its winner was unknown, playing this round tells it. */
    @Nullable
    private static KnockoutTie linkParent(KnockoutRound previous, @Nullable Long teamId) {
        KnockoutTie parent = parentOf(previous, teamId);
        if (parent != null && parent.getWinnerId() == null) {
            parent.setWinnerId(teamId);
        }
        return parent;
    }

    /** The tie of the previous round the team played, unless that tie is known to be won by the other team. */
    @Nullable
    private static KnockoutTie parentOf(KnockoutRound previous, @Nullable Long teamId) {
        if (teamId == null) {
            return null;
        }
        for (KnockoutTie tie : previous.getTies()) {
            if (tie.involves(teamId)) {
                return tie.getWinnerId() == null || teamId.equals(tie.getWinnerId()) ? tie : null;
            }
        }
        return null;
    }

    private static KnockoutRound buildRound(Stage stage) {
        Map<String, List<MatchDetail>> groups = new LinkedHashMap<>();
        List<MatchDetail> fixtures = stage.getFixtures();
        if (fixtures != null) {
            for (MatchDetail fixture : fixtures) {
                if (fixture != null) {
                    groups.computeIfAbsent(groupKey(fixture), k -> new ArrayList<>()).add(fixture);
                }
            }
        }
        List<KnockoutTie> ties = new ArrayList<>();
        for (List<MatchDetail> legs : groups.values()) {
            legs.sort(PLAYING_ORDER);
            ties.add(buildTie(legs));
        }
        ties.sort(Comparator.comparing((KnockoutTie t) -> t.getFixtures().get(0), PLAYING_ORDER));
        return new KnockoutRound(stage.getId(), stage.getName(), stage.getSortOrder(), ties);
    }

    private static String groupKey(MatchDetail fixture) {
        if (fixture.getAggregateId() != null) {
            return "a" + fixture.getAggregateId();
        }
        List<Team> participants = fixture.getParticipants();
        if (participants != null && participants.size() == 2
                && participants.get(0) != null && participants.get(1) != null
                && participants.get(0).getId() != null && participants.get(1).getId() != null) {
            long a = participants.get(0).getId();
            long b = participants.get(1).getId();
            return "p" + Math.min(a, b) + "-" + Math.max(a, b);
        }
        return "f" + fixture.getId();
    }

    // ------------------------------------------------------------------ ties

    private static KnockoutTie buildTie(List<MatchDetail> legs) {
        MatchDetail first = legs.get(0);
        MatchDetail last = legs.get(legs.size() - 1);
        StageAggregate aggregate = null;
        Long aggregateId = null;
        for (MatchDetail leg : legs) {
            if (aggregate == null) {
                aggregate = leg.getAggregate();
            }
            if (aggregateId == null) {
                aggregateId = leg.getAggregateId();
            }
        }
        Team home = participant(first, HOME, 0);
        Team away = participant(first, AWAY, 1);
        Long homeId = home == null ? null : home.getId();
        Long awayId = away == null ? null : away.getId();
        Integer homeGoals = totalGoals(legs, homeId);
        Integer awayGoals = totalGoals(legs, awayId);

        Long id = aggregateId != null ? aggregateId : first.getId();
        Long winner = resolveWinner(aggregate, legs, homeId, homeGoals, awayId, awayGoals);
        return new KnockoutTie(id == null ? 0L : id, aggregateId, aggregate, legs, home, away, homeGoals, awayGoals,
                penalties(legs, homeId), penalties(legs, awayId), last.getResultInfo(), winner);
    }

    /** The participant with that {@code meta.location}; without locations, the one at that position. */
    @Nullable
    private static Team participant(MatchDetail fixture, String location, int fallbackIndex) {
        List<Team> participants = fixture.getParticipants();
        if (participants == null) {
            return null;
        }
        boolean anyLocation = false;
        for (Team team : participants) {
            String teamLocation = team == null || team.getMeta() == null ? null : team.getMeta().getLocation();
            if (teamLocation != null) {
                anyLocation = true;
                if (location.equalsIgnoreCase(teamLocation)) {
                    return team;
                }
            }
        }
        return !anyLocation && fallbackIndex < participants.size() ? participants.get(fallbackIndex) : null;
    }

    @Nullable
    private static Long resolveWinner(@Nullable StageAggregate aggregate, List<MatchDetail> legs,
                                      @Nullable Long homeId, @Nullable Integer homeGoals,
                                      @Nullable Long awayId, @Nullable Integer awayGoals) {
        if (aggregate != null && aggregate.getWinnerParticipantId() != null) {
            return aggregate.getWinnerParticipantId();
        }
        for (MatchDetail leg : legs) {
            if (!isOver(leg)) {
                return null;
            }
        }
        MatchDetail last = legs.get(legs.size() - 1);
        if (legs.size() == 1) {
            return metaWinner(last);
        }
        if (!hasCompleteScores(legs, homeId, awayId) || homeGoals == null || awayGoals == null) {
            // A leg without the CURRENT score of both teams: the totals are not the aggregate.
            return null;
        }
        if (!homeGoals.equals(awayGoals)) {
            return homeGoals > awayGoals ? homeId : awayId;
        }
        // Level over both legs: the last leg decides only if it went to extra time or penalties.
        // Otherwise a rule this class does not apply (away goals) decided it: left unknown, so
        // the next round of the tree can tell it.
        return wentBeyondNinetyMinutes(last) ? metaWinner(last) : null;
    }

    /** True when every leg carries the {@code CURRENT} score of both teams. */
    private static boolean hasCompleteScores(List<MatchDetail> legs, @Nullable Long homeId, @Nullable Long awayId) {
        for (MatchDetail leg : legs) {
            if (goals(leg, CURRENT, homeId) == null || goals(leg, CURRENT, awayId) == null) {
                return false;
            }
        }
        return true;
    }

    /** True when the match had extra time or a penalty shootout, by its state or by its scores. */
    private static boolean wentBeyondNinetyMinutes(MatchDetail fixture) {
        Long state = fixture.getStateId();
        if (state != null && (state == MatchStatus.AET || state == MatchStatus.FT_PEN)) {
            return true;
        }
        List<Scores> scores = fixture.getScores();
        if (scores != null) {
            for (Scores score : scores) {
                String description = score == null ? null : score.getDescription();
                if (description != null && (description.toUpperCase(Locale.ROOT).startsWith("ET")
                        || PENALTY_SHOOTOUT.equalsIgnoreCase(description))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isOver(MatchDetail fixture) {
        Long state = fixture.getStateId();
        if (state == null) {
            return true;
        }
        int id = state.intValue();
        return MatchStatus.isMatchFinished(id) || id == MatchStatus.AWARDED || id == MatchStatus.WO;
    }

    @Nullable
    private static Long metaWinner(MatchDetail fixture) {
        List<Team> participants = fixture.getParticipants();
        if (participants == null) {
            return null;
        }
        Long winner = null;
        for (Team team : participants) {
            TeamMeta meta = team == null ? null : team.getMeta();
            if (meta != null && meta.isWinner()) {
                if (winner != null) {
                    return null;
                }
                winner = team.getId();
            }
        }
        return winner;
    }

    @Nullable
    private static Integer totalGoals(List<MatchDetail> legs, @Nullable Long teamId) {
        Integer total = null;
        for (MatchDetail leg : legs) {
            Integer goals = goals(leg, CURRENT, teamId);
            if (goals != null) {
                total = (total == null ? 0 : total) + goals;
            }
        }
        return total;
    }

    @Nullable
    private static Integer penalties(List<MatchDetail> legs, @Nullable Long teamId) {
        for (int i = legs.size() - 1; i >= 0; i--) {
            Integer goals = goals(legs.get(i), PENALTY_SHOOTOUT, teamId);
            if (goals != null) {
                return goals;
            }
        }
        return null;
    }

    /** Goals of the team in one score of the match, matched by {@code participant_id} or by home/away. */
    @Nullable
    private static Integer goals(MatchDetail fixture, String description, @Nullable Long teamId) {
        List<Scores> scores = fixture.getScores();
        if (teamId == null || scores == null) {
            return null;
        }
        String location = locationOf(fixture, teamId);
        for (Scores score : scores) {
            if (score == null || score.getScore() == null || score.getScore().getGoals() == null
                    || !description.equalsIgnoreCase(score.getDescription())) {
                continue;
            }
            boolean sameTeam = score.getParticipantId() != null
                    ? teamId.equals(score.getParticipantId())
                    : location != null && location.equalsIgnoreCase(score.getScore().getParticipant());
            if (sameTeam) {
                return score.getScore().getGoals().intValue();
            }
        }
        return null;
    }

    @Nullable
    private static String locationOf(MatchDetail fixture, long teamId) {
        List<Team> participants = fixture.getParticipants();
        if (participants != null) {
            for (Team team : participants) {
                if (team != null && team.getMeta() != null && Long.valueOf(teamId).equals(team.getId())) {
                    return team.getMeta().getLocation();
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ options

    /** Immutable options of {@link #fromStages(List, Options)}. */
    public static final class Options {

        private static final Options DEFAULTS = new Options(null, true);

        private final Long startStageId;
        private final boolean includeEmptyRounds;

        private Options(Long startStageId, boolean includeEmptyRounds) {
            this.startStageId = startStageId;
            this.includeEmptyRounds = includeEmptyRounds;
        }

        /**
         * @return first round chosen automatically (the first round of the longest chain, ending
         *         at the last round with matches, in which every tie has a team coming from the
         *         round before) and rounds without matches included. The automatic first round is
         *         the Knockout Round Play-offs in the Champions League 2025/26 and Round 1 in the
         *         Copa del Rey 2025/26; use {@link #startingAt(long)} to start elsewhere (Round 2,
         *         or the preliminary round)
         */
        public static Options defaults() {
            return DEFAULTS;
        }

        /** @return a copy whose tree starts at that knock-out stage. */
        public Options startingAt(long stageId) {
            return new Options(stageId, includeEmptyRounds);
        }

        /** @return a copy that keeps ({@code true}, the default) or drops the rounds without matches. */
        public Options includeEmptyRounds(boolean include) {
            return new Options(startStageId, include);
        }

        /** @return the first stage of the tree, or null to choose it automatically. */
        @Nullable
        public Long getStartStageId() {
            return startStageId;
        }

        public boolean isIncludeEmptyRounds() {
            return includeEmptyRounds;
        }
    }
}
