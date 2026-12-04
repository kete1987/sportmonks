package es.com.kete1987.sportmonks.library.football.util;

/**
 * Type ids of the fixture {@code metadata} include that {@code MatchDetail} reads with typed helpers
 * (see {@link es.com.kete1987.sportmonks.library.football.model.match.FixtureMetadata#getTypeId()}).
 * Values checked against real responses and {@code /v3/core/types}.
 */
public final class MetadataType {
    /** {@code {"home": "4-2-3-1", "away": "4-4-2"}}: formation of each team. */
    public static final int FORMATION = 159;
    /** {@code {"confirmed": true|false}}: whether the official lineup has been confirmed. */
    public static final int LINEUP_CONFIRMED = 572;

    private MetadataType() {
        // constants holder
    }
}
