package com.csurf.variationmodule.varyengine.model.stratgs;

import com.csurf.variationmodule.varyengine.model.*;

import java.util.Optional;


/**
 * Stratg 555 — decided AG → hue inside that AG's Spread of the {@link AGHuePattern}
 * named by the {@code agHuePattern} param (NAMED_KEY into
 * {@link AGHuePatterns}; OQ4: the aux-control kernel param —
 * {@code controlLevel} is vestigial — bound for provenance, inert).
 *
 * <p>The hue is {@code pattern.hueNumAt(ag, spreadLocation)}: the pattern's
 * per-AG {@link AnchoredSpread} joined with the authored
 * {@code RMatrixFacts.spreadLocation} (NaN = not yet authored → 0.0, the
 * absent = 0.0 convention). Cataloged patterns carry {@link Spread#ZERO}
 * until authored spreads exist, so the join today returns the anchor hue —
 * the compat identity; the existing suite is the regression gate.
 *
 * <p>Reads the decided layer; skips shapes whose AG is still
 * {@code UNDECIDED} (rule 2 — the end-of-run completeness check names
 * any leftover gap). A decided AG outside 1–4 is a bug, not a skip:
 * {@link AnchorHueSet#anchorHueForAG} throws.
 *
 * <p>Not {@code PureCore}-eligible: it depends on decided AGs (D5).
 * Decides every shape legacy decided — slice-1 Stratgs write all
 * shapes including frozen ones (provenance parity).
 */
public final class AssignAnchorHuesStratg implements Stratg {

    @Override
    public StratgType type() {
        return StratgType.ASSIGN_ANCHOR_HUES;
    } // end method type

    @Override
    public void execute(StratgContext ctx, StratgSpec params) {
        StratgSupport.requireType(params, type());
        AGHuePattern pattern = AGHuePatterns
                .get(params.getStringParam(StratgParam.AGHUE_PATTERN));
        ctx.recordAgHuePattern(pattern);   // Phase-5 retention: the cataloged anchorPattern in effect

        RMatrixFacts rMatrixFacts = ctx.facts();
        RunState state = ctx.runState();
        for (int shape : state.shapeIds()) {
            Optional<Integer> ag = state.ag(shape);
            if (ag.isPresent()) {
                double location = rMatrixFacts.spreadLocation(shape);
                if (Double.isNaN(location)) {
                    location = 0.0;     // not yet authored → on the anchor (absent = 0.0)
                } // end IF
                state.setHue(shape, pattern.hueNumAt(ag.get(), location));
            } // end IF — UNDECIDED AG → skip, stays UNDECIDED (rule 2)
        } // end FOR
    } // end method execute

} // end class AssignAnchorHuesStratg
