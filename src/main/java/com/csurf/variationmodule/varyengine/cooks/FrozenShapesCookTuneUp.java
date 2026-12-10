package com.csurf.variationmodule.varyengine.cooks;

import com.csurf.variationmodule.varyengine.model.AGAbstractPattern;
import com.csurf.variationmodule.varyengine.model.ArtisticGoalSpec;
import com.csurf.variationmodule.varyengine.model.BroadCategorySpec;
import com.csurf.variationmodule.varyengine.model.BroadCategoryType;
import com.csurf.variationmodule.varyengine.model.CookSpeciesInputs;
import com.csurf.variationmodule.varyengine.model.CycleKind;
import com.csurf.variationmodule.varyengine.model.FrozenSets;
import com.csurf.variationmodule.varyengine.model.InputRole;
import com.csurf.variationmodule.varyengine.model.PartialGoalSpec;
import com.csurf.variationmodule.varyengine.model.PartialGoalType;
import com.csurf.variationmodule.varyengine.model.StratgParam;
import com.csurf.variationmodule.varyengine.model.StratgSpec;
import com.csurf.variationmodule.varyengine.model.StratgType;
import com.csurf.variationmodule.varyengine.model.VariationConstants;
import com.csurf.variationmodule.varyengine.model.VariationCycleSpec;
import com.csurf.variationmodule.varyengine.model.VariationGoal;
import com.csurf.variationmodule.varyengine.model.VariationGoalCook;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * FrozenShapesCookTuneUp (the sketch species, FrozenShapes family): a
 * palette-based, no-bootstrap cycle — every row, including the congruity
 * row, freezes its frozen drawObjs against the <b>Template palette</b>
 * ({@link InputRole#TEMPLATE_PALETTE}), and hues come from 594's
 * dialog-derived (AGAbstractPattern, AG1 hueNum) pair rather than a
 * named 555 anchorPattern.
 *
 * <p>The dialog spec carries:
 * <ul>
 *   <li>the analyzer's pair bound into its <b>594</b> spec
 *       ({@code ABSTRACT_PATTERN} + {@code FIRST_ANCHOR_HUE}) — produced
 *       at dialog time by the analysis classes (pending);</li>
 *   <li>the frozen choice in its <b>031</b> spec
 *       ({@code FROZEN_SET} or {@code FROZEN_SHAPES});</li>
 *   <li>{@code TEMPLATE_PALETTE → templateName} in
 *       {@code inputIdentities} — the boundary loads the palette fresh.</li>
 * </ul>
 *
 * <p>The cook emits {@link CycleKind#INDEPENDENT_FREEZE}: 12 rows of
 * {@code {921/920, 594(pair), 255(1,valueRange), 031(frozen,
 * FREEZE_REFERENCE=TEMPLATE_PALETTE)}} — the recipe table mirrors
 * QuadraticVariety's kernel sites but row 1 is the congruity row (it
 * freezes like every other row) and nothing reads a bootstrap base.
 *
 * <p>{@code RELATION_MATRIX} is a declared <b>required cook input</b> —
 * the boundary checks its presence (D-COOK-10: the dialog's analyzer
 * reads it); the cook itself consumes nothing from the desk today.
 */
public final class FrozenShapesCookTuneUp implements VariationGoalCook {

    @Override
    public VariationCycleSpec cook(BroadCategorySpec spec, CookSpeciesInputs cookSpeciesInputs) {
        if (spec == null || spec.getCategoryType() != BroadCategoryType.FROZEN_SHAPES) {
            throw new IllegalArgumentException(
                    "FrozenShapesCookTuneUp can only cook a FROZEN_SHAPES BroadCategorySpec");
        } // end IF

        AGAbstractPattern abstractPattern = null;
        Integer firstAnchorHue = null;
        Integer frozenSet = null;
        Set<Integer> frozenShapes = null;
        double valueRange = VariationConstants.VALUE_RANGE;
        for (PartialGoalSpec goal : spec.getPartialGoalSpecs()) {
            for (StratgSpec stratg : goal.getStratgSpecs()) {
                if (stratg.getStratgType() == StratgType.ASSIGN_SYNTHETIC_AG_HUES) {
                    abstractPattern = stratg.getAbstractPatternParam(StratgParam.ABSTRACT_PATTERN);
                    firstAnchorHue = stratg.getIntParam(StratgParam.FIRST_ANCHOR_HUE);
                } else if (stratg.getStratgType() == StratgType.FREEZE_SHAPES) {
                    if (stratg.isBound(StratgParam.FROZEN_SET)) {
                        frozenSet = stratg.getIntParam(StratgParam.FROZEN_SET);
                    } // end IF
                    if (stratg.isBound(StratgParam.FROZEN_SHAPES)) {
                        frozenShapes = stratg.getIntSetParam(StratgParam.FROZEN_SHAPES);
                    } // end IF
                } else if (stratg.getStratgType() == StratgType.ASSIGN_OST_DOTS
                        && stratg.isBound(StratgParam.VALUE_RANGE)) {
                    valueRange = stratg.getDoubleParam(StratgParam.VALUE_RANGE);
                } // end IF-ELSE
            } // end FOR
        } // end FOR

        if (abstractPattern == null || firstAnchorHue == null) {
            throw new IllegalArgumentException(
                    "the dialog spec's 594 StratgSpec must bind the analyzer pair "
                            + "(ABSTRACT_PATTERN + FIRST_ANCHOR_HUE) — the dialog-time "
                            + "analysis produces them");
        } // end IF
        if ((frozenSet == null) == (frozenShapes == null)) {
            throw new IllegalArgumentException(
                    "the dialog spec must bind exactly one of FROZEN_SET or FROZEN_SHAPES "
                            + "into its 031 StratgSpec");
        } // end IF
        if (frozenSet != null) {
            FrozenSets.get(frozenSet);   // fail-fast on the table key at cook time
        } // end IF

        List<ArtisticGoalSpec> rows = new ArrayList<>(RECIPE.length);
        for (RecipeRow row : RECIPE) {
            rows.add(buildRow(row, abstractPattern, firstAnchorHue, frozenSet, frozenShapes, valueRange));
        } // end FOR
        return new VariationCycleSpec(CycleKind.INDEPENDENT_FREEZE, rows,
                Set.of(InputRole.TEMPLATE_PALETTE), Map.of());
    } // end method cook


    /**
     * Interim dialog-spec factory (Phase 5): builds the completed
     * {@link BroadCategorySpec} this species' dialog produces — the
     * analyzer pair bound into the 594 spec, the frozen-set table key
     * into the 031 spec, the Template identity, and the species id. The
     * real dialog + analyzer classes land with the species UI; until then
     * callers construct the completed dialog state through here.
     */
    public static BroadCategorySpec dialogSpec(AGAbstractPattern abstractPattern, int firstAnchorHue,
                                               int frozenSet, String templateName) {
        return dialogSpecBase(abstractPattern, firstAnchorHue, templateName)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(
                        new StratgSpec(StratgType.FREEZE_SHAPES)
                                .bind(StratgParam.FROZEN_SET, frozenSet)));
    } // end method dialogSpec


    /** The explicit-shape variant of {@link #dialogSpec} (the userSelectFrozen path). */
    public static BroadCategorySpec dialogSpec(AGAbstractPattern abstractPattern, int firstAnchorHue,
                                               Set<Integer> frozenShapes, String templateName) {
        return dialogSpecBase(abstractPattern, firstAnchorHue, templateName)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(
                        new StratgSpec(StratgType.FREEZE_SHAPES)
                                .bind(StratgParam.FROZEN_SHAPES, frozenShapes)));
    } // end method dialogSpec


    private static BroadCategorySpec dialogSpecBase(AGAbstractPattern abstractPattern, int firstAnchorHue,
                                                    String templateName) {
        return new BroadCategorySpec(BroadCategoryType.FROZEN_SHAPES)
                .setVariationGoalId(VariationGoal.FROZEN_SHAPES_TUNEUP)
                .bindInputIdentity(InputRole.TEMPLATE_PALETTE, templateName)
                .addPartialGoalSpec(new PartialGoalSpec(PartialGoalType.PG3).addStratgSpec(
                        new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                                .bind(StratgParam.ABSTRACT_PATTERN, abstractPattern)
                                .bind(StratgParam.FIRST_ANCHOR_HUE, firstAnchorHue)));
    } // end method dialogSpecBase


    /** Builds one recipe row; every row carries 031 — row 1 is the congruity row. */
    private static ArtisticGoalSpec buildRow(RecipeRow row, AGAbstractPattern abstractPattern,
                                             int firstAnchorHue, Integer frozenSet,
                                             Set<Integer> frozenShapes, double valueRange) {
        List<PartialGoalSpec> goals = new ArrayList<>();

        StratgSpec ag = new StratgSpec(row.agType);
        if (row.agType == StratgType.ASSIGN_AGS) {
            ag.bind(StratgParam.CONTROL_LEVEL, row.first);
        } else {
            ag.bind(StratgParam.FIRST_PREF_LEVEL, row.first)
                    .bind(StratgParam.SECOND_PREF_LEVEL, row.second);
        } // end IF-ELSE
        goals.add(new PartialGoalSpec(PartialGoalType.PG2).addStratgSpec(ag));

        goals.add(new PartialGoalSpec(PartialGoalType.PG3).addStratgSpec(
                new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                        .bind(StratgParam.ABSTRACT_PATTERN, abstractPattern)
                        .bind(StratgParam.FIRST_ANCHOR_HUE, firstAnchorHue)));

        goals.add(new PartialGoalSpec(PartialGoalType.PG4).addStratgSpec(
                new StratgSpec(StratgType.ASSIGN_OST_DOTS)
                        .bind(StratgParam.CONTROL_LEVEL, 1)
                        .bind(StratgParam.VALUE_RANGE, valueRange)));

        StratgSpec freeze = new StratgSpec(StratgType.FREEZE_SHAPES)
                .bind(StratgParam.FREEZE_REFERENCE, InputRole.TEMPLATE_PALETTE);
        if (frozenShapes != null) {
            freeze.bind(StratgParam.FROZEN_SHAPES, frozenShapes);
        } else {
            freeze.bind(StratgParam.FROZEN_SET, frozenSet);
        } // end IF-ELSE
        goals.add(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(freeze));

        return new ArtisticGoalSpec(goals, row.recipeRow);
    } // end method buildRow


    /** One recipe row: the AG stratg + its bindings; every row freezes. */
    private static final class RecipeRow {
        final int recipeRow;
        final StratgType agType;
        final int first;      // 921: controlLevel; 920: firstPrefLevel
        final int second;     // 920 only: secondPrefLevel

        RecipeRow(int recipeRow, StratgType agType, int first, int second) {
            this.recipeRow = recipeRow;
            this.agType = agType;
            this.first = first;
            this.second = second;
        } // end constructor
    } // end class RecipeRow


    private static final StratgType AG = StratgType.ASSIGN_AGS;
    private static final StratgType ALT = StratgType.ALTERNATE_AG_POOLS;

    /**
     * QuadraticVariety's kernel sites minus the bootstrap special-casing:
     * row 1 is the congruity row (921(4) + freeze) — maximal congruity
     * with the Template palette — and every row is independent.
     */
    private static final RecipeRow[] RECIPE = {
            new RecipeRow(1,  AG, 4, -1),   // congruity row — freezes like all rows
            new RecipeRow(2,  AG, 2, -1),
            new RecipeRow(3,  AG, 3, -1),
            new RecipeRow(4,  AG, 1, -1),
            new RecipeRow(5,  ALT, 1, 2),
            new RecipeRow(6,  ALT, 2, 3),
            new RecipeRow(7,  ALT, 3, 4),
            new RecipeRow(8,  ALT, 4, 1),
            new RecipeRow(9,  ALT, 1, 3),
            new RecipeRow(10, ALT, 2, 4),
            new RecipeRow(11, ALT, 3, 1),
            new RecipeRow(12, ALT, 4, 2),
    }; // end array

} // end class FrozenShapesCookTuneUp
