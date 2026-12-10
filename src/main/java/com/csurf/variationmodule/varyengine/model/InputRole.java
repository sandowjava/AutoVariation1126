package com.csurf.variationmodule.varyengine.model;


/**
 * The shared role vocabulary (D-COOK-13): the key type for role-keyed
 * input bags and for {@link StratgParam#FREEZE_REFERENCE}-style
 * {@code INPUTS_MEMBER} bindings.
 *
 * <p>One vocabulary keys <b>three</b> places: {@code CookSpeciesInputs}
 * members (dialog-time objects the species cook consumes), {@code Inputs}
 * members (row-run objects stratgs read), and {@code VariationCycleSpec}'s
 * {@code requiredInputs} / {@code producedColorings} keys. A role is a
 * <b>slot name</b>, not a member type — the member types are the "input
 * color-schematics" (a ReferenceColoring, a RelationMatrix, a
 * {@code PaletteArray}, ...).
 *
 * <p>The constant set grows with species. Convention rule (D-COOK-15):
 * distinguished-purpose members get separate roles
 * ({@code TEMPLATE_PALETTE_A} / {@code TEMPLATE_PALETTE_B}); a homogeneous
 * ordered collection gets one role whose member is a list-like composite.
 */
public enum InputRole {

    /** The bootstrap base — the in-cycle row-1 result consumed by later rows. */
    BASE,

    /** The palette of the user's selected saved Template instance. */
    TEMPLATE_PALETTE,

    /** First Template palette when two are distinguished by purpose (e.g., Hopskotch). */
    TEMPLATE_PALETTE_A,

    /** Second Template palette when two are distinguished by purpose. */
    TEMPLATE_PALETTE_B,

    /** The RelationMatrix in effect at dialog end (TuneUp's analyzer reads it). */
    RELATION_MATRIX

} // end enum InputRole
