package es.com.kete1987.sportmonks.library.football.util;

public class LineUpType {
    public static final int LINEUP = 11; // Indicates whether the player is in the starting lineup.
    public static final int BENCH = 12; // Indicates whether the player is on the bench.
    public static final int SIDELINED = 13; // Indicates whether the player is not in the playing squad.
    /**
     * Type of every row of the {@code predictedLineups} include: a player of the predicted starting
     * eleven. The rows come from {@code MatchDetail.getPredictedLineups()}, never from {@code lineups}.
     */
    public static final int PREDICTED = 111384;
}
