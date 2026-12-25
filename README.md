# Sportmonks Library

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=kete1987_sportmonks&metric=alert_status)](https://sonarcloud.io/summary/overall?id=kete1987_sportmonks)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=kete1987_sportmonks&metric=coverage)](https://sonarcloud.io/summary/overall?id=kete1987_sportmonks)
[![CI](https://github.com/kete1987/sportmonks/actions/workflows/ci.yml/badge.svg)](https://github.com/kete1987/sportmonks/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/es.com.kete1987/sportmonks.library)](https://central.sonatype.com/artifact/es.com.kete1987/sportmonks.library)

Java library (Java 11+) to access the [Sportmonks](https://sportmonks.com) football data API v3.

## Installation

```xml
<dependency>
    <groupId>es.com.kete1987</groupId>
    <artifactId>sportmonks.library</artifactId>
    <version>3.6.0</version>
</dependency>
```

## Quick Start

```java
SportMonksAPI api = new SportMonksAPI("YOUR_API_KEY");

// Optional: request data in a specific language
SportMonksAPI api = new SportMonksAPI("YOUR_API_KEY", "en");

// Optional: also convert date/time fields to a timezone (default is UTC).
// Use null for locale if you only want to set the timezone.
SportMonksAPI api = new SportMonksAPI("YOUR_API_KEY", "en", "Europe/Amsterdam");
```

The `timezone` is sent as the `timezone` query parameter on every request, so date/time
fields in the response are expressed in that zone. Accepted values are the identifiers
returned by `getAllTimezones()`.

All methods throw `IOException` and `SportMonksException`. `SportMonksException` covers both
non-2xx responses and bodies that cannot be parsed; `getStatusCode()`, `getErrorCode()` (the
Sportmonks `code`, e.g. 5007) and `getRateLimit()` give its details, and `getMessage()` keeps the
`"code - body"` format.

Timeouts, an `OkHttpClient` of your own and opt-in retries for 429 and 5xx are set with
`ClientOptions` (retries are off by default):

```java
ClientOptions options = ClientOptions.builder()
        .callTimeout(Duration.ofMinutes(2))
        .maxRetries(3)
        .build();
SportMonksAPI api = new SportMonksAPI("YOUR_API_KEY", null, null, options);
```

## Rate Limiting

Rate-limit headers are read automatically after each request:

```java
api.getAllContinents();
System.out.println(api.getRemainingRequests()); // "499"
System.out.println(api.getMaximumRequests());   // "500"
```

Both return `null` until the first request is made.

Sportmonks also reports rate limits **per entity** in the response body (Sportmonks scopes the
quota per `requested_entity`). These are captured automatically and accumulated across requests:

```java
api.getAllLeagues();
api.getTeamById(1);

RateLimit last = api.getLastRateLimit();          // the most recent call's rate_limit
System.out.println(last.getRemaining());          // e.g. 2999
System.out.println(last.getRequestedEntity());    // "team"

Map<String, RateLimit> byEntity = api.getRateLimitsByEntity();
System.out.println(byEntity.get("league").getRemaining()); // 2999
System.out.println(byEntity.get("team").getRemaining());   // 2999
```

`getLastRateLimit()` returns `null` and `getRateLimitsByEntity()` is empty until the first request.

## Request options: select, order, sortBy, filters (3.5.0+)

`withOptions(RequestOptions)` returns a view of the client (the facade or any sub-API) that adds
these parameters to every request, every page of a paginated list included. The view shares the
HTTP client and the rate-limit state; the original instance is left unchanged.

```java
RequestOptions latestFirst = RequestOptions.builder()
        .sortBy("starting_at")
        .order(RequestOptions.Order.DESC)
        .build();
List<MatchDetail> fixtures = api.withOptions(latestFirst).getAllFixtures(10);

// select: the other fields of the model come back null (id and relation keys are always sent)
Team team = api.withOptions(RequestOptions.builder().select("name", "image_path").build()).getTeamById(53);

// filters on an endpoint without a filters parameter; appended with ';' to a method's own filters
Player player = api.withOptions(RequestOptions.builder().filters("playerstatisticSeasons:1586").build())
        .getPlayerById(580, "statistics");
```

`sortBy` only accepts the fields each entity allows (`starting_at` on fixtures, `name` on leagues);
others, and any `sortBy` on standings, answer 400. See the `RequestOptions` Javadoc for the details.

## Usage Examples

### Fixtures

```java
// Today's matches
List<MatchDetail> today = api.getTodayMatches();

// Matches on a specific date
List<MatchDetail> matches = api.getMatchesByDate("2024-03-15", "participants", "scores");

// Date range
List<MatchDetail> range = api.getMatchesByDateRange("2024-03-13", "2024-03-14");

// Match detail with includes (default includes: venue, state, lineups, events,
// statistics, periods, participants, scores)
MatchDetail match = api.getMatchDetail("18545372");
MatchDetail match = api.getMatchDetail("18545372", "state", "participants", "scores");

// Live
List<MatchDetail> live = api.getLiveMatches("participants", "scores");
```

### Lineup positions and official formations (3.4.0+)

```java
MatchDetail match = api.getMatchDetail("18545372",
        "participants", "formations", "lineups", "lineups.details");
List<Formation> formations = match.getFormations();
for (LineUpData player : match.getLineupLocalTeam()) {
    String slot = player.getFormationField();       // e.g. "2:4", nullable
    Long order = player.getFormationPosition();    // nullable order within the eleven
    Long role = player.getDetailedPositionId();    // nullable detailed role ID
}
```

Join `LineUpData.getTeamId()` to `Formation.getParticipantId()` and the participants;
the API may return the away formation first. `getFormations()` returns an unmodifiable
list, null for an absent/null relation, and an empty list for an empty relation.
All `Formation` getters are nullable. Kotlin callers can use safe calls such as
`match.formations?.firstOrNull()?.formation` and `player.formationField?.split(":")`.

The library preserves `formation_field` literally, including unfamiliar formats.
`formation_position` is an order, not a jersey number or metric coordinate; position
IDs describe roles. Starters (`type_id=11`) and substitutes (`type_id=12`) retain API
order in the existing helpers. Drawing coordinates and home/away orientation belong
to the consuming app; these fields describe the initial lineup, not live tracking.
Keep `lineups.details` for captain detection; add `lineups.player` for optional player
photos/display names.

### Trends, predicted lineups and lineup metadata (3.6.0+)

Need a plan that includes them (Growth or higher); otherwise the API answers 403.

```java
// Cumulative team statistics minute by minute (same type ids as "statistics")
MatchDetail match = api.getMatchDetail("19732612", "trends");
List<Trend> all = match.getTrends();          // null when not requested
List<Trend> possession = match.getTrendSeries(teamId, StatisticsType.BALL_POSSESSION);
for (Trend t : possession) {
    Integer minute = t.getMinute();           // ordered; only minutes where the value changed
    Double value = t.getValue();              // can be decimal
}

// Predicted starting elevens, before the official lineup is out
MatchDetail next = api.getMatchDetail("19732596", "predictedLineups", "metadata", "participants");
List<LineUpData> predicted = next.getPredictedLineups();        // type_id LineUpType.PREDICTED
List<LineUpData> home = next.getPredictedLineupByTeamId(teamId);
Boolean confirmed = next.isLineupConfirmed();                   // metadata 572, null when unknown
String formation = next.getMetadataFormationByTeamId(teamId);   // metadata 159, e.g. "4-2-3-1"
```

`getTrendSeries` keeps the row with the highest id when the API sends several values for the
same minute (it does: e.g. two possession values in minute 5). The series is sparse: the API only
sends the minutes where the cumulative value changed (a team's shots can have about 10 rows in a
whole match), so to plot it keep the last value until the next minute (a step chart). Predicted lineups reuse
`LineUpData`, so the code that draws `lineups` works with them; they come in their own list and
never mix with `getLineups()`. The metadata helpers (`isLineupConfirmed`,
`getMetadataHomeFormation`, `getMetadataAwayFormation`, `getMetadataFormationByTeamId`) return
null when `metadata` was not requested or has no such entry; `MetadataType` holds the type ids.

### Filtering fixture includes (3.3.0+)

Fixtures, livescores, rounds and stages accept an additional overload with an explicit
`String[] includes` followed by a `String filters` expression. Existing varargs calls and
their default includes are unchanged. These overloads are also available on `FootballApi`.

```java
// Download only the captain detail (type 40), rather than every player statistic.
MatchDetail match = api.getMatchDetail("18545372",
        new String[]{"lineups.details"}, "lineupdetailTypes:40");
boolean captain = match.getLineups().get(0).isCaptain();

List<MatchDetail> range = api.getMatchesByDateRange("2023-04-15", "2023-04-16",
        new String[]{"lineups.details", "participants"},
        "lineupdetailTypes:40;fixtureLeagues:564");

// The same filter applies to nested fixtures in rounds and stages.
Round round = api.getRoundById(275911L,
        new String[]{"fixtures.lineups.details"}, "lineupdetailTypes:40");
Stage stage = api.getStageById(77458033L,
        new String[]{"fixtures.lineups.details"}, "lineupdetailTypes:40");

// Discover the exact, case-sensitive filter names supported by Sportmonks.
List<String> lineupFilters = api.getAllEntityFilters().get("lineupdetail");
// Includes "lineupdetailTypes".
```

Pass the expression without URL encoding: the client encodes it as one `filters` query
parameter. Separate filters with `;` and multiple IDs within a filter with `,`.
Null, empty or blank filters omit the parameter; null or empty includes omit `include`
rather than selecting the convenience method's defaults. Filters are retained across
automatic cursor and offset pagination.

`getAllEntityFilters()` uses the current `/v3/my/filters/entity` endpoint; the former
`/v3/core/filters/entities` path returns 404. The API confirms `lineupdetailTypes`
(lowercase `detail`), and captain details have type ID 40. See the
[fixture endpoint filters](https://docs.sportmonks.com/v3/endpoints-and-entities/endpoints/fixtures/get-all-fixtures)
and [statistics types](https://docs.sportmonks.com/v3/definitions/types/statistics/fixture-statistics).

The focused live regression tests require `SPORTMONKS_API_KEY` in the environment:
`mvn test -Pintegration -Dtest=FixtureFiltersIntegrationTest`. They are excluded from
the normal mock-server suite.

### Leagues & Seasons

```java
List<League>   leagues = api.getAllLeagues();
League         league  = api.getLeagueById(564L);
List<SeasonData> seasons = api.getSeasons();
SeasonData       season  = api.getSeasonById(13133L, "stages", "fixtures");
```

### Teams & Squads

```java
List<Team> teams = api.getTeamsBySeasonId(13133L);
Team       team  = api.getTeamById(676L, "sport", "country", "venue");
List<Team> found = api.searchTeams("Barcelona");

List<SquadPlayer> squad    = api.getSquadByTeam(676L, "player");
List<SquadPlayer> extended = api.getExtendedSquadByTeam(676L);
```

### Players, Coaches & Referees

```java
Player player = api.getPlayerById(14L, "statistics", "position");
Coach  coach  = api.getCoachById(1L, "nationality");
List<Referee> referees = api.getRefereesBySeason(13133L);
```

### Standings

```java
List<Standings> table    = api.getStandings("13133");
TreeMap<String, List<Standings>> cup = api.getStandingsCup("13133");
List<Standings> live     = api.getLiveStandingsByLeague(564L);
```

### Stages & Rounds

```java
List<Stage> stages = api.getStagesBySeasonId(12950L);
Stage       stage  = api.getStageById(77456L);
List<Round> rounds = api.getRoundsBySeasonId(13133L);
Round       round  = api.getRoundById(151251L);
```

### Knockout tree from the stages

`getBracketsBySeason` only has data for tournaments like the World Cup; it comes back empty for the
Champions League or the Copa del Rey. `KnockoutTree` builds the tree from the stages instead, with
no extra request: it links each tie to the ties its teams won in the previous round.

```java
List<Stage> stages = api.getStagesBySeasonId(25580L,
        "fixtures.participants", "fixtures.aggregate", "fixtures.scores");
KnockoutTree tree = KnockoutTree.fromStages(stages);

for (KnockoutRound round : tree.getRounds()) {          // play-offs ... final
    for (KnockoutTie tie : round.getTies()) {
        tie.getHomeTeam(); tie.getAwayTeam();          // home team of the first leg first
        tie.getHomeGoals(); tie.getAwayGoals();        // over both legs, extra time included
        tie.getWinner();                               // null while not decided
        tie.getHomeFrom(); tie.getAwayFrom();          // tie won in the previous round, or null
    }
}

// Start at another round, and drop the rounds that are not drawn yet
KnockoutTree.fromStages(stages, KnockoutTree.Options.defaults()
        .startingAt(77478291L)
        .includeEmptyRounds(false));
```

- Only knock-out stages (`type_id` 224) are rounds. By default the tree starts at the first round
  of the chain, ending at the last round with matches, in which every tie has a team coming from
  the round before (the play-offs in the Champions League, Round 1 in the Copa del Rey).
- Ties are grouped by `aggregate_id` or, without it, by the pair of teams. The Copa del Rey sends
  its two-legged preliminary round and semi-finals without aggregate.
- The winner is `aggregate.winner_participant_id`, `meta.winner` of a single match, or the goals
  over both legs. When they are level, `meta.winner` of the second leg counts only if it went to
  extra time or penalties (away goals are not applied: the tie stays undecided unless one of its
  teams plays the next round). Pairings are never guessed: a round without matches has no ties.

### Top Scorers

```java
// Default includes: season, player, type, participant
List<TopScoresPlayer> scorers = api.getTopScores("13133");
List<TopScoresPlayer> goals   = api.getTopScoresFiltered("13133", 52); // typeId 52 = goals
```

### Odds

```java
// Pre-match odds (filters cut the thousands of rows of a fixture: markets:, bookmakers:, WinningOdds)
List<Odd> odds       = api.getMatchOdds("19439629", new String[]{"market"}, "markets:" + MarketIds.FULLTIME_RESULT);
List<Odd> byMarket   = api.getMatchOddsByMarket("19439629", "57");
List<Odd> byBookmaker = api.getMatchOddsByBookmaker("19439629", "2");

// Markets and bookmakers
List<Market>    markets   = api.getAllMarkets();
List<Bookmaker> bookmakers = api.getAllBookmakers();

// Inplay
List<Odd> inplay = api.getInplayOddsByFixture(19439629L);

// Premium feeds
List<Odd> premium = api.getPremiumPreMatchOddsByFixture(19439629L);
```

### Predictions & Value Bets

```java
List<Probability>    probs  = api.getProbabilitiesByFixture(19439629L);
List<ValueBet>       bets   = api.getValueBetsByFixture(19439629L);
List<Predictability> pred   = api.getPredictabilityByLeague(564L);
```

### Season simulator (3.7.0+)

How a league season will finish, simulated by Sportmonks once a day. Only for the current season of the
Premier League, Eredivisie, Bundesliga, Ligue 1, Serie A, Liga Portugal and La Liga; both methods return
`null` when there is no simulation. The endpoints are in beta on every default plan until 2027-03-01, and
part of the Advanced Predictions packages afterwards.

```java
SeasonSimulation sim = api.getSeasonSimulation(27965L, "participants");   // also "season", "league"
SeasonSimulationTeam best = sim.getTeams().get(0);                        // sorted by projected points
double champion = best.getPositionProbabilities().get(1);                 // 0..1, keyed by position
double top4     = best.getCumulativePositionProbabilities().get(4);       // 4th or better
double points   = best.getProjectedPoints().getExpected();                // also getLower(), getUpper()
double toWin    = sim.getPointsByPosition().get(1).getExpected();         // points it usually takes

// As it stood on a UTC day (the newest one made on or before it), from 2026-12-08 onwards
SeasonSimulation before = api.getSeasonSimulationByDate(27965L, "2026-12-23");
```

### Expected Goals (XG)

```java
List<ExpectedGoal> xgFixture = api.getExpectedGoalsByFixture();  // expected/fixtures
List<ExpectedGoal> xgLineup  = api.getExpectedGoalsByLineup();   // expected/lineups
```

### Statistics & Schedules

```java
// one entry per season; the values are in getDetails() (type id + value)
List<SeasonStatistic> stats = api.getSeasonStatistics(SeasonStatisticEntity.TEAMS, 676L);
// one entry per stage, with its rounds and their fixtures
List<Schedule> schedule     = api.getSchedulesBySeason(13133L);
```

### Transfers

```java
List<Transfer>       latest   = api.getLatestTransfers("player", "toTeam", "fromTeam");
List<Transfer>       byTeam   = api.getTransfersByTeam(676L);
List<TransferRumour> rumours  = api.getTransferRumoursByTeam(676L);
```

### Expected transfer values (3.7.0+)

Estimated transfer value of a player (sETV), in euros, with a low and a high end and one value per month since
January 2026. It is a paid Sportmonks add-on, in beta for selected customers until 2027-03-01: without it the
API answers 403, also to any request that asks for the `expectedTransferValue` include. The model follows the
documentation and has not been validated with real responses yet.

```java
List<ExpectedTransferValue> top     = api.getAllExpectedTransferValues(50, "player");      // highest first
List<ExpectedTransferValue> history = api.getExpectedTransferValuesByPlayer(37656179L);    // newest month first

Player player = api.getPlayerById(37656179L, "expectedTransferValue");
ExpectedTransferValue current = player.getExpectedTransferValue();   // null when the player has no value
```

Always pass a limit to `getAllExpectedTransferValues`: the full list has more than 75,000 players.

### Venues, TV Stations & Rivals

```java
List<Venue>     venues  = api.getVenues("13133");
List<TvStation> tv      = api.getTvStationsByFixture(19439629L);
List<Rival>     rivals  = api.getRivalsByTeam(676L);
```

### News

```java
List<NewsArticle> preMatch  = api.getAllPreMatchNews();
List<NewsArticle> postMatch = api.getAllPostMatchNews();
List<NewsArticle> upcoming  = api.getPreMatchNewsForUpcoming();
```

### Core — Geography

```java
List<Continent> continents = api.getAllContinents();
List<Country>   countries  = api.getAllCountries();
List<Country>   found      = api.searchCountries("Spain");
List<Region>    regions    = api.getAllRegions();
List<City>      cities     = api.searchCities("Madrid");
```

### MySportmonks

```java
List<MyLeague>  leagues = api.getMyLeagues();
List<MyUsage>   usage   = api.getMyUsage(100);   // newest 100 rows; getMyUsage() reads every page
```

## Advanced: Sub-API Access

`SportMonksAPI` is a facade. Each domain is also available as an independent class for cases where you only need one area:

```java
FootballApi    football    = new FootballApi("YOUR_API_KEY");
OddsApi        odds        = new OddsApi("YOUR_API_KEY");
PredictionsApi predictions = new PredictionsApi("YOUR_API_KEY");
CoreApi        core        = new CoreApi("YOUR_API_KEY");

// Or via the facade:
football = api.getFootball();
odds     = api.getOdds();
```

## Full Method Reference

### Fixtures / Livescores
`getTodayMatches` · `getTodayMatchesFiltered` · `getLiveMatches` · `getLatestUpdatedLivescores` ·
`getAllFixtures` · `getMatchesByDate` · `getMatchesByDateRange` · `getMatchesByDateRangeForTeam` · `getMatchesByMultipleIDs` ·
`getFixturesByHeadToHead` · `searchFixtures` · `getLatestUpdatedFixtures` ·
`getUpcomingFixturesByMarket` · `getUpcomingFixturesByTvStation` · `getPastFixturesByTvStation` · `getMatchDetail`

### Leagues
`getAllLeagues` · `getLeagueById` · `getLiveLeagues` · `getLeaguesByDate` · `getLeaguesByCountry` ·
`searchLeagues` · `getLeaguesByTeam` · `getCurrentLeaguesByTeam`

### Seasons
`getSeasons` · `getSeasonById` · `getSeasonsByTeam` · `searchSeasons` · `getBracketsBySeason`

### Stages
`getAllStages` · `getStagesBySeasonId` · `getStageById` · `searchStages` · knockout tree: `KnockoutTree.fromStages` (no request)

### Rounds
`getAllRounds` · `getRoundsBySeasonId` · `getRoundById` · `searchRounds`

### States
`getAllStates` · `getStateById`

### Teams
`getAllTeams` · `getTeamsBySeasonId` · `getTeamsByCountry` · `getTeamById` · `searchTeams`

### Squads
`getSquadByTeam` · `getExtendedSquadByTeam` · `getSquadBySeasonAndTeam`

### Players
`getAllPlayers` · `getPlayerById` · `getPlayersByCountry` · `searchPlayers` · `getLatestUpdatedPlayers`

### Coaches
`getAllCoaches` · `getCoachById` · `getCoachesByCountry` · `searchCoaches` · `getLatestUpdatedCoaches`

### Referees
`getAllReferees` · `getRefereeById` · `getRefereesByCountry` · `getRefereesBySeason` · `searchReferees`

### Standings
`getStandings` · `getStandingsCup` · `getAllStandings` · `getStandingsByRound` ·
`getStandingCorrectionsBySeason` · `getLiveStandingsByLeague` · `getGroupedStandingsByRound`

### Top Scorers
`getTopScores` · `getTopScoresFiltered` · `getTopScoresByStage`

### Statistics
`getSeasonStatistics` · `getStatsByStage` · `getStatsByRound`

### Schedules
`getSchedulesBySeason` · `getSchedulesByTeam` · `getSchedulesBySeasonAndTeam`

### Transfers
`getAllTransfers` · `getTransferById` · `getLatestTransfers` · `getTransfersByDateRange` ·
`getTransfersByTeam` · `getTransfersByPlayer`

### Expected Transfer Values
`getAllExpectedTransferValues` · `getExpectedTransferValuesByPlayer`

### Transfer Rumours
`getAllTransferRumours` · `getTransferRumourById` · `getTransferRumoursByDateRange` ·
`getTransferRumoursByTeam` · `getTransferRumoursByPlayer` · `getTransferRumoursConfig`

### Rivals
`getAllRivals` · `getRivalsByTeam`

### Commentaries
`getAllCommentaries` · `getCommentaryByFixture`

### TV Stations
`getAllTvStations` · `getTvStationById` · `getTvStationsByFixture`

### Venues
`getVenues` · `getAllVenues` · `getVenueById` · `searchVenues`

### Match Facts *(beta)*
`getAllMatchFacts` · `getMatchFactsByFixture` · `getMatchFactsByDateRange` · `getMatchFactsByLeague`

### Team of the Week *(beta)*
`getAllTeamsOfTheWeek` · `getTeamOfTheWeekByRound` · `getLatestTeamOfTheWeekByLeague`

### Team Rankings *(beta)*
`getAllTeamRankings` · `getTeamRankingsByTeam` · `getTeamRankingsByDate`

### Expected Lineups *(beta)*
`getExpectedLineupByTeam` · `getExpectedLineupsByPlayer`

### Odds: Pre-match
`getAllPreMatchOdds` · `getLatestPreMatchOdds` · `getMatchOdds` · `getMatchOddsByMarket` · `getMatchOddsByBookmaker`

### Odds: Markets
`getAllMarkets` · `getPremiumMarkets` · `getMarketById` · `searchMarkets`

### Odds: Bookmakers
`getAllBookmakers` · `getPremiumBookmakers` · `getBookmakersByFixture` · `getBookmakerById` · `searchBookmakers` ·
`getBookmakerMappingsByFixture`

### Odds: Inplay
`getAllInplayOdds` · `getInplayOddsByFixture` · `getInplayOddsByFixtureAndBookmaker` ·
`getInplayOddsByFixtureAndMarket` · `getLastUpdatedInplayOdds`

### Odds: Premium
`getAllPremiumOdds` · `getPremiumPreMatchOddsByFixture` · `getPremiumPreMatchOddsByFixtureAndBookmaker` ·
`getPremiumPreMatchOddsByFixtureAndMarket` · `getLastUpdatedPremiumPreMatchOdds` · `getPremiumOddsHistory` ·
`getLastUpdatedPremiumOddsHistory`

Every odds method also takes `String[] includes` and `String filters`. Id constants: `MarketIds` (markets)
and `LineupDetailType` (the `lineupdetailTypes` filter).

### Predictions
`getAllProbabilities` · `getPredictabilityByLeague` · `getProbabilitiesByFixture` ·
`getAllValueBets` · `getValueBetsByFixture`

### Season simulations
`getSeasonSimulation` · `getSeasonSimulationByDate`

### Expected Goals (XG)
`getExpectedGoalsByFixture` · `getExpectedGoalsByLineup`

### News
`getAllPreMatchNews` · `getPreMatchNewsBySeason` · `getPreMatchNewsForUpcoming` ·
`getAllPostMatchNews` · `getPostMatchNewsBySeason`

### Core — Geography
`getAllContinents` · `getContinentById` · `getAllCountries` · `getCountryById` · `searchCountries` ·
`getAllRegions` · `getRegionById` · `searchRegions` · `getAllCities` · `getCityById` · `searchCities`

### Core — Metadata
`getAllTypes` · `getTypeById` · `getTypesByEntity` · `getAllTypeEntities` · `getAllTimezones` · `getAllEntityFilters`

### MySportmonks
`getMyLeagues` · `getMyResources` · `getMyEnrichments` · `getMyUsage`

---

See the [Sportmonks API documentation](https://docs.sportmonks.com/football) for details on includes and parameters.

## Upgrading from a previous version

See [MIGRATION.md](MIGRATION.md) for a full list of breaking changes, renamed methods, and model package updates.

## Authors
Iván Morales
