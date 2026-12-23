package com.csurf.variationmodule.varyengine.model;


/**
 * The v1 named parameter keys, per DesignPlan §3.1 — positional control/aux is retired.
 * Each key carries a {@link ParamKind}; each {@link StratgType} declares which of these
 * keys it requires (requiredness-only validation: required ⊆ bound).
 */
public enum StratgParam {

    CONTROL_LEVEL("controlLevel", ParamKind.INT),
    FIRST_PREF_LEVEL("firstPrefLevel", ParamKind.INT),
    SECOND_PREF_LEVEL("secondPrefLevel", ParamKind.INT),
    AGHUE_PATTERN("agHuePattern", ParamKind.NAMED_KEY),
    FROZEN_SET("frozenSet", ParamKind.TABLE_KEY),
    FROZEN_SHAPES("frozenShapes", ParamKind.SHAPE_SET),
    /** Which Inputs member supplies the frozen drawObjs' reference colors (an {@link InputRole}). */
    FREEZE_REFERENCE("freezeReference", ParamKind.INPUTS_MEMBER),
    /** Which Inputs member supplies each drawObj's saturation target (an {@link InputRole}). */
    SATURATION_REFERENCE("saturationReference", ParamKind.INPUTS_MEMBER),
    VALUE_RANGE("valueRange", ParamKind.DOUBLE),
    ABSTRACT_PATTERN("abstractPattern", ParamKind.AG_ABSTRACT_PATTERN),
    /** AG1's placement: a USER-FACING hueNum, 1-36 (the AGAbstractPattern's own offsets are code-facing). */
    FIRST_ANCHOR_HUE("firstAnchorHue", ParamKind.INT),
    /** The cycle-shared placed anchorPattern: an {@link AnchorHueSet}, bound by value. */
    ANCHOR_HUE_SET("anchorHueSet", ParamKind.ANCHOR_HUE_SET),
    /** The per-row spread geometry: exactly four {@link Spread}s (AG1..AG4), bound by value. */
    SPREAD_SET("spreadSet", ParamKind.SPREAD_SET),
    /** Row tag (1..12) for a synthetic AGHuePattern's {@code -syntNN} name; debugging aid. */
    ROW_TAG("rowTag", ParamKind.INT);

    private final String externalName;
    private final ParamKind kind;

    StratgParam(String externalName, ParamKind kind) {
        this.externalName = externalName;
        this.kind = kind;
    } // end constructor

    public String getExternalName() {
        return externalName;
    } // end method getExternalName

    public ParamKind getKind() {
        return kind;
    } // end method getKind

} // end enum StratgParam
