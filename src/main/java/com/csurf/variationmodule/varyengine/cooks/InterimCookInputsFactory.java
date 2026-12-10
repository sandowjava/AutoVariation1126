package com.csurf.variationmodule.varyengine.cooks;

import com.csurf.variationmodule.varyengine.model.CookSpeciesInputs;
import com.csurf.variationmodule.varyengine.model.VariationGoal;


/**
 * The interim materializer (Phase 3): fills the {@link CookSpeciesInputs}
 * bag for a species until {@code SmartPicContext} lands and absorbs the
 * materializer role (D-CTX-4).
 *
 * <p>Today it supplies only what no-species-declares-roles needs —
 * the empty bag. A species with declared required roles (e.g.
 * {@code FROZEN_SHAPES_TUNEUP}'s {@code RELATION_MATRIX}) is out of its
 * reach: the interim factory fails loudly rather than silently dispatch
 * with an understocked bag (the dispatcher's boundary check would catch
 * it anyway; failing here names the real cause).
 */
public final class InterimCookInputsFactory {

    private InterimCookInputsFactory() {
    } // end private constructor

    /** The desk bag for a species — empty today, materialized by SmartPicContext later. */
    public static CookSpeciesInputs forSpecies(VariationGoal goal) {
        if (!goal.getRequiredCookInputs().isEmpty()) {
            throw new UnsupportedOperationException(
                    goal.getExternalId() + " requires cook inputs " + goal.getRequiredCookInputs()
                            + " — the interim factory supplies none; SmartPicContext (D-CTX-4) "
                            + "is the real materializer");
        } // end IF
        return CookSpeciesInputs.empty();
    } // end method forSpecies

} // end class InterimCookInputsFactory
