package com.csurf.variationmodule.varyengine.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;


/**
 * The VariationGoal registry — one constant per species (the user's
 * selectable goal). Each constant carries a stable {@code externalId}
 * (written into {@link BroadCategorySpec#getVariationGoalId()} at dialog
 * time) and the species' declared cook-input contract: the
 * required/optional {@link InputRole} sets its {@code CookSpeciesInputs}
 * bag must satisfy (Option C — the declaration lives on the enum
 * constant, mirroring {@link StratgType}'s param sets; requiredness-only
 * validation, performed by the cook dispatcher before {@code cook()}).
 *
 * <p>The constant set grows with species; a species is added when its
 * dialog/cook contract is designed.
 */
public enum VariationGoal {

    /**
     * The existing FrozenShapes recipe (the rename target). Its dialog
     * puts everything the recipe needs into the spec — no materialized
     * cook inputs.
     */
    FROZEN_SHAPES_QUADRATIC_VARIETY("FrozenShapesQuadraticVariety",
            EnumSet.noneOf(InputRole.class),
            EnumSet.noneOf(InputRole.class)),

    /**
     * FrozenShapesCookTuneUp — the analyzer reads the RelationMatrix in
     * effect at dialog end, so RELATION_MATRIX is a required cook input
     * over the whole dialog→cook path (D-COOK-10).
     */
    FROZEN_SHAPES_TUNEUP("FrozenShapesTuneUp",
            EnumSet.of(InputRole.RELATION_MATRIX),
            EnumSet.noneOf(InputRole.class)),

    /**
     * FrozenShapesCookCloseSatur — the shared recipe cooked under
     * Descriptor.CLOSE_SATUR (256 pick + all-rows TEMPLATE_PALETTE freeze,
     * INDEPENDENT_FREEZE). TEMPLATE_PALETTE is a row-run Inputs member,
     * not a cook input — no cook-input roles declared.
     */
    FROZEN_SHAPES_CLOSE_SATUR("FrozenShapesCloseSatur",
            EnumSet.noneOf(InputRole.class),
            EnumSet.noneOf(InputRole.class));

    private final String externalId;
    private final Set<InputRole> requiredCookInputs;
    private final Set<InputRole> optionalCookInputs;

    VariationGoal(String externalId,
                  Set<InputRole> requiredCookInputs,
                  Set<InputRole> optionalCookInputs) {
        this.externalId = externalId;
        this.requiredCookInputs = Collections.unmodifiableSet(requiredCookInputs);
        this.optionalCookInputs = Collections.unmodifiableSet(optionalCookInputs);
    } // end constructor

    /** The species name — the stable external ID written on specs. */
    public String getExternalId() {
        return externalId;
    } // end method getExternalId

    public Set<InputRole> getRequiredCookInputs() {
        return requiredCookInputs;
    } // end method getRequiredCookInputs

    public Set<InputRole> getOptionalCookInputs() {
        return optionalCookInputs;
    } // end method getOptionalCookInputs

    /** All declared cook-input roles: required ∪ optional. */
    public Set<InputRole> getDeclaredCookInputs() {
        Set<InputRole> declared = EnumSet.noneOf(InputRole.class);
        declared.addAll(requiredCookInputs);
        declared.addAll(optionalCookInputs);
        return Collections.unmodifiableSet(declared);
    } // end method getDeclaredCookInputs

    public boolean declaresCookInput(InputRole role) {
        return requiredCookInputs.contains(role) || optionalCookInputs.contains(role);
    } // end method declaresCookInput

} // end enum VariationGoal
