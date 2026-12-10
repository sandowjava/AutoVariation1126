package com.csurf.variationmodule.varyengine.model;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;


/**
 * The "cook" for the FrozenShapes broad category (step 6): the
 * category is a factory that produces
 * {@link VariationConstants#STANDARD_VARIATION_COUNT} fully-specified
 * {@link ArtisticGoalSpec}s — <b>specs only, it runs nothing</b>.
 *
 * <p>The recipe table is a faithful transcription of
 * {@code BroadCategoryFrozenShapes.createAndRun12Variations} plus
 * {@code StratgForSetAFakeStartFrozen999}'s verified inner kernel set:
 * <ul>
 *   <li><b>Row 1 = the bootstrap spec</b> {@code {921(4), 555(3,agHuePattern),
 *       255(1)}} — the 999 decomposition (Option B): it consumes no base
 *       and no freeze goal; the driver runs it first and promotes the
 *       result to the shared base.</li>
 *   <li><b>Rows 2–12 = the 11 processed-case kernel sites</b>:
 *       rows 2–4 → {@code 921(2)/921(3)/921(1)} with 555 controls
 *       {@code 2/3/4}; rows 5–12 → {@code 920(first,second)} alternating
 *       {@code (1,2)(2,3)(3,4)(4,1)(1,3)(2,4)(3,1)(4,2)} with 555
 *       control 2. Every row carries the same {@code 255(1,valueRange)}
 *       and the same {@code 031(frozenSet)}.</li>
 * </ul>
 *
 * <p>Uniform dialog bindings — {@code agHuePattern}, {@code frozenSet},
 * {@code valueRange} — are filled into the rows' open params at cook
 * time (defaults live at the binding layer: {@code valueRange} defaults
 * to {@link VariationConstants#VALUE_RANGE}). Legacy 999 is not
 * represented: row 1's spec + driver ordering + injected base replace it.
 */
public final class FrozenShapesCategory {

    /** The partial-goal types this category produces (row 1 omits PG1A). */
    public static final Set<PartialGoalType> REQUIRED_GOAL_TYPES = EnumSet.of(
            PartialGoalType.PG2, PartialGoalType.PG3, PartialGoalType.PG4, PartialGoalType.PG1A);

    private final int howManyVariations;

    /** Standard cook — the fixed 12-row recipe. */
    public FrozenShapesCategory() {
        this(VariationConstants.STANDARD_VARIATION_COUNT);
    } // end constructor

    /**
     * Explicit count — the recipe table is fixed at 12 rows
     * (the bootstrap spec + 11 processed-case kernel sites), so any
     * other count is an explicit error, per step 6.
     */
    public FrozenShapesCategory(int howManyVariations) {
        if (howManyVariations != VariationConstants.STANDARD_VARIATION_COUNT) {
            throw new IllegalArgumentException(
                    "the FrozenShapes recipe table is fixed at "
                            + VariationConstants.STANDARD_VARIATION_COUNT
                            + " rows; got howManyVariations=" + howManyVariations);
        } // end IF
        this.howManyVariations = howManyVariations;
    } // end constructor



    /**
     * Cook from a dialog-produced {@link BroadCategorySpec}: validates
     * the category type, extracts the uniform bindings from the
     * template's member StratgSpecs — {@code AGHUE_PATTERN} from the
     * 555 spec, {@code FROZEN_SET} or {@code FROZEN_SHAPES} from the 031 spec,
     * {@code VALUE_RANGE} from the
     * 255 spec (default {@link VariationConstants#VALUE_RANGE} when the
     * template leaves it open).
     */
    public List<ArtisticGoalSpec> cook(BroadCategorySpec categorySpec) {
        return cook(categorySpec, Descriptor.QUADRATIC);
    } // end method cook(BroadCategorySpec)



    /**
     * The species-recipe-descriptor overload: same extraction, but the
     * {@code VALUE_RANGE} read keys on the descriptor's pick type — a
     * closeSatur dialog spec carries the 256 spec, not 255.
     */
    public List<ArtisticGoalSpec> cook(BroadCategorySpec categorySpec, Descriptor descriptor) {
        if (categorySpec == null
                || categorySpec.getCategoryType() != BroadCategoryType.FROZEN_SHAPES) {
            throw new IllegalArgumentException(
                    "FrozenShapesCategory can only cook a FROZEN_SHAPES BroadCategorySpec");
        } // end IF

        String agHuePattern = null;
        Integer frozenSet = null;
        Set<Integer> frozenShapes = null;
        double valueRange = VariationConstants.VALUE_RANGE;
        for (PartialGoalSpec goal : categorySpec.getPartialGoalSpecs()) {
            for (StratgSpec stratg : goal.getStratgSpecs()) {
                if (stratg.getStratgType() == StratgType.ASSIGN_ANCHOR_HUES
                        && stratg.isBound(StratgParam.AGHUE_PATTERN)) {
                    agHuePattern = stratg.getStringParam(StratgParam.AGHUE_PATTERN);
                } else if (stratg.getStratgType() == StratgType.FREEZE_SHAPES) {
                    if (stratg.isBound(StratgParam.FROZEN_SET)) {
                        frozenSet = stratg.getIntParam(StratgParam.FROZEN_SET);
                    } // end IF
                    if (stratg.isBound(StratgParam.FROZEN_SHAPES)) {
                        frozenShapes = stratg.getIntSetParam(StratgParam.FROZEN_SHAPES);
                    } // end IF
                } else if (stratg.getStratgType() == descriptor.pickPolicy().stratgType()
                        && stratg.isBound(StratgParam.VALUE_RANGE)) {
                    valueRange = stratg.getDoubleParam(StratgParam.VALUE_RANGE);
                } // end IF-ELSE
            } // end FOR
        } // end FOR

        if (agHuePattern == null) {
            throw new IllegalArgumentException(
                    "the category spec binds no AGHUE_PATTERN — the dialog must bind "
                            + "a canonical AGHuePatterns name into its 555 StratgSpec "
                            + "(" + AGHuePatterns.count() + " entries in catalog)");
        } // end IF
        if ((frozenSet == null) == (frozenShapes == null)) {
            throw new IllegalArgumentException(
                    "the category spec must bind exactly one of FROZEN_SET (a frozenSet "
                            + "index 0.." + (FrozenSets.FROZEN_SET_COUNT - 1) + ") or "
                            + "FROZEN_SHAPES (an explicit shape set) into its 031 StratgSpec");
        } // end IF
        return frozenShapes != null
                ? cook(agHuePattern, frozenShapes, valueRange, descriptor)
                : cook(agHuePattern, frozenSet, valueRange, descriptor);
    } // end method cook(BroadCategorySpec, Descriptor)



    /** Cook with the standard valueRange default. */
    public List<ArtisticGoalSpec> cook(String agHuePattern, int frozenSet) {
        return cook(agHuePattern, frozenSet, VariationConstants.VALUE_RANGE);
    } // end method cook(String, int)



    /** Cook with the standard valueRange default, using an explicit frozen-shape set. */
    public List<ArtisticGoalSpec> cook(String agHuePattern, Set<Integer> frozenShapes) {
        return cook(agHuePattern, frozenShapes, VariationConstants.VALUE_RANGE);
    } // end method cook(String, Set)



    /**
     * Emits the 12 fully-specified {@link ArtisticGoalSpec}s in recipe
     * order (row 1 = bootstrap). Table-key bounds are validated here —
     * bad keys fail loudly at cook time rather than inside a run.
     */
    public List<ArtisticGoalSpec> cook(String agHuePattern, int frozenSet, double valueRange) {
        return cook(agHuePattern, frozenSet, valueRange, Descriptor.QUADRATIC);
    } // end method cook(String, int, double)



    /** The descriptor overload of {@link #cook(String, int, double)}. */
    public List<ArtisticGoalSpec> cook(String agHuePattern, int frozenSet, double valueRange,
                                     Descriptor descriptor) {
        // fail-fast on table keys (specs remain self-contained — these are bound values, not defaults)
        AGHuePatterns.get(agHuePattern);
        FrozenSets.get(frozenSet);

        List<ArtisticGoalSpec> results = new ArrayList<>(howManyVariations);
        for (RecipeRow row : RECIPE) {
            results.add(buildRow(row, agHuePattern, frozenSet, null, valueRange, descriptor));
        } // end FOR
        return results;
    } // end method cook(String, int, double, Descriptor)



    /**
     * Emits the 12 fully-specified {@link ArtisticGoalSpec}s in recipe
     * order (row 1 = bootstrap), binding an explicit frozen-shape set
     * (the userSelectFrozen path) instead of a {@link FrozenSets} table key.
     * Shape-ID membership is NOT checked here — only the run knows valid
     * IDs; {@code FreezeShapesStratg} validates them at execute time.
     */
    public List<ArtisticGoalSpec> cook(String agHuePattern, Set<Integer> frozenShapes, double valueRange) {
        return cook(agHuePattern, frozenShapes, valueRange, Descriptor.QUADRATIC);
    } // end method cook(String, Set, double)



    /** The descriptor overload of {@link #cook(String, Set, double)}. */
    public List<ArtisticGoalSpec> cook(String agHuePattern, Set<Integer> frozenShapes, double valueRange,
                                     Descriptor descriptor) {
        // the named key still fails fast; set membership is a run-time concern
        AGHuePatterns.get(agHuePattern);
        Set<Integer> shapes = Set.copyOf(Objects.requireNonNull(frozenShapes, "frozenShapes"));

        List<ArtisticGoalSpec> results = new ArrayList<>(howManyVariations);
        for (RecipeRow row : RECIPE) {
            results.add(buildRow(row, agHuePattern, null, shapes, valueRange, descriptor));
        } // end FOR
        return results;
    } // end method cook(String, Set, double, Descriptor)



    // ---------- the recipe table ----------

    /** Builds one recipe row; exactly one of frozenSet / frozenShapes is non-null (XOR by construction). */
    private ArtisticGoalSpec buildRow(RecipeRow row, String agHuePattern,
                                      Integer frozenSet, Set<Integer> frozenShapes,
                                      double valueRange, Descriptor descriptor) {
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
                new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)
                        .bind(StratgParam.CONTROL_LEVEL, row.hueControl)
                        .bind(StratgParam.AGHUE_PATTERN, agHuePattern)));

        goals.add(new PartialGoalSpec(PartialGoalType.PG4).addStratgSpec(
                descriptor.pickPolicy().colorSpec(valueRange)));

        if (row.freeze || descriptor.freezeCoverage() == FreezeCoverage.ALL_ROWS) {
            StratgSpec freeze = new StratgSpec(StratgType.FREEZE_SHAPES);
            freeze.bind(StratgParam.FREEZE_REFERENCE, descriptor.freezeReference());
            if (frozenShapes != null) {
                freeze.bind(StratgParam.FROZEN_SHAPES, frozenShapes);
            } else {
                freeze.bind(StratgParam.FROZEN_SET, frozenSet);
            } // end IF-ELSE
            goals.add(new PartialGoalSpec(PartialGoalType.PG1A).addStratgSpec(freeze));
        } // end IF

        return new ArtisticGoalSpec(goals, row.recipeRow);
    } // end method buildRow



    // ---------- the species-recipe descriptor (the Alternative-A seam, analysis doc §9) ----------

    /**
     * How a row's PG4 ostDot spec is built — the pick difference between
     * species. Each constant owns the {@link StratgType} its dialog spec
     * carries (the {@code VALUE_RANGE} extraction keys on it) and emits the
     * finished color-phase spec.
     */
    public enum OstDotPickPolicy {
        /** 255: first candidate in fill-order scan — the legacy Quadratic pick. */
        FIRST_IN_SCAN(StratgType.ASSIGN_OST_DOTS) {
            @Override
            StratgSpec colorSpec(double valueRange) {
                return new StratgSpec(StratgType.ASSIGN_OST_DOTS)
                        .bind(StratgParam.CONTROL_LEVEL, 1)   // inert on 255 — provenance parity
                        .bind(StratgParam.VALUE_RANGE, valueRange);
            } // end method colorSpec
        },
        /** 256: candidate nearest in absolute saturation to the Template palette's per-drawObj saturation. */
        CLOSEST_SATURATION(StratgType.ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR) {
            @Override
            StratgSpec colorSpec(double valueRange) {
                return new StratgSpec(StratgType.ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR)
                        .bind(StratgParam.VALUE_RANGE, valueRange)
                        .bind(StratgParam.SATURATION_REFERENCE, InputRole.TEMPLATE_PALETTE);
            } // end method colorSpec
        };

        private final StratgType stratgType;

        OstDotPickPolicy(StratgType stratgType) {
            this.stratgType = stratgType;
        } // end constructor

        StratgType stratgType() {
            return stratgType;
        } // end method stratgType

        abstract StratgSpec colorSpec(double valueRange);
    } // end enum OstDotPickPolicy


    /** Which rows carry the freeze goal — the table's flags, or every row (INDEPENDENT_FREEZE species). */
    public enum FreezeCoverage {
        TABLE_DRIVEN, ALL_ROWS
    } // end enum FreezeCoverage


    /**
     * The three cycle-uniform recipe choices that vary per species sharing
     * this recipe table: the PG4 pick policy, the role bound into
     * {@code FREEZE_REFERENCE}, and which rows emit the freeze goal. One
     * constant per species; adding a species = adding one constant.
     */
    public static final class Descriptor {
        /** Quadratic Variety — first-in-scan pick, bootstrap-base freeze, rows 2–12 frozen. */
        public static final Descriptor QUADRATIC =
                new Descriptor(OstDotPickPolicy.FIRST_IN_SCAN, InputRole.BASE, FreezeCoverage.TABLE_DRIVEN);
        /** closeSatur — nearest-saturation pick against the Template palette; every row freezes to it. */
        public static final Descriptor CLOSE_SATUR =
                new Descriptor(OstDotPickPolicy.CLOSEST_SATURATION, InputRole.TEMPLATE_PALETTE,
                        FreezeCoverage.ALL_ROWS);

        private final OstDotPickPolicy pickPolicy;
        private final InputRole freezeReference;
        private final FreezeCoverage freezeCoverage;

        private Descriptor(OstDotPickPolicy pickPolicy, InputRole freezeReference,
                           FreezeCoverage freezeCoverage) {
            this.pickPolicy = pickPolicy;
            this.freezeReference = freezeReference;
            this.freezeCoverage = freezeCoverage;
        } // end constructor

        public OstDotPickPolicy pickPolicy() {
            return pickPolicy;
        } // end method pickPolicy

        public InputRole freezeReference() {
            return freezeReference;
        } // end method freezeReference

        public FreezeCoverage freezeCoverage() {
            return freezeCoverage;
        } // end method freezeCoverage

    } // end class Descriptor



    /** One recipe row: the AG stratg + its bindings, the 555 control, and the freeze flag. */
    private static final class RecipeRow {
        final int recipeRow;
        final StratgType agType;
        final int first;      // 921: controlLevel; 920: firstPrefLevel
        final int second;     // 920 only: secondPrefLevel
        final int hueControl; // 555's vestigial controlLevel (recorded for provenance)
        final boolean freeze; // rows 2–12 carry the freeze goal; row 1 (bootstrap) does not

        RecipeRow(int recipeRow, StratgType agType, int first, int second, int hueControl, boolean freeze) {
            this.recipeRow = recipeRow;
            this.agType = agType;
            this.first = first;
            this.second = second;
            this.hueControl = hueControl;
            this.freeze = freeze;
        } // end constructor

    } // end class RecipeRow



    private static final StratgType AG = StratgType.ASSIGN_AGS;
    private static final StratgType ALT = StratgType.ALTERNATE_AG_POOLS;

    /** Transcription of the 11 kernel sites + the 999 inner kernel set (row 1). */
    private static final RecipeRow[] RECIPE = {
            new RecipeRow(1,  AG, 4, -1, 3, false),   // bootstrap — 999's inner {921(4),555(3),255(1)}
            new RecipeRow(2,  AG, 2, -1, 2, true),
            new RecipeRow(3,  AG, 3, -1, 3, true),
            new RecipeRow(4,  AG, 1, -1, 4, true),
            new RecipeRow(5,  ALT, 1, 2, 2, true),
            new RecipeRow(6,  ALT, 2, 3, 2, true),
            new RecipeRow(7,  ALT, 3, 4, 2, true),
            new RecipeRow(8,  ALT, 4, 1, 2, true),
            new RecipeRow(9,  ALT, 1, 3, 2, true),
            new RecipeRow(10, ALT, 2, 4, 2, true),
            new RecipeRow(11, ALT, 3, 1, 2, true),
            new RecipeRow(12, ALT, 4, 2, 2, true),
    }; // end array


} // end class FrozenShapesCategory
