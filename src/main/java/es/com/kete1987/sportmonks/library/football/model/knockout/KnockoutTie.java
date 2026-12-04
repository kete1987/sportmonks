package es.com.kete1987.sportmonks.library.football.model.knockout;

import es.com.kete1987.sportmonks.library.football.model.match.MatchDetail;
import es.com.kete1987.sportmonks.library.football.model.stage.StageAggregate;
import es.com.kete1987.sportmonks.library.football.model.team.Team;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * One tie of a {@link KnockoutRound}: a single match or the legs of a two-legged tie, built by
 * {@link KnockoutTree#fromStages(List)}.
 *
 * <p>Home and away are the home and away teams of the first leg, the same order the API uses in
 * {@link StageAggregate#getName()} and {@link StageAggregate#getResult()}.</p>
 */
public final class KnockoutTie {

    private final long id;
    private final Long aggregateId;
    private final StageAggregate aggregate;
    private final List<MatchDetail> fixtures;
    private final Team homeTeam;
    private final Team awayTeam;
    private final Integer homeGoals;
    private final Integer awayGoals;
    private final Integer homePenalties;
    private final Integer awayPenalties;
    private final String resultInfo;
    private Long winnerId;
    private KnockoutTie homeFrom;
    private KnockoutTie awayFrom;

    @SuppressWarnings("java:S107") // package-private constructor used only by KnockoutTree
    KnockoutTie(long id, Long aggregateId, StageAggregate aggregate, List<MatchDetail> fixtures,
                Team homeTeam, Team awayTeam, Integer homeGoals, Integer awayGoals,
                Integer homePenalties, Integer awayPenalties, String resultInfo, Long winnerId) {
        this.id = id;
        this.aggregateId = aggregateId;
        this.aggregate = aggregate;
        this.fixtures = Collections.unmodifiableList(fixtures);
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.homeGoals = homeGoals;
        this.awayGoals = awayGoals;
        this.homePenalties = homePenalties;
        this.awayPenalties = awayPenalties;
        this.resultInfo = resultInfo;
        this.winnerId = winnerId;
    }

    /** @return the {@code aggregate_id} of the tie, or the id of its first match when it has none. */
    public long getId() {
        return id;
    }

    /** @return the {@code aggregate_id}, or null for single matches and ties the API sends without one. */
    @Nullable
    public Long getAggregateId() {
        return aggregateId;
    }

    /** @return the aggregate (include {@code fixtures.aggregate}), or null when the API sends none. */
    @Nullable
    public StageAggregate getAggregate() {
        return aggregate;
    }

    /** @return the matches of the tie in playing order: one, or both legs. Never null. */
    public List<MatchDetail> getFixtures() {
        return fixtures;
    }

    /** @return true when the tie has more than one match. */
    public boolean isTwoLegged() {
        return fixtures.size() > 1;
    }

    /**
     * @return the home team of the first leg (its {@code meta} refers to that match), or null when
     *         the match has no participants yet
     */
    @Nullable
    public Team getHomeTeam() {
        return homeTeam;
    }

    /** @return the away team of the first leg, or null when the match has no participants yet. */
    @Nullable
    public Team getAwayTeam() {
        return awayTeam;
    }

    @Nullable
    public Long getHomeTeamId() {
        return homeTeam == null ? null : homeTeam.getId();
    }

    @Nullable
    public Long getAwayTeamId() {
        return awayTeam == null ? null : awayTeam.getId();
    }

    /**
     * @return goals of the home team over all the matches (score {@code CURRENT}, extra time
     *         included, penalty shootout excluded), or null when no match carries scores
     */
    @Nullable
    public Integer getHomeGoals() {
        return homeGoals;
    }

    /** @return goals of the away team over all the matches, or null when no match carries scores. */
    @Nullable
    public Integer getAwayGoals() {
        return awayGoals;
    }

    /** @return penalty shootout goals of the home team, or null when there was no shootout. */
    @Nullable
    public Integer getHomePenalties() {
        return homePenalties;
    }

    /** @return penalty shootout goals of the away team, or null when there was no shootout. */
    @Nullable
    public Integer getAwayPenalties() {
        return awayPenalties;
    }

    /** @return {@code result_info} of the last match ("X won after penalties."), or null. */
    @Nullable
    public String getResultInfo() {
        return resultInfo;
    }

    /** @return the id of the team that went through, or null when it is not known yet. */
    @Nullable
    public Long getWinnerId() {
        return winnerId;
    }

    /** @return the team that went through, or null when it is not known yet. */
    @Nullable
    public Team getWinner() {
        if (winnerId == null) {
            return null;
        }
        if (homeTeam != null && winnerId.equals(homeTeam.getId())) {
            return homeTeam;
        }
        if (awayTeam != null && winnerId.equals(awayTeam.getId())) {
            return awayTeam;
        }
        return null;
    }

    /** @return true when the team that went through is known. */
    public boolean isDecided() {
        return winnerId != null;
    }

    /**
     * @return the tie of the previous round the home team won, or null when the team enters the
     *         competition in this round (or this is the first round of the tree)
     */
    @Nullable
    public KnockoutTie getHomeFrom() {
        return homeFrom;
    }

    /**
     * @return the tie of the previous round the away team won, or null when the team enters the
     *         competition in this round (or this is the first round of the tree)
     */
    @Nullable
    public KnockoutTie getAwayFrom() {
        return awayFrom;
    }

    boolean involves(Long teamId) {
        return teamId != null && (teamId.equals(getHomeTeamId()) || teamId.equals(getAwayTeamId()));
    }

    void setWinnerId(Long winnerId) {
        this.winnerId = winnerId;
    }

    void setHomeFrom(KnockoutTie homeFrom) {
        this.homeFrom = homeFrom;
    }

    void setAwayFrom(KnockoutTie awayFrom) {
        this.awayFrom = awayFrom;
    }

    @Override
    public String toString() {
        String home = homeTeam == null ? "?" : homeTeam.getName();
        String away = awayTeam == null ? "?" : awayTeam.getName();
        return "KnockoutTie{" + id + ", " + home + " vs " + away + ", winner=" + winnerId + '}';
    }
}
