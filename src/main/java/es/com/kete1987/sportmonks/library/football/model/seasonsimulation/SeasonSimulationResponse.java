package es.com.kete1987.sportmonks.library.football.model.seasonsimulation;

import com.google.gson.annotations.SerializedName;
import es.com.kete1987.sportmonks.library.common.model.ratelimit.RateLimit;
import es.com.kete1987.sportmonks.library.common.model.subscription.Subscription;

import java.util.List;
import es.com.kete1987.sportmonks.library.common.util.ModelCollections;

public class SeasonSimulationResponse {
    @SerializedName("data")
    private SeasonSimulation simulation;
    private List<Subscription> subscription;
    @SerializedName("rate_limit")
    private RateLimit rateLimit;
    private String timezone;

    public SeasonSimulationResponse() {
    }

    public SeasonSimulation getData() {
        return simulation;
    }

    public List<Subscription> getSubscription() {
        return ModelCollections.unmodifiable(subscription);
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public String getTimezone() {
        return timezone;
    }
}
