package com.csurf.variationmodule.varyengine.model.stratgs;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.variationmodule.varyengine.model.*;

import java.util.Optional;


/**
 * Stratg 594 — like 555, maps each decided AG to that AG's anchor hue, but the four anchor hues are
 * synthesized at run time from the spec's recipe instead of read from a named {@link AGHuePattern}:
 * the {@code abstractPattern} param (an {@link AGAbstractPattern}, bound by value) is rotated so that
 * AG1's anchor hue lands on the {@code firstAnchorHue} param.
 *
 * <p>{@code firstAnchorHue} is a USER-FACING hueNum, 1-36 (decision D4); it is range-checked here
 * as well as by {@link HueNumGUI#getHueNumGUIInstance} — this check stays because its message
 * names the offending param.
 *
 * <p>Reads the decided layer; skips shapes whose AG is still {@code UNDECIDED}, as 555 does. Writes
 * every shape that has a decided AG, including frozen ones (031 overrides at materialization).
 * Runs before 555 (descending ids), so a row binds 594 or 555, never both.
 */
public final class SyntheticAGHuePatternAssigner implements Stratg {

    /** This stratg assigns anchor hues only — its in-effect anchorPattern has zero spreads. */
    private static final Spread[] ZERO_SPREADS =
            {Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO};

    @Override
    public StratgType type() {
        return StratgType.ASSIGN_SYNTHETIC_AG_HUES;
    } // end method type

    @Override
    public void execute(StratgContext ctx, StratgSpec params) {
        StratgSupport.requireType(params, type());
        int firstAnchorHue = params.getIntParam(StratgParam.FIRST_ANCHOR_HUE);
        if (firstAnchorHue < 1 || firstAnchorHue > 36) {
            throw new IllegalArgumentException(
                    "firstAnchorHue is a user-facing hueNum and must be 1..36, got " + firstAnchorHue);
        } // end IF
        AnchorHueSet hueSet = params.getAbstractPatternParam(StratgParam.ABSTRACT_PATTERN)
                .rotateTo(HueNumGUI.getHueNumGUIInstance(firstAnchorHue));
        // Phase-5 retention: the anchorPattern in effect (ephemeral, zero spreads)
        ctx.recordAgHuePattern(AGHuePattern.synthetic(hueSet, ZERO_SPREADS));

        RunState state = ctx.runState();
        for (int shape : state.shapeIds()) {
            Optional<Integer> ag = state.ag(shape);
            if (ag.isPresent()) {
                state.setHue(shape, hueSet.anchorHueForAG(ag.get()));
            } // end IF — UNDECIDED AG → skip, stays UNDECIDED
        } // end FOR
    } // end method execute

} // end class SyntheticAGHuePatternAssigner
