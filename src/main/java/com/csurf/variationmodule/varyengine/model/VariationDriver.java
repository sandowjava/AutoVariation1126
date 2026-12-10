package com.csurf.variationmodule.varyengine.model;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;


/**
 * The 12-run cycle driver (declared-contract dispatch, Phase 4): runs a
 * cooked {@link VariationCycleSpec} <b>in recipe order</b> and returns the
 * {@link VariationResult}s. It sequences rows, stocks and verifies the
 * pantry, and executes — it never creates variations.
 *
 * <p>Pantry fill rules:
 * <ul>
 *   <li><b>spec identity → fresh file load</b> — boundary-stocked
 *       members arrive in {@code boundaryStocked} (the loader seam for
 *       species whose rows need dialog-independent loads).</li>
 *   <li><b>producedColorings → folded</b> — cook-manufactured colorings
 *       join the pantry by value, indistinguishable from loaded members
 *       (D-COOK-14).</li>
 *   <li><b>bootstrap base → restocked after row 1</b> — under
 *       {@link CycleKind#BOOTSTRAP_THEN_FREEZE} row 1's result becomes
 *       the {@link InputRole#BASE} member rows 2–12 reference.</li>
 * </ul>
 *
 * <p>Verification is stock-time and loud — never mid-cycle: every
 * declared {@code requiredInputs} member must be stocked or
 * driver-supplied; every bound {@code INPUTS_MEMBER} param read
 * (031's {@code FREEZE_REFERENCE}) must resolve against the stocked or
 * supplied roles (D-COOK-11's pantry check); row structure must be
 * coherent with {@code kind} (bootstrap-then-freeze: row 1 carries no
 * 031, rows 2–12 all do; independent-freeze: every row carries 031;
 * independent: no structural constraint).
 */
public final class VariationDriver {

    private final ColorChangeEngine engine = new ColorChangeEngine();

    /**
     * Runs a cooked {@link VariationCycleSpec} against {@code facts}:
     * stocks the pantry, verifies at stock time, then executes the rows
     * in order — returning one {@link VariationResult} per row.
     */
    public List<VariationResult> run(VariationCycleSpec cycleSpec, RMatrixFacts RMatrixFacts, Inputs boundaryStocked) {
        Objects.requireNonNull(cycleSpec, "cycleSpec");
        Objects.requireNonNull(RMatrixFacts, "facts");
        Objects.requireNonNull(boundaryStocked, "boundaryStocked");

        // pantry = boundary loads + producedColorings folded by value (fill rules 1+2)
        Inputs pantry = boundaryStocked;
        for (Map.Entry<InputRole, ReferenceColoring> produced : cycleSpec.producedColorings().entrySet()) {
            pantry = pantry.withMember(produced.getKey(), produced.getValue());
        } // end FOR

        // members the driver supplies during the cycle — verified but not pre-stocked (rule 3)
        Set<InputRole> driverSupplied = EnumSet.noneOf(InputRole.class);
        if (cycleSpec.kind() == CycleKind.BOOTSTRAP_THEN_FREEZE) {
            driverSupplied.add(InputRole.BASE);
        } // end IF

        verifyFillable(cycleSpec, pantry, driverSupplied);
        verifyParamReads(cycleSpec, pantry, driverSupplied);
        verifyRowCoherence(cycleSpec.kind(), cycleSpec.rows());

        List<ArtisticGoalSpec> rows = cycleSpec.rows();
        List<VariationResult> results = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            results.add(engine.execute(rows.get(i), RMatrixFacts, pantry));
            if (i == 0 && cycleSpec.kind() == CycleKind.BOOTSTRAP_THEN_FREEZE) {
                pantry = pantry.withMember(InputRole.BASE, results.get(0));   // restock rule 3
            } // end IF
        } // end FOR
        return results;
    } // end method run

    // ---------- stock-time verification ----------

    /** Every declared requiredInputs member is stocked or driver-supplied. */
    private static void verifyFillable(VariationCycleSpec cycleSpec, Inputs pantry, Set<InputRole> driverSupplied) {
        Set<InputRole> missing = EnumSet.noneOf(InputRole.class);
        for (InputRole role : cycleSpec.requiredInputs()) {
            if (!pantry.has(role) && !driverSupplied.contains(role)) {
                missing.add(role);
            } // end IF
        } // end FOR
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "cycle spec declares requiredInputs " + cycleSpec.requiredInputs()
                            + " but " + missing + " are neither stocked in the pantry "
                            + pantry.roles() + " nor driver-supplied " + driverSupplied);
        } // end IF
    } // end method verifyFillable

    /**
     * Every bound INPUTS_MEMBER param read resolves against a stocked or
     * driver-supplied role — the pantry check for param-named members
     * (D-COOK-11), at stock time.
     */
    private static void verifyParamReads(VariationCycleSpec cycleSpec, Inputs pantry, Set<InputRole> driverSupplied) {
        List<ArtisticGoalSpec> rows = cycleSpec.rows();
        for (int i = 0; i < rows.size(); i++) {
            for (StratgSpec stratgSpec : rows.get(i).flattenStratgSpecs()) {
                checkParamReads(i, stratgSpec, stratgSpec.getStratgType().getRequiredParams(), pantry, driverSupplied);
                checkParamReads(i, stratgSpec, stratgSpec.getStratgType().getOptionalParams(), pantry, driverSupplied);
            } // end FOR stratgSpec
        } // end FOR row
    } // end method verifyParamReads

    private static void checkParamReads(int row, StratgSpec stratgSpec, Set<StratgParam> params,
                                        Inputs pantry, Set<InputRole> driverSupplied) {
        for (StratgParam param : params) {
            if (param.getKind() != ParamKind.INPUTS_MEMBER || !stratgSpec.isBound(param)) {
                continue;
            } // end IF
            InputRole role = stratgSpec.getInputRoleParam(param);
            if (!pantry.has(role) && !driverSupplied.contains(role)) {
                throw new IllegalStateException(
                        "row " + (row + 1) + "'s " + stratgSpec.getStratgType().getExternalId()
                                + " param " + param.getExternalName() + " names Inputs member "
                                + role + " which is neither stocked nor driver-supplied");
            } // end IF
        } // end FOR
    } // end method checkParamReads

    /** Row structure coherent with the declared kind — loud before any row runs. */
    private static void verifyRowCoherence(CycleKind kind, List<ArtisticGoalSpec> rows) {
        switch (kind) {
            case BOOTSTRAP_THEN_FREEZE -> {
                if (hasFreezeStratg(rows.get(0))) {
                    throw new IllegalArgumentException(
                            "row 1 must be the bootstrap row — it carries a FREEZE_SHAPES Stratg "
                                    + "but no base exists yet");
                } // end IF
                for (int i = 1; i < rows.size(); i++) {
                    if (!hasFreezeStratg(rows.get(i))) {
                        throw new IllegalArgumentException(
                                "row " + (i + 1) + " carries no FREEZE_SHAPES Stratg — a "
                                        + "bootstrap-then-freeze cycle freezes a set against the base");
                    } // end IF
                } // end FOR
            } // end case
            case INDEPENDENT_FREEZE -> {
                for (int i = 0; i < rows.size(); i++) {
                    if (!hasFreezeStratg(rows.get(i))) {
                        throw new IllegalArgumentException(
                                "row " + (i + 1) + " carries no FREEZE_SHAPES Stratg — an "
                                        + "independent-freeze cycle freezes a set in every row");
                    } // end IF
                } // end FOR
            } // end case
            case INDEPENDENT -> {
                // no structural constraint — rows freeze or not as the recipe says
            } // end case
        } // end switch
    } // end method verifyRowCoherence

    private static boolean hasFreezeStratg(ArtisticGoalSpec someArtGoalSpec) {
        return someArtGoalSpec.flattenStratgSpecs().stream()
                .anyMatch(stratgSpec -> stratgSpec.getStratgType() == StratgType.FREEZE_SHAPES);
    } // end method hasFreezeStratg

} // end class VariationDriver
