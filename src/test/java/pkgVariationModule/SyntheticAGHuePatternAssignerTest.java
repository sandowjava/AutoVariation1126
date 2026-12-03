package pkgVariationModule;

import com.csurf.variationmodule.varyengine.model.*;
import com.csurf.variationmodule.varyengine.model.stratgs.StratgResolver;
import com.csurf.variationmodule.varyengine.model.stratgs.SyntheticAGHuePatternAssigner;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Verification of stratg 594: spec params (AG_ABSTRACT_PATTERN by value, user-facing FIRST_ANCHOR_HUE),
 * hue synthesis through the decided AGs, skip-undecided, range check, and resolver registration.
 */
class SyntheticAGHuePatternAssignerTest {

    private static final SyntheticAGHuePatternAssigner STRATG = new SyntheticAGHuePatternAssigner();

    private static StratgSpec spec(AGAbstractPattern pattern, int firstAnchorHue) {
        return new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                .bind(StratgParam.ABSTRACT_PATTERN, pattern)
                .bind(StratgParam.FIRST_ANCHOR_HUE, firstAnchorHue);
    }

    private static StratgContext ctx(VariationRunState state) {
        return BasicStratgContext.withoutRunner(AuthoredRMatrixFactsTable.instance(), state, Inputs.noBase());
    }

    // ---------- spec ----------

    @Test
    void type_is594_phaseHue_bothParamsRequired() {
        Assertions.assertEquals("594", StratgType.ASSIGN_SYNTHETIC_AG_HUES.getExternalId());
        Assertions.assertEquals(594, StratgType.ASSIGN_SYNTHETIC_AG_HUES.getId());
        Assertions.assertEquals(Phase.HUE, StratgType.ASSIGN_SYNTHETIC_AG_HUES.getPhase());
        Assertions.assertTrue(StratgType.ASSIGN_SYNTHETIC_AG_HUES.getRequiredParams()
                .containsAll(java.util.List.of(StratgParam.ABSTRACT_PATTERN, StratgParam.FIRST_ANCHOR_HUE)));
    }

    @Test
    void spec_isFullySpecifiedOnlyWithBothParams() {
        StratgSpec spec = new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                .bind(StratgParam.ABSTRACT_PATTERN, new AGAbstractPattern(0, 2, 4, 6));
        Assertions.assertFalse(spec.isFullySpecified());
        spec.bind(StratgParam.FIRST_ANCHOR_HUE, 11);
        Assertions.assertTrue(spec.isFullySpecified());
    }

    @Test
    void patternBoundByValue_roundTripsThroughCopyAndEquals() {
        StratgSpec spec = spec(new AGAbstractPattern(0, 2, 4, 6), 11);
        Assertions.assertEquals(new AGAbstractPattern(0, 2, 4, 6), spec.getAbstractPatternParam(StratgParam.ABSTRACT_PATTERN));
        Assertions.assertEquals(spec, spec.copyForCooking());
    }

    @Test
    void bindingPatternToANonPatternParam_fails() {
        StratgSpec spec = new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES);
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> spec.bind(StratgParam.FIRST_ANCHOR_HUE, new AGAbstractPattern(0, 2, 4, 6)));
    }

    @Test
    void resolver_hasTheExecutable() {
        Assertions.assertTrue(StratgResolver.resolve(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                instanceof SyntheticAGHuePatternAssigner);
    }

    // ---------- execute ----------

    @Test
    void execute_mapsDecidedAGsThroughTheRotatedPattern_skipsUndecided() {
        VariationRunState state = VariationRunState.noBase(4);
        state.setAG(1, 1);
        state.setAG(2, 2);
        state.setAG(3, 4);
        // shape 4 left UNDECIDED → skipped

        STRATG.execute(ctx(state), spec(new AGAbstractPattern(0, 2, 4, 6), 11));

        // user-facing 11 → AG1=11, AG2=13, AG3=15, AG4=17
        Assertions.assertEquals(11, state.hue(1).get().getUserFacingHueNum());
        Assertions.assertEquals(13, state.hue(2).get().getUserFacingHueNum());
        Assertions.assertEquals(17, state.hue(3).get().getUserFacingHueNum());
        Assertions.assertFalse(state.hue(4).isPresent());
    }

    @Test
    void execute_wrapsAroundTheCircle() {
        VariationRunState state = VariationRunState.noBase(2);
        state.setAG(1, 1);
        state.setAG(2, 4);

        STRATG.execute(ctx(state), spec(new AGAbstractPattern(0, 2, 4, 6), 31));

        Assertions.assertEquals(31, state.hue(1).get().getUserFacingHueNum());
        Assertions.assertEquals(1, state.hue(2).get().getUserFacingHueNum());   // 31+6 = code-facing 36 → 0 → user-facing 1
    }

    @Test
    void execute_matches555WhenThePatternReproducesANamedSet() {
        VariationRunState state594 = VariationRunState.noBase(3);
        VariationRunState state555 = VariationRunState.noBase(3);
        for (int shape = 1; shape <= 3; shape++) {
            state594.setAG(shape, shape);
            state555.setAG(shape, shape);
        }
        // '06-09-04-02-legacyTableRowNum0' = (6,9,4,2): offsets from 6 are 0,3,34,32
        STRATG.execute(ctx(state594), spec(new AGAbstractPattern(0, 3, 34, 32), 6));
        StratgResolver.resolve(StratgType.ASSIGN_ANCHOR_HUES).execute(ctx(state555),
                new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)
                        .bind(StratgParam.CONTROL_LEVEL, 3)
                        .bind(StratgParam.AGHUE_PATTERN, "06-09-04-02-legacyTableRowNum0"));

        for (int shape = 1; shape <= 3; shape++) {
            Assertions.assertEquals(state555.hue(shape).get(), state594.hue(shape).get(), "shape " + shape);
        }
    }

    @Test
    void execute_firstAnchorHueOutsideOneTo36_failsWithAClearMessage() {
        VariationRunState state = VariationRunState.noBase(1);
        state.setAG(1, 1);
        for (int bad : new int[]{0, 37, -1}) {
            IllegalArgumentException thrown = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> STRATG.execute(ctx(state), spec(new AGAbstractPattern(0, 2, 4, 6), bad)));
            Assertions.assertTrue(thrown.getMessage().contains("1..36"), thrown.getMessage());
        }
    }

    @Test
    void execute_wrongSpecType_failsLoudly() {
        VariationRunState state = VariationRunState.noBase(1);
        Assertions.assertThrows(IllegalArgumentException.class, () -> STRATG.execute(ctx(state),
                new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)));
    }
}
