package com.csurf.variationmodule.varyengine.model;

import java.util.Objects;
import java.util.Optional;


/**
 * The concrete {@link StratgContext} (Context-A, §7.2).
 * Built per execution: the engine binds facts + live run state +
 * prevForFrozen + nestedStratgToRun; nestedStratgToRun rebinds the same
 * shape to a scratch for a nested call — so a nested Stratg's
 * {@code nested()} is bound to the scratch, not the live state.
 *
 * <p>All bound members are immutable; the Phase-5 artifact slot
 * ({@link #recordAgHuePattern}) is the one mutable cell — written by the
 * row's anchor-assign stratg during {@code execute}, read by the engine
 * once after the stratg loop.
 */
public final class BasicStratgContext implements StratgContext {

    private final RMatrixFacts RMatrixFacts;
    private final RunState runState;
    private final Inputs prevForFrozen;
    private final NestedRunner nestedStratgToRun;   // may be null — non-nesting Stratgs never call it
    private AGHuePattern producedAgHuePattern;      // the Phase-5 artifact slot — null until recorded

    private BasicStratgContext(RMatrixFacts RMatrixFacts, RunState runState, Inputs inputs, NestedRunner nestedRunner) {
        this.RMatrixFacts = Objects.requireNonNull(RMatrixFacts, "facts");
        this.runState = Objects.requireNonNull(runState, "runState");
        this.prevForFrozen = Objects.requireNonNull(inputs, "prevForFrozen");
        this.nestedStratgToRun = nestedRunner;
    } // end private constructor

    public static BasicStratgContext of(RMatrixFacts RMatrixFacts, RunState runState, Inputs inputs, NestedRunner nestedRunner) {
        return new BasicStratgContext(RMatrixFacts, runState, inputs, nestedRunner);
    } // end method of

    /** Context for a Stratg that cannot nest (5a executables, tests). */
    public static BasicStratgContext withoutRunner(RMatrixFacts RMatrixFacts, RunState runState, Inputs inputs) {
        return new BasicStratgContext(RMatrixFacts, runState, inputs, null);
    } // end method withoutRunner

    @Override
    public RMatrixFacts facts() {
        return RMatrixFacts;
    } // end method facts

    @Override
    public RunState runState() {
        return runState;
    } // end method runState

    @Override
    public Inputs inputs() {
        return prevForFrozen;
    } // end method inputs

    @Override
    public NestedRunner nested() {
        if (nestedStratgToRun == null) {
            throw new IllegalStateException(
                    "no nested runner bound to this context — nested Stratgs require ctx.nested()");
        } // end IF
        return nestedStratgToRun;
    } // end method nested

    @Override
    public void recordAgHuePattern(AGHuePattern pattern) {
        Objects.requireNonNull(pattern, "pattern");
        if (producedAgHuePattern != null) {
            throw new IllegalStateException(
                    "an AGHuePattern is already recorded on this context ("
                            + producedAgHuePattern.getName() + ") — a row binds one"
                            + " anchor-assign stratg (555/594/595), not two");
        } // end IF
        producedAgHuePattern = pattern;
    } // end method recordAgHuePattern

    @Override
    public Optional<AGHuePattern> producedAgHuePattern() {
        return Optional.ofNullable(producedAgHuePattern);
    } // end method producedAgHuePattern

} // end class BasicStratgContext
