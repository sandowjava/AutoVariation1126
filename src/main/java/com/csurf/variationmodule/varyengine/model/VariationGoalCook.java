package com.csurf.variationmodule.varyengine.model;


/**
 * The species-cook contract: a {@link BroadCategorySpec} (identities and
 * bound values — the completed dialog state) plus a {@link CookSpeciesInputs}
 * bag (materialized dialog-time objects) in, a declared
 * {@link VariationCycleSpec} out.
 *
 * <p>The governing invariant: the cook creates all
 * {@link VariationConstants#STANDARD_VARIATION_COUNT} row recipes at cook
 * time. The driver only sequences rows, stocks and verifies the pantry,
 * and executes — variations are never created at driver time.
 *
 * <p>The cook dispatcher performs the boundary coherence check before
 * this method runs (declared required cook-input roles present, spec
 * identity ↔ bag coherence where checkable); a cook may still validate
 * anything the boundary cannot.
 */
public interface VariationGoalCook {

    VariationCycleSpec cook(BroadCategorySpec spec, CookSpeciesInputs cookSpeciesInputs);

} // end interface VariationGoalCook
