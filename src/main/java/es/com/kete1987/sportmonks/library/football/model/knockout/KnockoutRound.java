package es.com.kete1987.sportmonks.library.football.model.knockout;

import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/** One knock-out round (a stage with {@code type_id} 224) of a {@link KnockoutTree}. */
public final class KnockoutRound {

    private final long stageId;
    private final String name;
    private final Long sortOrder;
    private final List<KnockoutTie> ties;

    KnockoutRound(long stageId, String name, Long sortOrder, List<KnockoutTie> ties) {
        this.stageId = stageId;
        this.name = name;
        this.sortOrder = sortOrder;
        this.ties = Collections.unmodifiableList(ties);
    }

    public long getStageId() {
        return stageId;
    }

    @Nullable
    public String getName() {
        return name;
    }

    @Nullable
    public Long getSortOrder() {
        return sortOrder;
    }

    /** @return the ties, ordered by the kick-off of their first match. Empty while the round is not drawn. */
    public List<KnockoutTie> getTies() {
        return ties;
    }

    /** @return true when the round has no matches yet (not drawn). */
    public boolean isEmpty() {
        return ties.isEmpty();
    }

    @Override
    public String toString() {
        return "KnockoutRound{" + stageId + ", " + name + ", ties=" + ties.size() + '}';
    }
}
