package es.com.kete1987.sportmonks.library;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import es.com.kete1987.sportmonks.library.common.util.SportMonksException;
import es.com.kete1987.sportmonks.library.football.model.knockout.KnockoutRound;
import es.com.kete1987.sportmonks.library.football.model.knockout.KnockoutTie;
import es.com.kete1987.sportmonks.library.football.model.knockout.KnockoutTree;
import es.com.kete1987.sportmonks.library.football.model.stage.Stage;
import es.com.kete1987.sportmonks.library.football.util.MatchStatus;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link KnockoutTree} against two real responses of {@code stages/seasons/{id}} with
 * {@code fixtures.participants}, {@code fixtures.aggregate} and {@code fixtures.scores}, trimmed to
 * the fields the tree reads: Champions League 2025/26 (season 25580) and Copa del Rey 2025/26
 * (season 26557).
 */
class KnockoutTreeTest extends BaseApiTest {

    private static final String UCL = "knockout_stages_ucl_25580.json";
    private static final String COPA = "knockout_stages_copa_26557.json";
    private static final String[] INCLUDES = {"fixtures.participants", "fixtures.aggregate", "fixtures.scores"};

    private static final long UCL_PLAYOFFS = 77480367L;
    private static final long UCL_LEAGUE_STAGE = 77478049L;
    private static final long COPA_PRELIMINARY = 77478291L;
    private static final long COPA_ROUND_1 = 77478639L;

    // ------------------------------------------------------------------ Champions League

    @Test
    void championsLeague_requestsTheStagesOfTheSeasonOnce() throws Exception {
        enqueue(UCL);

        KnockoutTree.fromStages(api.getStagesBySeasonId(25580, INCLUDES));

        RecordedRequest request = server.takeRequest();
        assertTrue(request.getPath().contains("stages/seasons/25580"));
        assertTrue(request.getPath().contains("include=fixtures.participants"));
        assertEquals(1, server.getRequestCount());
    }

    @Test
    void championsLeague_hasFiveRoundsFromTheKnockoutPlayoffs() throws Exception {
        KnockoutTree tree = load(UCL);

        assertEquals(Arrays.asList("Knockout Round Play-offs", "8th Finals", "Quarter-finals", "Semi-finals", "Final"),
                names(tree));
        assertEquals(Arrays.asList(8, 8, 4, 2, 1), tieCounts(tree));
        assertEquals(UCL_PLAYOFFS, tree.getRounds().get(0).getStageId());
        assertNull(tree.getRound(UCL_LEAGUE_STAGE), "league and qualifying stages stay out");
        for (KnockoutTie tie : tree.getRounds().get(0).getTies()) {
            assertNull(tie.getHomeFrom());
            assertNull(tie.getAwayFrom());
        }
    }

    @Test
    void championsLeague_everyRoundOf16TieHasExactlyOnePlayoffWinner() throws Exception {
        KnockoutTree tree = load(UCL);
        KnockoutRound playoffs = tree.getRounds().get(0);
        Set<KnockoutTie> parents = Collections.newSetFromMap(new IdentityHashMap<>());

        for (KnockoutTie tie : tree.getRounds().get(1).getTies()) {
            boolean fromHome = tie.getHomeFrom() != null;
            assertTrue(fromHome ^ tie.getAwayFrom() != null, tie + " should have exactly one parent");
            KnockoutTie parent = fromHome ? tie.getHomeFrom() : tie.getAwayFrom();
            Long team = fromHome ? tie.getHomeTeamId() : tie.getAwayTeamId();
            assertTrue(playoffs.getTies().contains(parent));
            assertEquals(team, parent.getWinnerId());
            parents.add(parent);
        }
        assertEquals(8, parents.size(), "each play-off winner feeds one tie");
    }

    @Test
    void championsLeague_fromQuarterFinalsBothTeamsComeFromThePreviousRound() throws Exception {
        KnockoutTree tree = load(UCL);

        for (KnockoutRound round : tree.getRounds().subList(2, 5)) {
            for (KnockoutTie tie : round.getTies()) {
                assertNotNull(tie.getHomeFrom(), tie.toString());
                assertNotNull(tie.getAwayFrom(), tie.toString());
                assertEquals(tie.getHomeTeamId(), tie.getHomeFrom().getWinnerId());
                assertEquals(tie.getAwayTeamId(), tie.getAwayFrom().getWinnerId());
            }
        }
        KnockoutTie fin = finalTie(tree);
        assertEquals(1 + 2 + 4 + 8 + 8, reachable(fin), "the whole tree hangs from the final");
    }

    @Test
    void championsLeague_finalIsWonByPsgOnPenalties() throws Exception {
        KnockoutTie fin = finalTie(load(UCL));

        assertEquals("Paris Saint Germain", fin.getHomeTeam().getName());
        assertEquals("Arsenal", fin.getAwayTeam().getName());
        assertEquals("Paris Saint Germain", fin.getWinner().getName());
        assertEquals(fin.getHomeTeamId(), fin.getWinnerId());
        assertFalse(fin.isTwoLegged());
        assertNull(fin.getAggregateId());
        assertEquals(fin.getFixtures().get(0).getId().longValue(), fin.getId());
        assertEquals(Integer.valueOf(1), fin.getHomeGoals());
        assertEquals(Integer.valueOf(1), fin.getAwayGoals());
        assertEquals(Integer.valueOf(4), fin.getHomePenalties());
        assertEquals(Integer.valueOf(3), fin.getAwayPenalties());
        assertEquals("Paris Saint Germain won after penalties.", fin.getResultInfo());
    }

    @Test
    void championsLeague_twoLeggedTiesUseTheAggregate() throws Exception {
        KnockoutTree tree = load(UCL);

        for (KnockoutRound round : tree.getRounds().subList(0, 4)) {
            for (KnockoutTie tie : round.getTies()) {
                assertTrue(tie.isTwoLegged());
                assertNotNull(tie.getAggregate());
                assertEquals(tie.getAggregateId().longValue(), tie.getId());
                assertEquals(tie.getAggregate().getWinnerParticipantId(), tie.getWinnerId());
                assertEquals(tie.getAggregate().getResult(), tie.getHomeGoals() + "-" + tie.getAwayGoals(),
                        "aggregate.result is read from the first-leg home team");
                assertEquals("1/2", tie.getFixtures().get(0).getLeg());
                assertEquals("2/2", tie.getFixtures().get(1).getLeg());
            }
        }
        KnockoutTie realBayern = tieByTeams(tree, "Real Madrid", "FC Bayern München");
        assertEquals("FC Bayern München", realBayern.getWinner().getName());
        assertEquals(Integer.valueOf(4), realBayern.getHomeGoals());
        assertEquals(Integer.valueOf(6), realBayern.getAwayGoals());
    }

    // ------------------------------------------------------------------ Copa del Rey

    @Test
    void copa_linksEverythingFromRound2AndStartsAtRound1() throws Exception {
        KnockoutTree tree = load(COPA);

        assertEquals(Arrays.asList("Round 1", "Round 2", "16th Finals", "8th Finals", "Quarter-finals",
                "Semi-finals", "Final"), names(tree));
        assertEquals(Arrays.asList(56, 28, 16, 8, 4, 2, 1), tieCounts(tree));
        assertEquals(COPA_ROUND_1, tree.getRounds().get(0).getStageId());
        for (KnockoutRound round : tree.getRounds().subList(1, 7)) {
            for (KnockoutTie tie : round.getTies()) {
                assertTrue(tie.getHomeFrom() != null || tie.getAwayFrom() != null, tie.toString());
            }
        }
        assertEquals(1 + 2 + 4 + 8 + 16 + 28 + 56, reachable(finalTie(tree)));
    }

    @Test
    void copa_round2TeamsAllComeFromRound1() throws Exception {
        KnockoutTree tree = load(COPA);

        for (KnockoutTie tie : tree.getRounds().get(1).getTies()) {
            assertNotNull(tie.getHomeFrom(), tie.toString());
            assertNotNull(tie.getAwayFrom(), tie.toString());
        }
    }

    @Test
    void copa_supercopaTeamsEnterIn16thFinalsWithoutParent() throws Exception {
        KnockoutRound r32 = load(COPA).getRounds().get(2);
        Set<String> entering = new HashSet<>();

        for (KnockoutTie tie : r32.getTies()) {
            if (tie.getHomeFrom() == null) {
                entering.add(tie.getHomeTeam().getName());
            }
            if (tie.getAwayFrom() == null) {
                entering.add(tie.getAwayTeam().getName());
            }
            assertFalse(tie.getHomeFrom() == null && tie.getAwayFrom() == null, tie.toString());
        }
        assertEquals(new HashSet<>(Arrays.asList("FC Barcelona", "Atlético de Madrid", "Real Madrid", "Athletic Club")),
                entering);
    }

    @Test
    void copa_semiFinalsArePairedWithoutAggregate() throws Exception {
        KnockoutRound semis = load(COPA).getRounds().get(5);

        for (KnockoutTie tie : semis.getTies()) {
            assertTrue(tie.isTwoLegged());
            assertNull(tie.getAggregate());
            assertNull(tie.getAggregateId());
            assertEquals(tie.getFixtures().get(0).getId().longValue(), tie.getId());
        }
        KnockoutTie atletiBarca = semis.getTies().stream()
                .filter(t -> "Atlético de Madrid".equals(t.getHomeTeam().getName())).findFirst().orElseThrow(AssertionError::new);
        assertEquals("FC Barcelona", atletiBarca.getAwayTeam().getName());
        assertEquals(Integer.valueOf(4), atletiBarca.getHomeGoals());
        assertEquals(Integer.valueOf(3), atletiBarca.getAwayGoals());
        assertEquals("Atlético de Madrid", atletiBarca.getWinner().getName(),
                "the second leg (Barça 3-0) does not decide the tie");
    }

    @Test
    void copa_finalIsWonByRealSociedadOnPenalties() throws Exception {
        KnockoutTie fin = finalTie(load(COPA));

        assertEquals("Atlético de Madrid", fin.getHomeTeam().getName());
        assertEquals("Real Sociedad", fin.getWinner().getName());
        assertEquals(Integer.valueOf(2), fin.getHomeGoals());
        assertEquals(Integer.valueOf(2), fin.getAwayGoals());
        assertEquals(Integer.valueOf(3), fin.getHomePenalties());
        assertEquals(Integer.valueOf(4), fin.getAwayPenalties());
    }

    /**
     * The preliminary round is two-legged, but the API marks both matches {@code leg "1/1"} and sends
     * no aggregate. {@code meta.winner} is per match, so it is missing in the five legs that ended
     * level: the tie is decided by the goals over both legs.
     */
    @Test
    void copa_preliminaryRoundIsTwoLeggedAndDecidedOnAggregateGoals() throws Exception {
        List<Stage> stages = stages(COPA);
        List<Stage> onlyPreliminary = stages.stream()
                .filter(s -> s.getId() == COPA_PRELIMINARY).collect(Collectors.toList());

        // Alone, so no later round can tell the winner: it must come from the scores.
        KnockoutRound preliminary = KnockoutTree.fromStages(onlyPreliminary).getRounds().get(0);

        assertEquals(10, preliminary.getTies().size());
        long legsWithoutWinner = preliminary.getTies().stream()
                .flatMap(t -> t.getFixtures().stream())
                .filter(f -> f.getParticipants().stream().noneMatch(p -> p.getMeta().isWinner()))
                .count();
        assertEquals(5, legsWithoutWinner);
        for (KnockoutTie tie : preliminary.getTies()) {
            assertTrue(tie.isTwoLegged(), tie.toString());
            assertNull(tie.getAggregateId());
            assertTrue(tie.isDecided(), tie.toString());
            assertEquals("1/1", tie.getFixtures().get(1).getLeg());
        }
        // 1-1 and 1-1 after 90', 3-1 for Inter de Valdemoro in extra time of the second leg.
        KnockoutTie inter = tieByTeams(preliminary, "Universitario FC", "Inter de Valdemoro");
        assertEquals("Inter de Valdemoro", inter.getWinner().getName());
        // 0-2 for Manises, then 4-0 for Los Garres after extra time.
        assertEquals("Los Garres", tieByTeams(preliminary, "Manises", "Los Garres").getWinner().getName());
    }

    @Test
    void copa_startingAtThePreliminaryRoundLinksItsWinnersIntoRound1() throws Exception {
        KnockoutTree tree = KnockoutTree.fromStages(stages(COPA),
                KnockoutTree.Options.defaults().startingAt(COPA_PRELIMINARY));

        assertEquals(8, tree.getRounds().size());
        assertEquals("Preliminary Round", tree.getRounds().get(0).getName());
        KnockoutRound round1 = tree.getRounds().get(1);
        Set<KnockoutTie> parents = Collections.newSetFromMap(new IdentityHashMap<>());
        for (KnockoutTie tie : round1.getTies()) {
            assertFalse(tie.getHomeFrom() != null && tie.getAwayFrom() != null);
            if (tie.getHomeFrom() != null) {
                parents.add(tie.getHomeFrom());
            }
            if (tie.getAwayFrom() != null) {
                parents.add(tie.getAwayFrom());
            }
        }
        assertEquals(10, parents.size(), "the 10 preliminary winners play round 1, the other 102 teams enter there");
    }

    // ------------------------------------------------------------------ level over both legs (synthetic)

    /**
     * Synthetic, built on the real Atlético-Barça semi-final (4-0 first leg): Barça wins the second
     * leg 5-1 in 90 minutes. 5-5 on aggregate, Atlético through on away goals in the seasons that
     * used the rule. The second leg's {@code meta.winner} (Barça) does not decide the tie.
     */
    @Test
    void levelTieWithoutExtraTimeIsNotDecidedByTheSecondLegWinner() throws Exception {
        List<Stage> alone = semiWithBarcaSecondLeg(5, 1, 5, false);

        KnockoutTie tie = atletiBarca(KnockoutTree.fromStages(alone));
        assertEquals(Integer.valueOf(5), tie.getHomeGoals());
        assertEquals(Integer.valueOf(5), tie.getAwayGoals());
        assertFalse(tie.isDecided(), "away goals are not applied: unknown without a next round");
    }

    @Test
    void levelTieWithoutExtraTimeIsResolvedByTheTeamThatPlaysTheNextRound() throws Exception {
        KnockoutTree tree = KnockoutTree.fromStages(semiWithBarcaSecondLeg(5, 1, 5, true));

        KnockoutTie tie = atletiBarca(tree);
        assertEquals("Atlético de Madrid", tie.getWinner().getName(), "Atlético plays the final");
        KnockoutTie fin = finalTie(tree);
        assertSame(tie, fin.getHomeFrom());
        assertEquals(1 + 2 + 4 + 8 + 16 + 28 + 56, reachable(fin), "the tree is not cut at the semi-finals");
    }

    /** Synthetic: Barça wins the second leg 4-0, 4-4 on aggregate, and the shootout 5-4. */
    @Test
    void levelTieDecidedOnPenaltiesInTheSecondLegIsWonByItsWinner() throws Exception {
        List<Stage> stages = semiWithBarcaSecondLeg(4, 0, MatchStatus.FT_PEN, false, penaltyScores(5, 4));

        KnockoutTie tie = atletiBarca(KnockoutTree.fromStages(stages));
        assertEquals("FC Barcelona", tie.getWinner().getName());
        assertEquals(Integer.valueOf(4), tie.getHomePenalties());
        assertEquals(Integer.valueOf(5), tie.getAwayPenalties());
    }

    /** Synthetic: 4-4 on aggregate after extra time, seen by the state or only by an {@code ET} score. */
    @Test
    void levelTieAfterExtraTimeIsWonByTheSecondLegWinner() throws Exception {
        KnockoutTie byState = atletiBarca(KnockoutTree.fromStages(semiWithBarcaSecondLeg(4, 0, MatchStatus.AET, false)));
        assertEquals("FC Barcelona", byState.getWinner().getName());

        JsonObject et = score(83, "home", 1, "ET_2ND_HALF");
        KnockoutTie byScore = atletiBarca(KnockoutTree.fromStages(semiWithBarcaSecondLeg(4, 0, MatchStatus.FT, false, et)));
        assertEquals("FC Barcelona", byScore.getWinner().getName());
    }

    /**
     * Synthetic: the first leg of Atlético-Barça (4-0) arrives without scores. The second leg alone
     * (Barça 3-0) is not the aggregate, so the goals do not decide the tie.
     */
    @Test
    void legWithoutScoresLeavesTheTieToTheNextRound() throws Exception {
        KnockoutTie alone = atletiBarca(KnockoutTree.fromStages(atletiBarcaFirstLegWithoutScores(false)));
        assertFalse(alone.isDecided(), alone.toString());

        KnockoutTree tree = KnockoutTree.fromStages(atletiBarcaFirstLegWithoutScores(true));
        KnockoutTie tie = atletiBarca(tree);
        assertEquals("Atlético de Madrid", tie.getWinner().getName(), "Atlético plays the final");
        assertSame(tie, finalTie(tree).getHomeFrom());
    }

    private List<Stage> atletiBarcaFirstLegWithoutScores(boolean keepFinal) throws IOException, SportMonksException {
        return stages(COPA, stage -> {
            String name = stage.get("name").getAsString();
            if ("Final".equals(name) && !keepFinal) {
                stage.add("fixtures", new JsonArray());
            } else if ("Semi-finals".equals(name)) {
                for (JsonElement element : stage.getAsJsonArray("fixtures")) {
                    JsonObject fixture = element.getAsJsonObject();
                    if ("1/2".equals(fixture.get("leg").getAsString()) && involves(fixture, BARCA)) {
                        fixture.add("scores", new JsonArray());
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------------ rounds without matches

    @Test
    void roundsNotDrawnYetGiveAPartialTree() throws Exception {
        List<Stage> stages = stages(UCL, stage -> {
            if (stage.get("sort_order").getAsInt() >= 9) {
                stage.add("fixtures", new JsonArray());
            }
        });

        KnockoutTree tree = KnockoutTree.fromStages(stages);
        assertEquals(Arrays.asList(8, 8, 4, 0, 0), tieCounts(tree));
        assertTrue(tree.getRounds().get(3).isEmpty());
        assertEquals("Final", tree.getRounds().get(4).getName());
        for (KnockoutTie tie : tree.getRounds().get(2).getTies()) {
            assertNotNull(tie.getHomeFrom());
            assertNotNull(tie.getAwayFrom());
        }

        KnockoutTree withoutEmpty = KnockoutTree.fromStages(stages,
                KnockoutTree.Options.defaults().includeEmptyRounds(false));
        assertEquals(Arrays.asList("Knockout Round Play-offs", "8th Finals", "Quarter-finals"), names(withoutEmpty));
    }

    @Test
    void secondLegNotPlayedLeavesTheTieUndecided() throws Exception {
        List<Stage> stages = stages(COPA, stage -> {
            String name = stage.get("name").getAsString();
            if ("Final".equals(name)) {
                stage.add("fixtures", new JsonArray());
            } else if ("Semi-finals".equals(name)) {
                for (JsonElement fixture : stage.getAsJsonArray("fixtures")) {
                    JsonObject f = fixture.getAsJsonObject();
                    if ("2/2".equals(f.get("leg").getAsString())) {
                        f.addProperty("state_id", 1);
                        f.add("scores", new JsonArray());
                        for (JsonElement p : f.getAsJsonArray("participants")) {
                            p.getAsJsonObject().getAsJsonObject("meta").add("winner", null);
                        }
                    }
                }
            }
        });

        KnockoutTree tree = KnockoutTree.fromStages(stages);
        KnockoutRound semis = tree.getRounds().get(5);
        for (KnockoutTie tie : semis.getTies()) {
            assertFalse(tie.isDecided(), tie.toString());
            assertNull(tie.getWinner());
        }
        assertTrue(tree.getRounds().get(6).isEmpty());
    }

    @Test
    void noFixturesAtAllGivesEmptyRounds() throws Exception {
        List<Stage> stages = stages(UCL, stage -> stage.remove("fixtures"));

        KnockoutTree tree = KnockoutTree.fromStages(stages);
        assertEquals(Arrays.asList(0, 0, 0, 0, 0), tieCounts(tree));
        assertTrue(KnockoutTree.fromStages(stages, KnockoutTree.Options.defaults().includeEmptyRounds(false)).isEmpty());
    }

    @Test
    void nullOrEmptyInputGivesAnEmptyTree() {
        assertTrue(KnockoutTree.fromStages(null).isEmpty());
        assertTrue(KnockoutTree.fromStages(new ArrayList<>()).getRounds().isEmpty());
    }

    @Test
    void startingAtAStageThatIsNotKnockOutFails() throws Exception {
        List<Stage> stages = stages(UCL);
        KnockoutTree.Options options = KnockoutTree.Options.defaults().startingAt(UCL_LEAGUE_STAGE);

        assertThrows(IllegalArgumentException.class, () -> KnockoutTree.fromStages(stages, options));
        assertThrows(NullPointerException.class, () -> KnockoutTree.fromStages(stages, null));
    }

    @Test
    void optionsAreImmutable() {
        KnockoutTree.Options defaults = KnockoutTree.Options.defaults();
        KnockoutTree.Options custom = defaults.startingAt(5L).includeEmptyRounds(false);

        assertNull(defaults.getStartStageId());
        assertTrue(defaults.isIncludeEmptyRounds());
        assertEquals(Long.valueOf(5L), custom.getStartStageId());
        assertFalse(custom.isIncludeEmptyRounds());
    }

    // ------------------------------------------------------------------ helpers

    private static final long BARCA = 83L;
    private static final long ATLETI = 7980L;

    /**
     * The Copa stages with the second leg of Atlético-Barça (Barça at home) replaced: its score,
     * state and {@code meta.winner} (Barça), plus extra score rows. Without {@code keepFinal} the
     * final has no matches, so no later round can tell the winner of the semi-final.
     */
    private List<Stage> semiWithBarcaSecondLeg(int barcaGoals, int atletiGoals, int stateId, boolean keepFinal,
                                               JsonObject... extraScores) throws IOException, SportMonksException {
        return stages(COPA, stage -> {
            String name = stage.get("name").getAsString();
            if ("Final".equals(name) && !keepFinal) {
                stage.add("fixtures", new JsonArray());
            }
            if (!"Semi-finals".equals(name)) {
                return;
            }
            for (JsonElement element : stage.getAsJsonArray("fixtures")) {
                JsonObject fixture = element.getAsJsonObject();
                if (!"2/2".equals(fixture.get("leg").getAsString()) || !involves(fixture, BARCA)) {
                    continue;
                }
                fixture.addProperty("state_id", stateId);
                JsonArray scores = new JsonArray();
                scores.add(score(BARCA, "home", barcaGoals, "CURRENT"));
                scores.add(score(ATLETI, "away", atletiGoals, "CURRENT"));
                for (JsonObject extra : extraScores) {
                    scores.add(extra);
                }
                fixture.add("scores", scores);
                for (JsonElement p : fixture.getAsJsonArray("participants")) {
                    JsonObject participant = p.getAsJsonObject();
                    participant.getAsJsonObject("meta").addProperty("winner", participant.get("id").getAsLong() == BARCA);
                }
            }
        });
    }

    private static boolean involves(JsonObject fixture, long teamId) {
        for (JsonElement p : fixture.getAsJsonArray("participants")) {
            if (p.getAsJsonObject().get("id").getAsLong() == teamId) {
                return true;
            }
        }
        return false;
    }

    private static JsonObject[] penaltyScores(int barca, int atleti) {
        return new JsonObject[]{score(BARCA, "home", barca, "PENALTY_SHOOTOUT"),
                score(ATLETI, "away", atleti, "PENALTY_SHOOTOUT")};
    }

    private static JsonObject score(long teamId, String location, int goals, String description) {
        JsonObject value = new JsonObject();
        value.addProperty("goals", goals);
        value.addProperty("participant", location);
        JsonObject score = new JsonObject();
        score.addProperty("participant_id", teamId);
        score.add("score", value);
        score.addProperty("description", description);
        return score;
    }

    private static KnockoutTie atletiBarca(KnockoutTree tree) {
        KnockoutRound semis = tree.getRound(77480430L);
        assertNotNull(semis);
        return tieByTeams(semis, "Atlético de Madrid", "FC Barcelona");
    }

    private KnockoutTree load(String fixture) throws IOException, SportMonksException {
        return KnockoutTree.fromStages(stages(fixture));
    }

    private List<Stage> stages(String fixture) throws IOException, SportMonksException {
        return stages(fixture, stage -> { });
    }

    /** Parses the fixture through the real client after letting the test change each stage. */
    private List<Stage> stages(String fixture, Consumer<JsonObject> change) throws IOException, SportMonksException {
        JsonObject body = JsonParser.parseString(read(fixture)).getAsJsonObject();
        for (JsonElement stage : body.getAsJsonArray("data")) {
            change.accept(stage.getAsJsonObject());
        }
        server.enqueue(new MockResponse().setBody(body.toString())
                .addHeader("Content-Type", "application/json; charset=utf-8"));
        return api.getStagesBySeasonId(1, INCLUDES);
    }

    private String read(String fixture) throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("fixtures/" + fixture)) {
            if (is == null) {
                throw new IOException("Test fixture not found: " + fixture);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> names(KnockoutTree tree) {
        return tree.getRounds().stream().map(KnockoutRound::getName).collect(Collectors.toList());
    }

    private static List<Integer> tieCounts(KnockoutTree tree) {
        return tree.getRounds().stream().map(r -> r.getTies().size()).collect(Collectors.toList());
    }

    private static KnockoutTie finalTie(KnockoutTree tree) {
        List<KnockoutTie> ties = tree.getRounds().get(tree.getRounds().size() - 1).getTies();
        assertEquals(1, ties.size());
        return ties.get(0);
    }

    private static KnockoutTie tieByTeams(KnockoutTree tree, String home, String away) {
        for (KnockoutRound round : tree.getRounds()) {
            for (KnockoutTie tie : round.getTies()) {
                if (home.equals(tie.getHomeTeam().getName()) && away.equals(tie.getAwayTeam().getName())) {
                    return tie;
                }
            }
        }
        throw new AssertionError("No tie " + home + " vs " + away);
    }

    private static KnockoutTie tieByTeams(KnockoutRound round, String a, String b) {
        Set<String> wanted = new HashSet<>(Arrays.asList(a, b));
        for (KnockoutTie tie : round.getTies()) {
            if (wanted.equals(new HashSet<>(Arrays.asList(tie.getHomeTeam().getName(), tie.getAwayTeam().getName())))) {
                return tie;
            }
        }
        throw new AssertionError("No tie " + a + " - " + b);
    }

    /** Number of distinct ties reachable from {@code tie} through homeFrom/awayFrom, itself included. */
    private static int reachable(KnockoutTie tie) {
        Map<KnockoutTie, Boolean> seen = new IdentityHashMap<>();
        List<KnockoutTie> pending = new ArrayList<>(Collections.singletonList(tie));
        while (!pending.isEmpty()) {
            KnockoutTie current = pending.remove(pending.size() - 1);
            if (current == null || seen.put(current, Boolean.TRUE) != null) {
                continue;
            }
            pending.add(current.getHomeFrom());
            pending.add(current.getAwayFrom());
        }
        return seen.size();
    }
}
