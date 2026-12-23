package com.csurf.variationmodule.varyengine.model.stratgs;

import com.csurf.variationmodule.varyengine.model.*;

import java.util.List;
import java.util.Optional;


/**
 * Stratg 595 — the spread-varying sibling of 594 (Approach B data flow): a
 * cycle-shared {@link AnchorHueSet} bound by value, plus a per-row
 * {@code spreadSet} (exactly four {@link Spread}s, AG1..AG4) joined with each
 * shape's authored {@code RMatrixFacts.spreadLocation} through the forward map
 * {@link AGHuePattern#hueNumAt(int, double)}. Unlike 594 the placement
 * ({@link AnchorHueSet}) arrives pre-rotated — the cook/spec factory does the
 * rotation, keeping {@code AGAbstractPattern} out of this stratg.
 *
 * <p>{@code spreadSet} is optional: absent → four {@link Spread#ZERO}s, so the
 * stratg degenerates to plain anchor-hue assignment — the compat identity
 * (594's behavior with a cycle-shared AnchorHueSet instead of a rotated
 * AGAbstractPattern). {@code rowTag} is optional: bound → the ephemeral
 * {@link AGHuePattern}'s generated name carries {@code -syntNN} (a debugging
 * aid only — the name is unobservable in the row's output).
 *
 * <p>A {@code spreadLocation} of NaN (not yet authored — the AG-APattern UI
 * finalization step has not run) is normalized to 0.0 at the join — the
 * "absent = 0.0" convention; the model never admits NaN to
 * {@link AnchoredSpread#hueNumAt} (it throws).
 *
 * <p>Reads the decided layer; skips shapes whose AG is still
 * {@code UNDECIDED}, as 594/555 do. The constructed AGHuePattern is ephemeral
 * (D-AGP-6): never registered in {@link AGHuePatterns}.
 */
public final class AnchoredSpreadHueAssigner implements Stratg {

    private static final List<Spread> ZERO_SPREADS =
            List.of(Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO);

    @Override
    public StratgType type() {
        return StratgType.ASSIGN_ANCHORED_SPREAD_HUES;
    } // end method type

    @Override
    public void execute(StratgContext ctx, StratgSpec params) {
        StratgSupport.requireType(params, type());
        AnchorHueSet anchorHueSet = params.getAnchorHueSetParam(StratgParam.ANCHOR_HUE_SET);
        List<Spread> spreads = params.isBound(StratgParam.SPREAD_SET)
                ? params.getSpreadsParam(StratgParam.SPREAD_SET)
                : ZERO_SPREADS;
        AGHuePattern pattern = params.isBound(StratgParam.ROW_TAG)
                ? AGHuePattern.synthetic(anchorHueSet, spreads.toArray(new Spread[0]),
                        params.getIntParam(StratgParam.ROW_TAG))
                : AGHuePattern.synthetic(anchorHueSet, spreads.toArray(new Spread[0]));
        ctx.recordAgHuePattern(pattern);   // Phase-5 retention: the row's anchorPattern in effect

        RMatrixFacts rMatrixFacts = ctx.facts();
        RunState state = ctx.runState();
        for (int shape : state.shapeIds()) {
            Optional<Integer> ag = state.ag(shape);
            if (ag.isEmpty()) {
                continue;   // UNDECIDED AG → skip, stays UNDECIDED (594/555 parity)
            } // end IF
            double location = rMatrixFacts.spreadLocation(shape);
            if (Double.isNaN(location)) {
                location = 0.0;     // not yet authored → on the anchor (absent = 0.0)
            } // end IF
            state.setHue(shape, pattern.hueNumAt(ag.get(), location));
        } // end FOR
    } // end method execute

} // end class AnchoredSpreadHueAssigner
