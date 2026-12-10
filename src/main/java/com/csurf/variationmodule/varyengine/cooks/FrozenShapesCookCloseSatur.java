package com.csurf.variationmodule.varyengine.cooks;

import com.csurf.variationmodule.varyengine.model.ArtisticGoalSpec;
import com.csurf.variationmodule.varyengine.model.BroadCategorySpec;
import com.csurf.variationmodule.varyengine.model.BroadCategoryType;
import com.csurf.variationmodule.varyengine.model.CookSpeciesInputs;
import com.csurf.variationmodule.varyengine.model.CycleKind;
import com.csurf.variationmodule.varyengine.model.FrozenShapesCategory;
import com.csurf.variationmodule.varyengine.model.InputRole;
import com.csurf.variationmodule.varyengine.model.PartialGoalSpec;
import com.csurf.variationmodule.varyengine.model.PartialGoalType;
import com.csurf.variationmodule.varyengine.model.StratgParam;
import com.csurf.variationmodule.varyengine.model.StratgSpec;
import com.csurf.variationmodule.varyengine.model.StratgType;
import com.csurf.variationmodule.varyengine.model.VariationCycleSpec;
import com.csurf.variationmodule.varyengine.model.VariationGoal;
import com.csurf.variationmodule.varyengine.model.VariationGoalCook;

import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * FrozenShapesCookCloseSatur — the closeSatur species (FrozenShapes
 * family): the shared 12-row Quadratic recipe cooked under
 * {@link FrozenShapesCategory.Descriptor#CLOSE_SATUR} — every row's PG4
 * spec is 256 ({@code VALUE_RANGE} + {@code SATURATION_REFERENCE →
 * TEMPLATE_PALETTE}), selecting each drawObj's ostDot by the candidate
 * whose absolute saturation is closest to the Template palette's
 * saturation for that drawObj.
 *
 * <p>The species freezes <b>every</b> row — including row 1 — against
 * {@link InputRole#TEMPLATE_PALETTE} ({@link CycleKind#INDEPENDENT_FREEZE}):
 * frozen drawObjs keep the Template palette's colors in all rows, and no
 * bootstrap base is produced or consumed.
 *
 * <p>The dialog spec carries: the AGHuePattern name bound into the 555
 * spec, the frozen choice in the 031 spec ({@code FROZEN_SET} or
 * {@code FROZEN_SHAPES}), and {@code TEMPLATE_PALETTE → templateName} in
 * {@code inputIdentities} — the boundary loads the palette fresh;
 * {@code VALUE_RANGE} may ride the 256 spec when the dialog exposes it.
 *
 * <p>No cook-input roles are declared — {@code TEMPLATE_PALETTE} is a
 * row-run ingredient consumed by stratg 256 and the 031 freeze via the
 * {@code Inputs} pantry, not a {@link CookSpeciesInputs} member.
 */
public final class FrozenShapesCookCloseSatur implements VariationGoalCook {

    private final FrozenShapesCategory category = new FrozenShapesCategory();

    @Override
    public VariationCycleSpec cook(BroadCategorySpec spec, CookSpeciesInputs cookSpeciesInputs) {
        List<ArtisticGoalSpec> rows = category.cook(spec, FrozenShapesCategory.Descriptor.CLOSE_SATUR);
        return new VariationCycleSpec(CycleKind.INDEPENDENT_FREEZE, rows,
                Set.of(InputRole.TEMPLATE_PALETTE), Map.of());
    } // end method cook


    /**
     * Interim dialog-spec factory: builds the completed
     * {@link BroadCategorySpec} this species' dialog produces — the
     * AGHuePattern name bound into the 555 spec, the frozen-set table key
     * into the 031 spec, the Template identity, and the species id. The
     * real dialog lands with the species-chooser UI; until then callers
     * construct the completed dialog state through here.
     */
    public static BroadCategorySpec dialogSpec(String agHuePattern, int frozenSet, String templateName) {
        return dialogSpecBase(agHuePattern, templateName)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(
                        new StratgSpec(StratgType.FREEZE_SHAPES)
                                .bind(StratgParam.FROZEN_SET, frozenSet)));
    } // end method dialogSpec


    /** The explicit-shape variant of {@link #dialogSpec} (the userSelectFrozen path). */
    public static BroadCategorySpec dialogSpec(String agHuePattern, Set<Integer> frozenShapes,
                                               String templateName) {
        return dialogSpecBase(agHuePattern, templateName)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(
                        new StratgSpec(StratgType.FREEZE_SHAPES)
                                .bind(StratgParam.FROZEN_SHAPES, frozenShapes)));
    } // end method dialogSpec


    private static BroadCategorySpec dialogSpecBase(String agHuePattern, String templateName) {
        return new BroadCategorySpec(BroadCategoryType.FROZEN_SHAPES)
                .setVariationGoalId(VariationGoal.FROZEN_SHAPES_CLOSE_SATUR)
                .bindInputIdentity(InputRole.TEMPLATE_PALETTE, templateName)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG3).addStratgSpec(
                        new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)
                                .bind(StratgParam.AGHUE_PATTERN, agHuePattern)));
    } // end method dialogSpecBase

} // end class FrozenShapesCookCloseSatur
