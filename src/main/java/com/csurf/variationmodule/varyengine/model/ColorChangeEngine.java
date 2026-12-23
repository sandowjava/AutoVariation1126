package com.csurf.variationmodule.varyengine.model;

import com.csurf.variationmodule.varyengine.model.stratgs.DefaultNestedRunner;
import com.csurf.variationmodule.varyengine.model.stratgs.StratgResolver;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;


/**
 * The single-artGoalSpec execution engine (step 7): executes one
 * {@link ArtisticGoalSpec} on a fresh {@link VariationRunState} and
 * materializes a {@link VariationResult}.
 *
 * <p>Scheduling: the artGoalSpec's StratgSpecs are flattened and executed in
 * <b>descending Stratg-ID order</b> (parent §4.4) — for the slice-1
 * rows that is 921/920 → 555 → 255 → 031: AGs, hues, dots, freeze-last.
 * PartialGoal grouping is provenance only.
 *
 * <p>Each Stratg gets a {@link BasicStratgContext} bound to the same
 * live state, the run's inputs, and a {@link DefaultNestedRunner}
 * bound to live (Context-A). The decided layer accumulates writes; the
 * shared base supplies effective values for frozen shapes at read /
 * materialize time — which is also where the end-of-run completeness
 * check runs (missing effective values name shape + channel).
 */
public final class ColorChangeEngine {

    /**
     * The single engine entry point (baseline D2): executes one
     * {@link ArtisticGoalSpec} on a fresh {@link VariationRunState} and
     * materializes a {@link VariationResult}.
     *
     * <p>The run state's freeze reference is resolved from the row spec
     * itself: the 031 spec's required {@code FREEZE_REFERENCE} binding
     * names an {@link InputRole} whose member must be stocked in
     * {@code inputs} (D-COOK-11 — the driver's pantry-stock check makes
     * this a stock-time failure, but the engine still fails loudly on a
     * missing member rather than run silently wrong). A row with no 031
     * spec runs on {@code noBase()} state (e.g. the bootstrap row).
     */
    public VariationResult execute(ArtisticGoalSpec someArtGoalSpec, RMatrixFacts RMatrixFacts, Inputs inputs) {
        Objects.requireNonNull(someArtGoalSpec, "someArtGoalSpec");
        Objects.requireNonNull(RMatrixFacts, "facts");
        Objects.requireNonNull(inputs, "inputs");
        return run(someArtGoalSpec, RMatrixFacts, resolveState(someArtGoalSpec, RMatrixFacts, inputs), inputs);
    } // end method execute

    /**
     * The run state for a row: {@code withBase} on the freeze reference
     * when the row carries an 031 spec, {@code noBase} otherwise.
     */
    private VariationRunState resolveState(ArtisticGoalSpec rowSpec, RMatrixFacts RMatrixFacts, Inputs inputs) {
        StratgSpec freeze = rowSpec.flattenStratgSpecs().stream()
                .filter(s -> s.getStratgType() == StratgType.FREEZE_SHAPES)
                .findFirst()
                .orElse(null);
        if (freeze == null) {
            return VariationRunState.noBase(RMatrixFacts.numShapes());
        } // end IF
        InputRole referenceRole = freeze.getInputRoleParam(StratgParam.FREEZE_REFERENCE);
        return VariationRunState.withBase(RMatrixFacts.numShapes(),
                inputs.coloring(referenceRole).orElseThrow(() -> new IllegalStateException(
                        "row's FREEZE_REFERENCE names " + referenceRole
                                + " but that member is not stocked in the Inputs pantry")));
    } // end method resolveState

    private VariationResult run(ArtisticGoalSpec someArtGoalSpec, RMatrixFacts RMatrixFacts,
                                VariationRunState state, Inputs inputs) {
        List<StratgSpec> flat = new ArrayList<>(someArtGoalSpec.flattenStratgSpecs());
        flat.sort(Comparator.comparingInt((StratgSpec s) -> s.getStratgType().getId()).reversed());

        for (StratgSpec stratgSpec : flat) {
            if (!stratgSpec.isFullySpecified()) {
                throw new IllegalStateException(
                        "engine refuses the open stratgSpec " + stratgSpec
                                + " — the cook binds every required param");
            } // end IF
        } // end FOR

        NestedRunner runner = DefaultNestedRunner.boundTo(RMatrixFacts, state, inputs);
        StratgContext ctx = BasicStratgContext.of(RMatrixFacts, state, inputs, runner);
        for (StratgSpec stratgSpec : flat) {
            StratgResolver.resolve(stratgSpec.getStratgType()).execute(ctx, stratgSpec);
        } // end FOR

        // palette + provenance + the retained anchorPattern; completeness check names shape+channel
        return state.materialize(someArtGoalSpec,
                ctx.producedAgHuePattern().orElse(null));
    } // end method run

} // end class ColorChangeEngine
