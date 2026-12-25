package es.com.kete1987.sportmonks.library.football.model.expectedtransfervalue;

import com.google.gson.annotations.SerializedName;
import es.com.kete1987.sportmonks.library.football.model.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Sportmonks Expected Transfer Value (sETV) of a player in one month: an estimate of what the player
 * is worth on the transfer market, with a low and a high end. It is not a fee prediction: according to
 * Sportmonks about 60% of the actual fees fall between {@link #getLowValue()} and {@link #getHighValue()}.
 *
 * <p><b>Not validated against real responses</b>: modelled from the documentation, because the test
 * subscription has no access to sETV (403).</p>
 *
 * Every field may be absent or null in an API response.
 */
public class ExpectedTransferValue {
    @Nullable
    @SerializedName("player_id")
    private Long playerId;
    @Nullable
    private String month;
    @Nullable
    @SerializedName("as_of_date")
    private String asOfDate;
    @Nullable
    @SerializedName("low_value")
    private Long lowValue;
    @Nullable
    private Long value;
    @Nullable
    @SerializedName("high_value")
    private Long highValue;
    @Nullable
    private String currency;
    @Nullable
    @SerializedName("carried_forward")
    private Boolean carriedForward;
    @Nullable
    private Player player;

    /** @return the player ID, or null when unavailable. */
    @Nullable
    public Long getPlayerId() {
        return playerId;
    }

    /** @return the month of the value ({@code YYYY-MM}); there is one value per player and month. */
    @Nullable
    public String getMonth() {
        return month;
    }

    /** @return the date of the club match the value is based on ({@code YYYY-MM-DD}), or null when unavailable. */
    @Nullable
    public String getAsOfDate() {
        return asOfDate;
    }

    /** @return the low end of the estimate, in {@link #getCurrency()}, or null when unavailable. */
    @Nullable
    public Long getLowValue() {
        return lowValue;
    }

    /** @return the estimated transfer value, in {@link #getCurrency()}, or null when unavailable. */
    @Nullable
    public Long getValue() {
        return value;
    }

    /** @return the high end of the estimate, in {@link #getCurrency()}, or null when unavailable. */
    @Nullable
    public Long getHighValue() {
        return highValue;
    }

    /** @return the currency of the three values (documented as always {@code EUR}), or null when unavailable. */
    @Nullable
    public String getCurrency() {
        return currency;
    }

    /**
     * @return true when the month has no new value and the last one is repeated;
     * {@link #getAsOfDate()} then keeps the date of the match it comes from. Null when unavailable.
     */
    @Nullable
    public Boolean isCarriedForward() {
        return carriedForward;
    }

    /** @return the player, or null if the {@code player} include is absent. */
    @Nullable
    public Player getPlayer() {
        return player;
    }
}
