package pkgVariationModule;

import com.csurf.variationmodule.varyengine.model.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


/**
 * Phase-5 retention (Approach B channel): the row's anchor-assign stratg
 * records the {@link AGHuePattern} in effect on the {@link StratgContext}
 * artifact slot; the engine collects it into
 * {@link VariationResult#agHuePatternInEffect()}. An empty answer means "no
 * anchorPattern in effect" — distinct from "not recorded".
 */
class AGHuePatternRetentionTest {

    private static final RMatrixFacts FACTS = AuthoredRMatrixFactsTable.instance();
    private static final String PATTERN_555 = "05-03-06-08-legacyTableRowNum13";
    private final ColorChangeEngine engine = new ColorChangeEngine();

    /** Facts whose AG1 shapes sit inside the spread at the given locations. */
    private static RMatrixFacts locFacts(Map<Integer, Double> locations, int numShapes) {
        return new RMatrixFacts() {
            public int numShapes() { return numShapes; }
            public Set<Integer> shapeIds() {
                return IntStream.rangeClosed(1, numShapes).boxed().collect(Collectors.toSet());
            }
            public int defaultAG(int shape) { return 1; }
            public double agPref(int shape, int ag) { return 0.0; }
            public double valueTarget(int shape) { return 0.0; }
            public double spreadLocation(int shape) {
                return locations.getOrDefault(shape, 0.0);
            }
        };
    }

    private static PartialGoalSpec pg(PartialGoalType type, StratgSpec... specs) {
        PartialGoalSpec pg = new PartialGoalSpec(type);
        for (StratgSpec s : specs) {
            pg.addStratgSpec(s);
        }
        return pg;
    }

    private static ArtisticGoalSpec row(PartialGoalSpec... goals) {
        return new ArtisticGoalSpec(Arrays.asList(goals));
    }

    // ---------- ctx slot ----------

    @Test
    void contextSlot_recordsOnce_secondRecordThrows() {
        BasicStratgContext ctx = BasicStratgContext.withoutRunner(
                FACTS, VariationRunState.noBase(2), Inputs.noBase());
        Assertions.assertTrue(ctx.producedAgHuePattern().isEmpty());
        AGHuePattern p = AGHuePatterns.get(PATTERN_555);
        ctx.recordAgHuePattern(p);
        Assertions.assertSame(p, ctx.producedAgHuePattern().get());
        Assertions.assertThrows(IllegalStateException.class, () -> ctx.recordAgHuePattern(p));
        Assertions.assertThrows(NullPointerException.class, () -> ctx.recordAgHuePattern(null));
    }

    // ---------- engine retention ----------

    @Test
    void result555_carriesTheCatalogedInstanceByValue() {
        ArtisticGoalSpec row = row(
                pg(PartialGoalType.PG2, new StratgSpec(StratgType.ASSIGN_AGS)
                        .bind(StratgParam.CONTROL_LEVEL, 4)),
                pg(PartialGoalType.PG3, new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)
                        .bind(StratgParam.CONTROL_LEVEL, 3)
                        .bind(StratgParam.AGHUE_PATTERN, PATTERN_555)),
                pg(PartialGoalType.PG4, new StratgSpec(StratgType.ASSIGN_OST_DOTS)
                        .bind(StratgParam.CONTROL_LEVEL, 1)
                        .bind(StratgParam.VALUE_RANGE, 0.055)));

        VariationResult r = engine.execute(row, FACTS, Inputs.noBase());
        Assertions.assertTrue(r.agHuePatternInEffect().isPresent());
        Assertions.assertSame(AGHuePatterns.get(PATTERN_555),
                r.agHuePatternInEffect().get());
    }

    @Test
    void result594_carriesTheRotatedSyntheticWithZeroSpreads() {
        ArtisticGoalSpec row = row(
                pg(PartialGoalType.PG2, new StratgSpec(StratgType.ASSIGN_AGS)
                        .bind(StratgParam.CONTROL_LEVEL, 4)),
                pg(PartialGoalType.PG3, new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                        .bind(StratgParam.ABSTRACT_PATTERN, new AGAbstractPattern(0, 2, 4, 6))
                        .bind(StratgParam.FIRST_ANCHOR_HUE, 11)),
                pg(PartialGoalType.PG4, new StratgSpec(StratgType.ASSIGN_OST_DOTS)
                        .bind(StratgParam.CONTROL_LEVEL, 1)
                        .bind(StratgParam.VALUE_RANGE, 0.055)));

        VariationResult r = engine.execute(row, FACTS, Inputs.noBase());
        AGHuePattern p = r.agHuePatternInEffect().orElseThrow();
        // rotated (0,2,4,6) @ 11 -> anchors 11,13,15,17; ephemeral; zero spreads
        Assertions.assertTrue(p.getName().startsWith("11-13-15-17-"));
        Assertions.assertTrue(p.getName().contains("synt"));
        Assertions.assertSame(Spread.ZERO, p.spreadForAG(1));
        Assertions.assertEquals(11, p.anchorHueForAG(1).getUserFacingHueNum());
    }

    @Test
    void result595_carriesTheEphemeralWithSpreadsAndRowTag() {
        List<Spread> spreads = List.of(new Spread(4, 4), Spread.ZERO,
                Spread.ZERO, Spread.ZERO);
        ArtisticGoalSpec row = row(
                pg(PartialGoalType.PG2, new StratgSpec(StratgType.ASSIGN_AGS)
                        .bind(StratgParam.CONTROL_LEVEL, 4)),
                pg(PartialGoalType.PG3, new StratgSpec(StratgType.ASSIGN_ANCHORED_SPREAD_HUES)
                        .bind(StratgParam.ANCHOR_HUE_SET, new AnchorHueSet(10, 14, 18, 22))
                        .bind(StratgParam.SPREAD_SET, spreads)
                        .bind(StratgParam.ROW_TAG, 3)),
                pg(PartialGoalType.PG4, new StratgSpec(StratgType.ASSIGN_OST_DOTS)
                        .bind(StratgParam.CONTROL_LEVEL, 1)
                        .bind(StratgParam.VALUE_RANGE, 0.055)));

        VariationResult r = engine.execute(row,
                locFacts(Map.of(1, 0.5, 2, -0.5), FACTS.numShapes()), Inputs.noBase());
        AGHuePattern p = r.agHuePatternInEffect().orElseThrow();
        Assertions.assertTrue(p.getName().endsWith("-synt03"), p.getName());
        Assertions.assertEquals(new Spread(4, 4), p.spreadForAG(1));
        // the decided hues came through the join, not the bare anchors:
        // loc 0.5 -> 10 + round(0.5*4) = 12; loc -0.5 -> 10 - 2 = 8
        Assertions.assertEquals(12, r.decidedHue().get(1).getUserFacingHueNum());
        Assertions.assertEquals(8, r.decidedHue().get(2).getUserFacingHueNum());
    }

    @Test
    void resultNoAnchorAssign_recordsExplicitNone() {
        // Hues only reach a row via an anchor-assign stratg — so the
        // "none in effect" row takes its effective colors from the base:
        // every shape frozen under an 031 spec (no 555/594/595 anywhere).
        VariationResult base = engine.execute(
                new FrozenShapesCategory().cook(PATTERN_555, 2).get(0),
                FACTS, Inputs.noBase());

        ArtisticGoalSpec allFrozen = row(
                pg(PartialGoalType.PG1A, new StratgSpec(StratgType.FREEZE_SHAPES)
                        .bind(StratgParam.FREEZE_REFERENCE, InputRole.BASE)
                        .bind(StratgParam.FROZEN_SHAPES, FACTS.shapeIds())));

        VariationResult r = engine.execute(allFrozen, FACTS, Inputs.withBase(base));
        Assertions.assertEquals(FACTS.numShapes(), r.frozenShapes().size());
        Assertions.assertTrue(r.agHuePatternInEffect().isEmpty(),
                "a row with no anchor-assign stratg reports 'none in effect'");
    }

    @Test
    void rowBindingTwoAnchorAssigns_failsOnTheSecondRecord() {
        ArtisticGoalSpec row = row(
                pg(PartialGoalType.PG2, new StratgSpec(StratgType.ASSIGN_AGS)
                        .bind(StratgParam.CONTROL_LEVEL, 4)),
                pg(PartialGoalType.PG3,
                        new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                                .bind(StratgParam.ABSTRACT_PATTERN, new AGAbstractPattern(0, 2, 4, 6))
                                .bind(StratgParam.FIRST_ANCHOR_HUE, 11),
                        new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)
                                .bind(StratgParam.CONTROL_LEVEL, 3)
                                .bind(StratgParam.AGHUE_PATTERN, PATTERN_555)),
                pg(PartialGoalType.PG4, new StratgSpec(StratgType.ASSIGN_OST_DOTS)
                        .bind(StratgParam.CONTROL_LEVEL, 1)
                        .bind(StratgParam.VALUE_RANGE, 0.055)));

        Assertions.assertThrows(IllegalStateException.class,
                () -> engine.execute(row, FACTS, Inputs.noBase()),
                "594 then 555 (descending ids) records twice — the recipe bug fails loudly");
    }
}
