package com.csurf.variationmodule.varyengine.model;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;


/**
 * The layer between the dialog and the species cook (Phase 3): resolves
 * the spec's {@code variationGoalId} to a cook through the catalog,
 * performs the <b>real</b> boundary coherence check, then invokes
 * {@link VariationGoalCook#cook}. Any violation fails loudly
 * <i>before</i> {@code cook()} runs — the check is enforcement, not
 * convention.
 *
 * <p>Boundary checks:
 * <ul>
 *   <li>the spec names a species and the species is registered;</li>
 *   <li>every declared <b>required</b> cook-input role is present in the
 *       {@link CookSpeciesInputs} bag;</li>
 *   <li>the bag carries no <b>undeclared</b> role (a stray member means
 *       the materializer filled the bag for the wrong species);</li>
 *   <li>the spec's category matches the catalog entry's family — the
 *       checkable part of "spec is for this species".</li>
 * </ul>
 *
 * <p>The {@link CookSpeciesInputs} bag <b>terminates here</b>: it is
 * consumed by the cook and never crosses into the engine.
 */
public final class CookDispatcher {

    private final VariationGoalCatalog catalog;

    public CookDispatcher(VariationGoalCatalog catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    } // end constructor

    /**
     * Resolves, checks, and invokes — returns the declared
     * {@link VariationCycleSpec} the species cook emits.
     */
    public VariationCycleSpec dispatch(BroadCategorySpec spec, CookSpeciesInputs cookSpeciesInputs) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(cookSpeciesInputs, "cookSpeciesInputs");

        VariationGoal goal = spec.getVariationGoalId();
        if (goal == null) {
            throw new IllegalArgumentException(
                    "the BroadCategorySpec names no variationGoalId — the dialog must set "
                            + "the selected species before dispatch");
        } // end IF

        VariationGoalCatalog.Entry entry = catalog.get(goal);   // loud on unregistered species

        // 1) every declared required cook-input role must be stocked
        Set<InputRole> missing = EnumSet.noneOf(InputRole.class);
        for (InputRole role : goal.getRequiredCookInputs()) {
            if (!cookSpeciesInputs.has(role)) {
                missing.add(role);
            } // end IF
        } // end FOR
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    goal.getExternalId() + " requires cook inputs " + goal.getRequiredCookInputs()
                            + " but the CookSpeciesInputs bag lacks " + missing
                            + " (stocked: " + cookSpeciesInputs.roles() + ")");
        } // end IF

        // 2) no undeclared member — a stray role means the bag was filled
        //    for a different species (materialization bug)
        Set<InputRole> undeclared = EnumSet.noneOf(InputRole.class);
        for (InputRole role : cookSpeciesInputs.roles()) {
            if (!goal.declaresCookInput(role)) {
                undeclared.add(role);
            } // end IF
        } // end FOR
        if (!undeclared.isEmpty()) {
            throw new IllegalStateException(
                    goal.getExternalId() + " declares cook inputs " + goal.getDeclaredCookInputs()
                            + " but the bag carries undeclared " + undeclared
                            + " — the bag was materialized for the wrong species");
        } // end IF

        // 3) category ↔ family coherence (the checkable part of
        //    "spec is for this species")
        String specCategory = spec.getCategoryType().getExternalId();
        if (!specCategory.equals(entry.familyId())) {
            throw new IllegalArgumentException(
                    "spec category " + specCategory + " does not match "
                            + goal.getExternalId() + "'s family " + entry.familyId());
        } // end IF

        return entry.cook().cook(spec, cookSpeciesInputs);
    } // end method dispatch

} // end class CookDispatcher
