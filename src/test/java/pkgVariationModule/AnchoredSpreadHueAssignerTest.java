package pkgVariationModule;

import com.csurf.variationmodule.varyengine.model.*;
import com.csurf.variationmodule.varyengine.model.stratgs.AnchoredSpreadHueAssigner;
import com.csurf.variationmodule.varyengine.model.stratgs.StratgResolver;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * Verification of stratg 595 ({@link AnchoredSpreadHueAssigner}): the new
 * param kinds (ANCHOR_HUE_SET by value, SPREAD_SET list-of-four with bind-time
 * validation, ROW_TAG int), undecided-AG skip, the absent-SPREAD_SET zero
 * identity, per-row spread variation, NaN normalization, and resolver
 * registration.
 */
class AnchoredSpreadHueAssignerTest {

    private static final AnchoredSpreadHueAssigner STRATG = new AnchoredSpreadHueAssigner();
    private static final AnchorHueSet SET = new AnchorHueSet(10, 14, 18, 22);

    private static StratgSpec spec(AnchorHueSet set) {
        return new StratgSpec(StratgType.ASSIGN_ANCHORED_SPREAD_HUES)
                .bind(StratgParam.ANCHOR_HUE_SET, set);
    }

    private static StratgSpec spec(AnchorHueSet set, List<Spread> spreads) {
        return spec(set).bind(StratgParam.SPREAD_SET, spreads);
    }

    private static StratgContext ctx(VariationRunState state, RMatrixFacts facts) {
        return BasicStratgContext.withoutRunner(facts, state, Inputs.noBase());
    }

    private static RMatrixFacts facts(Map<Integer, Double> locations, int numShapes) {
        return new RMatrixFacts() {
            public int numShapes() { return numShapes; }
            public Set<Integer> shapeIds() {
                return java.util.stream.IntStream.rangeClosed(1, numShapes)
                        .boxed().collect(java.util.stream.Collectors.toSet());
            }
            public int defaultAG(int shape) { return 1; }
            public double agPref(int shape, int ag) { return 0.0; }
            public double valueTarget(int shape) { return 0.0; }
            public double spreadLocation(int shape) {
                return locations.getOrDefault(shape, 0.0);
            }
        };
    }

    // ---------- type / spec ----------

    @Test
    void type_is595_phaseHue() {
        Assertions.assertEquals("595", StratgType.ASSIGN_ANCHORED_SPREAD_HUES.getExternalId());
        Assertions.assertEquals(595, StratgType.ASSIGN_ANCHORED_SPREAD_HUES.getId());
        Assertions.assertEquals(Phase.HUE, StratgType.ASSIGN_ANCHORED_SPREAD_HUES.getPhase());
        Assertions.assertEquals(Set.of(StratgParam.ANCHOR_HUE_SET),
                StratgType.ASSIGN_ANCHORED_SPREAD_HUES.getRequiredParams());
        Assertions.assertTrue(StratgType.ASSIGN_ANCHORED_SPREAD_HUES.getOptionalParams()
                .containsAll(Set.of(StratgParam.SPREAD_SET, StratgParam.ROW_TAG)));
    }

    @Test
    void spec_fullySpecifiedWithOnlyAnchorHueSet() {
        StratgSpec spec = spec(SET);
        Assertions.assertTrue(spec.isFullySpecified());
        Assertions.assertSame(SET, spec.getAnchorHueSetParam(StratgParam.ANCHOR_HUE_SET));
    }

    @Test
    void bindSpreads_storesAnImmutableFourList() {
        List<Spread> in = List.of(new Spread(1, 2), new Spread(2, 3),
                new Spread(3, 4), Spread.ZERO);
        StratgSpec spec = spec(SET).bind(StratgParam.SPREAD_SET, in);
        List<Spread> out = spec.getSpreadsParam(StratgParam.SPREAD_SET);
        Assertions.assertEquals(in, out);
        Assertions.assertThrows(UnsupportedOperationException.class, () -> out.set(0, Spread.ZERO));
    }

    @Test
    void bindSpreads_rejectsWrongLengthAndNulls() {
        StratgSpec spec = spec(SET);
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> spec.bind(StratgParam.SPREAD_SET, List.of(Spread.ZERO)));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> spec.bind(StratgParam.SPREAD_SET,
                        List.of(Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO)));
        Assertions.assertThrows(NullPointerException.class,
                () -> spec.bind(StratgParam.SPREAD_SET,
                        java.util.Arrays.asList(Spread.ZERO, null, Spread.ZERO, Spread.ZERO)));
    }

    @Test
    void bindingUndeclaredOrWrongKind_fails() {
        StratgSpec spec = new StratgSpec(StratgType.ASSIGN_ANCHORED_SPREAD_HUES);
        // undeclared on this type
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> spec.bind(StratgParam.FIRST_ANCHOR_HUE, 11));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> spec.bind(StratgParam.AGHUE_PATTERN, "name"));
        // wrong kind: spreads into the set param, a set into the list param
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> spec.bind(StratgParam.SPREAD_SET, SET));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> spec.bind(StratgParam.ANCHOR_HUE_SET,
                        List.of(Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO)));
    }

    @Test
    void resolver_hasTheExecutable() {
        Assertions.assertTrue(StratgResolver.resolve(StratgType.ASSIGN_ANCHORED_SPREAD_HUES)
                instanceof AnchoredSpreadHueAssigner);
    }

    // ---------- execute ----------

    @Test
    void execute_absentSpreadSet_degeneratesToAnchorHues() {
        VariationRunState state = VariationRunState.noBase(4);
        state.setAG(1, 1);
        state.setAG(2, 2);
        state.setAG(3, 4);
        // shape 4 UNDECIDED → skipped

        STRATG.execute(ctx(state, facts(Map.of(1, 0.9, 2, -0.9), 4)), spec(SET));

        // nonzero locations but zero extents -> the anchor hues (compat identity)
        Assertions.assertEquals(10, state.hue(1).get().getUserFacingHueNum());
        Assertions.assertEquals(14, state.hue(2).get().getUserFacingHueNum());
        Assertions.assertEquals(22, state.hue(3).get().getUserFacingHueNum());
        Assertions.assertFalse(state.hue(4).isPresent());
    }

    @Test
    void execute_joinsLocationThroughThePerAGSpreads() {
        // AG3 anchor = 18, Spread(2, 4): loc 0.5 -> k = round(0.5 * 4) = 2 -> 20.
        // AG4 anchor = 22, Spread(4, 2): loc -0.5 -> k = round(-0.5 * 4) = -2 -> 20.
        List<Spread> spreads = List.of(Spread.ZERO, Spread.ZERO,
                new Spread(2, 4), new Spread(4, 2));
        VariationRunState state = VariationRunState.noBase(2);
        state.setAG(1, 3);
        state.setAG(2, 4);

        STRATG.execute(ctx(state, facts(Map.of(1, 0.5, 2, -0.5), 2)),
                spec(SET, spreads));

        Assertions.assertEquals(20, state.hue(1).get().getUserFacingHueNum());
        Assertions.assertEquals(20, state.hue(2).get().getUserFacingHueNum());
    }

    @Test
    void execute_perRowSpreadsDiffer_onTheSameAnchorHueSet() {
        // Two specs share the AnchorHueSet but carry different spread geometry.
        VariationRunState rowA = VariationRunState.noBase(1);
        VariationRunState rowB = VariationRunState.noBase(1);
        rowA.setAG(1, 1);
        rowB.setAG(1, 1);
        List<Spread> flat = List.of(Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO);
        List<Spread> wide = List.of(new Spread(4, 4), Spread.ZERO, Spread.ZERO, Spread.ZERO);
        RMatrixFacts facts = facts(Map.of(1, 1.0), 1);

        STRATG.execute(ctx(rowA, facts), spec(SET, flat));
        STRATG.execute(ctx(rowB, facts), spec(SET, wide));

        Assertions.assertEquals(10, rowA.hue(1).get().getUserFacingHueNum());
        Assertions.assertEquals(14, rowB.hue(1).get().getUserFacingHueNum());   // 10 + round(1.0 * 4)
    }

    @Test
    void execute_naNLocation_normalizesToZero() {
        List<Spread> wide = List.of(new Spread(6, 6), Spread.ZERO, Spread.ZERO, Spread.ZERO);
        VariationRunState state = VariationRunState.noBase(1);
        state.setAG(1, 1);

        // NaN (not yet authored) -> on the anchor; hueNumAt must NOT see the NaN.
        STRATG.execute(ctx(state, facts(Map.of(1, Double.NaN), 1)), spec(SET, wide));

        Assertions.assertEquals(10, state.hue(1).get().getUserFacingHueNum());
    }

    @Test
    void execute_rowTagBinds_asInt() {
        StratgSpec spec = spec(SET).bind(StratgParam.ROW_TAG, 7);
        Assertions.assertEquals(7, spec.getIntParam(StratgParam.ROW_TAG));
        // execution path with the tag bound works identically
        VariationRunState state = VariationRunState.noBase(1);
        state.setAG(1, 1);
        STRATG.execute(ctx(state, facts(Map.of(), 1)), spec);
        Assertions.assertEquals(10, state.hue(1).get().getUserFacingHueNum());
    }

    @Test
    void execute_wrongSpecType_failsLoudly() {
        VariationRunState state = VariationRunState.noBase(1);
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> STRATG.execute(ctx(state, facts(Map.of(), 1)),
                        new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)));
    }
}
