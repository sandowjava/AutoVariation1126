package com.csurf.variationmodule.varyengine.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;


/**
 * The slice-1 Stratg registry, per DesignPlan §3 and Detailed Plan step 2.
 * Each type carries: {@code id} (the legacy number — the sequencing contract,
 * sorts descending at run time), {@link Phase}, and a light param schema
 * (declared = required ∪ optional; requiredness-only validation).
 *
 * The legacy numbers are the stable external IDs; enum names are the clean
 * class names (OQ6). A registry that can grow (parallel per-phase shells,
 * ID-space widening) remains favored long-term — see Detailed Plan step 2.
 */
public enum StratgType {

    ASSIGN_AGS(921, "921", Phase.AG,
            EnumSet.of(StratgParam.CONTROL_LEVEL),
            EnumSet.noneOf(StratgParam.class)),

    ALTERNATE_AG_POOLS(920, "920", Phase.AG,
            EnumSet.of(StratgParam.FIRST_PREF_LEVEL, StratgParam.SECOND_PREF_LEVEL),
            EnumSet.noneOf(StratgParam.class)),

    ASSIGN_ANCHOR_HUES(555, "555", Phase.HUE,
            EnumSet.of(StratgParam.AGHUE_PATTERN, StratgParam.CONTROL_LEVEL),
            EnumSet.noneOf(StratgParam.class)),

    // 594 runs before 555 (descending ids) — a row binds one or the other, never both.
    ASSIGN_SYNTHETIC_AG_HUES(594, "594", Phase.HUE,
            EnumSet.of(StratgParam.ABSTRACT_PATTERN, StratgParam.FIRST_ANCHOR_HUE),
            EnumSet.noneOf(StratgParam.class)),

    // 595 = the spread-varying sibling of 594 (Approach B): a cycle-shared
    // AnchorHueSet plus a per-row Spread list joined with RMatrixFacts
    // .spreadLocation. SPREAD_SET optional: absent -> four Spread.ZEROs (the
    // compat identity). ROW_TAG optional: absent -> the "-synt" name. One
    // anchor-assign stratg per row, same as the 594/555 rule.
    ASSIGN_ANCHORED_SPREAD_HUES(595, "595", Phase.HUE,
            EnumSet.of(StratgParam.ANCHOR_HUE_SET),
            EnumSet.of(StratgParam.SPREAD_SET, StratgParam.ROW_TAG)),

    ASSIGN_OST_DOTS(255, "255", Phase.COLOR,
            EnumSet.of(StratgParam.CONTROL_LEVEL, StratgParam.VALUE_RANGE),
            EnumSet.noneOf(StratgParam.class)),

    // 256 = the closeSatur pick: the same valueTarget ± valueRange candidate
    // window as 255, but selects the candidate nearest in absolute saturation
    // to the SATURATION_REFERENCE member (an Inputs role — TEMPLATE_PALETTE
    // for closeSatur). CONTROL_LEVEL is deliberately dropped: on 255 it is
    // bound-but-inert. The name reserves the ASSIGN_OST_DOTS_VALUE_* family
    // for future saturation-flavor stratgs (LOW_SATUR, LEVEL_SATUR, ...).
    ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR(256, "256", Phase.COLOR,
            EnumSet.of(StratgParam.VALUE_RANGE, StratgParam.SATURATION_REFERENCE),
            EnumSet.noneOf(StratgParam.class)),

    // 031 accepts two alternate ways to name the frozen shapes — a FrozenSets
    // table key (frozenSet) or an explicit shape-ID set (frozenShapes). Both
    // optional: "exactly one bound" is enforced by FreezeShapesStratg.execute
    // and by-construction in FrozenShapesCategory.cook. FREEZE_REFERENCE is
    // required (D-COOK-11): it names which Inputs member the freeze reads
    // its reference colors from — the driver checks resolution at
    // pantry-stock time.
    FREEZE_SHAPES(31, "031", Phase.OVERRIDE,
            EnumSet.of(StratgParam.FREEZE_REFERENCE),
            EnumSet.of(StratgParam.FROZEN_SET, StratgParam.FROZEN_SHAPES));

    private final int id;
    private final String externalId;   // written exactly as legacy: "031", "921", ...
    private final Phase phase;
    private final Set<StratgParam> requiredParams;
    private final Set<StratgParam> optionalParams;

    StratgType(int id, String externalId, Phase phase,
               Set<StratgParam> requiredParams, Set<StratgParam> optionalParams) {
        this.id = id;
        this.externalId = externalId;
        this.phase = phase;
        this.requiredParams = Collections.unmodifiableSet(requiredParams);
        this.optionalParams = Collections.unmodifiableSet(optionalParams);
    } // end constructor

    public int getId() {
        return id;
    } // end method getId

    /** The legacy Stratg number written exactly — the stable external ID. */
    public String getExternalId() {
        return externalId;
    } // end method getExternalId

    public Phase getPhase() {
        return phase;
    } // end method getPhase

    public Set<StratgParam> getRequiredParams() {
        return requiredParams;
    } // end method getRequiredParams

    public Set<StratgParam> getOptionalParams() {
        return optionalParams;
    } // end method getOptionalParams

    /** All declared params: required ∪ optional. Binding a key outside this set is an error. */
    public Set<StratgParam> getDeclaredParams() {
        Set<StratgParam> declared = EnumSet.noneOf(StratgParam.class);
        declared.addAll(requiredParams);
        declared.addAll(optionalParams);
        return Collections.unmodifiableSet(declared);
    } // end method getDeclaredParams

    public boolean declares(StratgParam param) {
        return requiredParams.contains(param) || optionalParams.contains(param);
    } // end method declares

} // end enum StratgType
