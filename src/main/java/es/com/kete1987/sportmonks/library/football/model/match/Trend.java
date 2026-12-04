package es.com.kete1987.sportmonks.library.football.model.match;

import com.google.gson.annotations.SerializedName;
import org.jetbrains.annotations.Nullable;

/**
 * One row of the fixture {@code trends} include: the cumulative value of a team statistic at a
 * given minute. {@link #getTypeId()} uses the same type ids as the {@code statistics} include
 * (see {@link es.com.kete1987.sportmonks.library.football.util.StatisticsType}), e.g. 45 ball
 * possession or 42 shots.
 *
 * <p>The API can send several rows for the same team, type and minute (the value was updated within
 * that minute); the one with the highest {@link #getId()} is the latest. The first half can end at
 * minute 45 and the second one start at 45 as well. {@link MatchDetail#getTrendSeries(long, long)}
 * orders a series and keeps the latest row of each minute.</p>
 *
 * <p>Rows only exist for the minutes where the value changed: a value holds until the next row of
 * the same team and type. The value does not always grow: in real data it sometimes goes down (e.g.
 * passes, type 80), so do not assume the series is monotonic.</p>
 *
 * Every field may be absent or null in an API response.
 */
public class Trend {
    @Nullable
    private Long id;
    @Nullable
    @SerializedName("fixture_id")
    private Long fixtureId;
    @Nullable
    @SerializedName("participant_id")
    private Long participantId;
    @Nullable
    @SerializedName("type_id")
    private Long typeId;
    @Nullable
    @SerializedName("period_id")
    private Long periodId;
    @Nullable
    private Double value;
    @Nullable
    private Integer minute;

    /** @return the trend record ID (it grows over time), or null when unavailable. */
    @Nullable
    public Long getId() {
        return id;
    }

    /** @return the fixture ID, or null when unavailable. */
    @Nullable
    public Long getFixtureId() {
        return fixtureId;
    }

    /** @return the team the value belongs to, or null when unavailable. */
    @Nullable
    public Long getParticipantId() {
        return participantId;
    }

    /** @return the statistic type ID (same ids as {@code statistics}), or null when unavailable. */
    @Nullable
    public Long getTypeId() {
        return typeId;
    }

    /** @return the period (half) the minute belongs to, or null when unavailable. */
    @Nullable
    public Long getPeriodId() {
        return periodId;
    }

    /** @return the cumulative value at {@link #getMinute()}; it can be decimal. Null when unavailable. */
    @Nullable
    public Double getValue() {
        return value;
    }

    /** @return the match minute of the value, or null when unavailable. */
    @Nullable
    public Integer getMinute() {
        return minute;
    }
}
