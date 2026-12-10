package com.csurf.variationmodule.varyengine.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;


/**
 * The cook's declared output (the contract layer, baseline design): the
 * species cook emits a {@code VariationCycleSpec} instead of a bare row
 * list, so the driver dispatches on {@code kind} and verifies coherence
 * rather than sniffing row contents.
 *
 * <p>Four members:
 * <ul>
 *   <li>{@code kind} — the {@link CycleKind} the 12 rows obey.</li>
 *   <li>{@code rows} — the {@link VariationConstants#STANDARD_VARIATION_COUNT}
 *       fully-specified {@link ArtisticGoalSpec}s, in recipe order.</li>
 *   <li>{@code requiredInputs} — the {@link InputRole}s the driver must
 *       stock in the {@code Inputs} pantry before row 1 runs.</li>
 *   <li>{@code producedColorings} — role-keyed, by value, first-class
 *       (D-COOK-14): colorings the cook manufactured that the driver
 *       cannot re-derive (no file to load, no in-cycle result). The map
 *       declares — keys ⊆ requiredInputs — and carries — values fold
 *       into the pantry indistinguishable from loaded members.</li>
 * </ul>
 */
public final class VariationCycleSpec {

    private final CycleKind kind;
    private final List<ArtisticGoalSpec> rows;
    private final Set<InputRole> requiredInputs;
    private final Map<InputRole, ReferenceColoring> producedColorings;

    public VariationCycleSpec(CycleKind kind,
                              List<ArtisticGoalSpec> rows,
                              Set<InputRole> requiredInputs,
                              Map<InputRole, ReferenceColoring> producedColorings) {
        this.kind = Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(rows, "rows");
        if (rows.size() != VariationConstants.STANDARD_VARIATION_COUNT) {
            throw new IllegalArgumentException(
                    "a variation cycle is " + VariationConstants.STANDARD_VARIATION_COUNT
                            + " rows; got " + rows.size());
        } // end IF
        this.rows = Collections.unmodifiableList(new ArrayList<>(rows));

        EnumSet<InputRole> required = EnumSet.noneOf(InputRole.class);
        required.addAll(Objects.requireNonNull(requiredInputs, "requiredInputs"));
        this.requiredInputs = Collections.unmodifiableSet(required);

        EnumMap<InputRole, ReferenceColoring> produced = new EnumMap<>(InputRole.class);
        produced.putAll(Objects.requireNonNull(producedColorings, "producedColorings"));
        if (!required.containsAll(produced.keySet())) {
            throw new IllegalArgumentException(
                    "producedColorings keys must be declared in requiredInputs; undeclared: "
                            + diff(produced.keySet(), required));
        } // end IF
        this.producedColorings = Collections.unmodifiableMap(produced);
    } // end constructor

    public CycleKind kind() {
        return kind;
    } // end method kind

    /** The 12 row specs, in recipe order — unmodifiable. */
    public List<ArtisticGoalSpec> rows() {
        return rows;
    } // end method rows

    /** The row-run input roles the pantry must stock — unmodifiable. */
    public Set<InputRole> requiredInputs() {
        return requiredInputs;
    } // end method requiredInputs

    /** Cook-manufactured colorings, role-keyed by value — unmodifiable. */
    public Map<InputRole, ReferenceColoring> producedColorings() {
        return producedColorings;
    } // end method producedColorings

    private static Set<InputRole> diff(Set<InputRole> left, Set<InputRole> right) {
        EnumSet<InputRole> out = EnumSet.copyOf(left);
        out.removeAll(right);
        return out;
    } // end method diff

    @Override
    public String toString() {
        return "VariationCycleSpec{" + kind + ", " + rows.size() + " rows, required="
                + requiredInputs + ", produced=" + producedColorings.keySet() + "}";
    } // end method toString

} // end class VariationCycleSpec
