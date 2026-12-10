package com.csurf.variationmodule.varyengine.controller;

import com.csurf.core.ApplicationMediator;
import com.csurf.templatecore.storage.TemplateStorage;
import com.csurf.variationmodule.varyengine.model.BroadCategorySpec;
import com.csurf.variationmodule.varyengine.model.InputRole;
import com.csurf.variationmodule.varyengine.model.Inputs;
import com.csurf.variationmodule.varyengine.model.TemplateReferenceColoring;

import java.util.Map;
import java.util.Objects;


/**
 * The boundary pantry loader (fill rule 1 — "spec identity → fresh file
 * load"): resolves each {@link BroadCategorySpec#getInputIdentities()
 * input identity} the dialog bound into an {@code Inputs} member before
 * the driver verifies and folds producedColorings on top.
 *
 * <p>Freshness is the point — a dialog's Template reference could be a
 * stale handle; the loader re-reads the file so the pantry member is
 * authoritative at cycle start.
 *
 * <p>Member-kind metadata on {@link InputRole} is deferred (D-COOK-13),
 * so the role → load-kind mapping lives here until that metadata lands.
 */
public final class BoundaryInputsLoader {

    private final TemplateStorage storage;

    /** Standard loader — its own TemplateStorage. */
    public BoundaryInputsLoader() {
        this(new TemplateStorage(new ApplicationMediator()));
    } // end constructor

    /** Loader over a caller-supplied storage (tests, shared caches). */
    public BoundaryInputsLoader(TemplateStorage storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
    } // end constructor

    /**
     * Stocks the pantry from the spec's bound input identities — the
     * boundary's contribution before producedColorings fold and the
     * driver's restock.
     */
    public Inputs stock(BroadCategorySpec spec) {
        Objects.requireNonNull(spec, "spec");
        Inputs pantry = Inputs.noBase();
        for (Map.Entry<InputRole, String> entry : spec.getInputIdentities().entrySet()) {
            pantry = pantry.withMember(entry.getKey(), load(entry.getKey(), entry.getValue()));
        } // end FOR
        return pantry;
    } // end method stock

    private Object load(InputRole role, String identity) {
        return switch (role) {
            case TEMPLATE_PALETTE, TEMPLATE_PALETTE_A, TEMPLATE_PALETTE_B ->
                    new TemplateReferenceColoring(storage.loadTemplate(identity));
            default -> throw new IllegalStateException(
                    "no loader for Inputs role " + role
                            + " — InputRole member-kind metadata is deferred (D-COOK-13)");
        };
    } // end method load

} // end class BoundaryInputsLoader
