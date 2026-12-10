package com.csurf.variationmodule.varyengine.cooks;

import com.csurf.variationmodule.model.SmartPicContext;
import com.csurf.variationmodule.varyengine.model.CookSpeciesInputs;
import com.csurf.variationmodule.varyengine.model.InputRole;
import com.csurf.variationmodule.varyengine.model.VariationGoal;

import java.util.Objects;


/**
 * The real {@link CookSpeciesInputs} materializer (D-CTX-4): stocks the
 * desk bag by reading {@link SmartPicContext} members at dialog end —
 * replaces the interim factory.
 *
 * <p>For each role the species declares required, the materializer
 * supplies the context member in effect: {@code RELATION_MATRIX} → the
 * context's current RelationMatrix (the analyzer and any cook reading
 * it see the same member in effect at dialog end, D-COOK-10). A role
 * with no context supplier fails loudly — the materializer grows with
 * member kinds as species land.
 */
public final class CookInputsMaterializer {

    private final SmartPicContext context;

    public CookInputsMaterializer(SmartPicContext context) {
        this.context = Objects.requireNonNull(context, "context");
    } // end constructor

    /** Stocks the desk bag with this species' declared required cook-input members. */
    public CookSpeciesInputs forSpecies(VariationGoal species) {
        CookSpeciesInputs bag = CookSpeciesInputs.empty();
        for (InputRole role : species.getRequiredCookInputs()) {
            bag = bag.withMember(role, materialize(role));
        } // end FOR
        return bag;
    } // end method forSpecies

    private Object materialize(InputRole role) {
        return switch (role) {
            case RELATION_MATRIX -> context.relationMatrix();
            default -> throw new IllegalStateException(
                    "SmartPicContext cannot materialize " + role
                            + " — the materializer grows with member kinds (D-COOK-13)");
        };
    } // end method materialize

} // end class CookInputsMaterializer
