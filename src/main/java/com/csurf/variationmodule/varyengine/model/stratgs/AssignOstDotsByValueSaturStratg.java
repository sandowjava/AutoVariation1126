package com.csurf.variationmodule.varyengine.model.stratgs;

import com.csurf.ostwald.domainmonotri.model.ColorPtOstDot;
import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.ostwald.domainmonotri.model.MonotriBook;
import com.csurf.variationmodule.varyengine.model.*;

import java.util.Optional;


/**
 * Stratg 256 — decided hue → {@code ColorPtOstDot} within the valueTarget ±
 * valueRange window whose <b>absolute saturation is closest</b> to the
 * drawObj's saturation under the {@code SATURATION_REFERENCE} member (the
 * closeSatur species; {@code TEMPLATE_PALETTE} supplies the target).
 *
 * <p>The pick is two-step, delegated to
 * {@code MonotriBook.getOstDotByValueSaturTargets}: the unchanged
 * {@code getOstDotsByValueRange} candidate query (fill orders 1–66), then
 * the candidate minimizing |getAbsColorSaturation() − saturTarget|, with
 * ties retaining the first candidate in fill-order order. An empty
 * candidate set throws inside the domain method, naming hue + targets.
 *
 * <p>{@code SATURATION_REFERENCE} is an {@code INPUTS_MEMBER} param (like
 * {@code FREEZE_REFERENCE}): it names an {@link InputRole} whose pantry
 * member must be a {@link ReferenceColoring} covering every SmartPic
 * drawObj id. An unstocked role is a loud error naming the role; a member
 * with no ostDot for a drawObj id is a loud error naming the drawObj +
 * role — for this species absence always means a bad/mismatched Template
 * or a pantry bug, never a legitimate "undefined" (analysis doc §6).
 *
 * <p>Skips shapes whose hue is {@code UNDECIDED} (255 parity, rule 2).
 * Writes ostDots for frozen drawObjs too — freeze semantics live in the
 * run-state effective-read layer, not here; those writes are shadowed by
 * {@code effectiveOstDot} at materialization, same as 255. No base reads
 * and no row-1-vs-later branching: the stratg is uniform across all rows.
 */
public final class AssignOstDotsByValueSaturStratg implements Stratg {

    @Override
    public StratgType type() {
        return StratgType.ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR;
    } // end method type

    @Override
    public void execute(StratgContext ctx, StratgSpec params) {
        StratgSupport.requireType(params, type());
        double range = params.getDoubleParam(StratgParam.VALUE_RANGE);
        InputRole role = params.getInputRoleParam(StratgParam.SATURATION_REFERENCE);
        ReferenceColoring saturationRef = ctx.inputs().coloring(role).orElseThrow(() ->
                new IllegalStateException(
                        "256: SATURATION_REFERENCE names " + role
                                + " but that member is not stocked in the Inputs pantry"));
        RMatrixFacts rMatrixFacts = ctx.facts();
        RunState state = ctx.runState();

        for (int shape : state.shapeIds()) {
            Optional<HueNumGUI> hue = state.hue(shape);
            if (hue.isEmpty()) {
                continue;   // UNDECIDED hue → skip, stays UNDECIDED (rule 2)
            } // end IF

            Optional<ColorPtOstDot> targetDot = saturationRef.ostDot(shape);
            if (targetDot.isEmpty()) {
                throw new IllegalStateException(
                        "256: " + role + " supplies no ostDot for shape " + shape
                                + " (" + rMatrixFacts.shapeName(shape) + ")"
                                + " — the saturation reference must cover every drawObj");
            } // end IF
            double saturTarget = targetDot.get().getAbsColorSaturation();
            double target = rMatrixFacts.valueTarget(shape);
            state.setOstDot(shape, MonotriBook.getInstance()
                    .getOstDotByValueSaturTargets(hue.get(), saturTarget, target, range));
        } // end FOR
    } // end method execute

} // end class AssignOstDotsByValueSaturStratg
