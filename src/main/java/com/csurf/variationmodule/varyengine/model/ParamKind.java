package com.csurf.variationmodule.varyengine.model;


/**
 * The v1 param value kinds (DesignPlan §8.1, revised for AGHuePattern):
 * int/double/table-key plus named-key. TABLE_KEY is an int index into a
 * fixed domain table (e.g., frozen sets); NAMED_KEY is a String canonical
 * name into a named catalog (e.g., {@link AGHuePatterns}) — self-describing
 * and stable across sessions. The kind is descriptive light-schema
 * metadata, not a type-checking framework.
 */
public enum ParamKind {
    INT,
    DOUBLE,
    TABLE_KEY,
    NAMED_KEY,
    /** An immutable set of 1-based shape IDs (e.g., a user-selected frozen set). */
    SHAPE_SET,
    /** An immutable {@link AGAbstractPattern}, bound by value (it has no name or catalog key). */
    AG_ABSTRACT_PATTERN,
    /**
     * Names a member of the per-cycle {@code Inputs} bag — the bound value is
     * an {@link InputRole} enum constant (D-COOK-11).
     */
    INPUTS_MEMBER,
    /** An immutable {@link AnchorHueSet}, bound by value (a cycle-shared placed anchorPattern). */
    ANCHOR_HUE_SET,
    /** An immutable ordered {@code List<Spread>} (AG1..AG4), bound by value — per-row spread geometry. */
    SPREAD_SET
} // end enum ParamKind
