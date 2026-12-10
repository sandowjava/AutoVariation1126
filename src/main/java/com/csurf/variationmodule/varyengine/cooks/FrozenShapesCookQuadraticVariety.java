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
 * The first species under the contract layer: the existing FrozenShapes
 * recipe, renamed per the validation order (the legacy
 * {@link FrozenShapesCategory} cook promoted to a
 * {@link VariationGoalCook}).
 *
 * <p>Row semantics are unchanged — the same 12-row recipe table emits
 * through the category's cook; this species cook wraps it in the
 * declared cycle contract: {@link CycleKind#BOOTSTRAP_THEN_FREEZE} with
 * the {@link InputRole#BASE} member required (row 1's result restocked
 * as the rows 2–12 freeze reference) and no produced colorings.
 *
 * <p>Its dialog puts everything the recipe needs into the spec (the
 * AGHuePattern name, the frozen set, valueRange) — it declares no
 * cook-input roles on {@code FROZEN_SHAPES_QUADRATIC_VARIETY}, so the
 * {@link CookSpeciesInputs} bag is ignored by contract.
 */
public final class FrozenShapesCookQuadraticVariety implements VariationGoalCook {

    private final FrozenShapesCategory category = new FrozenShapesCategory();

    @Override
    public VariationCycleSpec cook(BroadCategorySpec spec, CookSpeciesInputs cookSpeciesInputs) {
        List<ArtisticGoalSpec> rows = category.cook(spec);
        return new VariationCycleSpec(CycleKind.BOOTSTRAP_THEN_FREEZE, rows,
                Set.of(InputRole.BASE), Map.of());
    } // end method cook


    /**
     * Interim dialog-spec factory (Phase 3): builds the completed
     * {@link BroadCategorySpec} this species' dialog produces — the
     * AGHuePattern name bound into the 555 spec, the frozen-set table key
     * into the 031 spec, and the species id. Real species dialogs land in
     * Phase 6; until then callers (controller, tests) construct the
     * completed dialog state through here so the funnel exercises the real
     * dispatch path.
     */
    public static BroadCategorySpec dialogSpec(String agHuePattern, int frozenSet) {
        return dialogSpecBase(agHuePattern)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(
                        new StratgSpec(StratgType.FREEZE_SHAPES)
                                .bind(StratgParam.FROZEN_SET, frozenSet)));
    } // end method dialogSpec


    /** The explicit-shape variant of {@link #dialogSpec} (the userSelectFrozen path). */
    public static BroadCategorySpec dialogSpec(String agHuePattern, Set<Integer> frozenShapes) {
        return dialogSpecBase(agHuePattern)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(
                        new StratgSpec(StratgType.FREEZE_SHAPES)
                                .bind(StratgParam.FROZEN_SHAPES, frozenShapes)));
    } // end method dialogSpec


    private static BroadCategorySpec dialogSpecBase(String agHuePattern) {
        return new BroadCategorySpec(BroadCategoryType.FROZEN_SHAPES)
                .setVariationGoalId(VariationGoal.FROZEN_SHAPES_QUADRATIC_VARIETY)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG3).addStratgSpec(
                        new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)
                                .bind(StratgParam.AGHUE_PATTERN, agHuePattern)));
    } // end method dialogSpecBase

} // end class FrozenShapesCookQuadraticVariety
