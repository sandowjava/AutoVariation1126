package com.csurf.variationmodule.varyengine.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;


/**
 * The row-run inputs ("the pantry") carried by {@link StratgContext#inputs()} —
 * a role-keyed, read-only bag of named members stratgs read at row run time
 * (baseline D2, generalized). Keys are {@link InputRole} constants — the same
 * vocabulary that keys {@code CookSpeciesInputs}, {@code requiredInputs}, and
 * {@code producedColorings} on {@code VariationCycleSpec}.
 *
 * <p>Member types are heterogeneous "input color-schematics": a
 * {@link ReferenceColoring} (bootstrap base, Template palette, manufactured
 * produced-colorings), a {@code PaletteArray}, a RelationMatrix member, etc.
 * The bag holds {@code Object} and offers the typed {@link #coloring} getter;
 * reading a member through the wrong typed getter fails loudly.
 *
 * <p>The bag is immutable and stocked by the driver before the cycle runs
 * (fill rules: spec identity → fresh file load, producedColorings → folded,
 * bootstrap base → restocked after row 1). Rows never write it.
 */
public final class Inputs {

    private static final Inputs EMPTY = new Inputs(Map.of());

    private final Map<InputRole, Object> members;

    private Inputs(Map<InputRole, ?> members) {
        // Class-keyed construction + putAll: EnumMap(Map) throws on an empty
        // source map (it cannot infer the key type from zero entries)
        EnumMap<InputRole, Object> copy = new EnumMap<>(InputRole.class);
        copy.putAll(members);
        this.members = Collections.unmodifiableMap(copy);
    } // end private constructor

    // ---------- reads ----------

    /** Whether the named member is stocked. */
    public boolean has(InputRole role) {
        return members.containsKey(role);
    } // end method has

    /** The stocked member under a role — untyped; prefer the typed getters. */
    public Optional<Object> member(InputRole role) {
        return Optional.ofNullable(members.get(role));
    } // end method member

    /**
     * The stocked member as a {@link ReferenceColoring} — empty if the role
     * is unstocked; loud if the stocked member is not a coloring.
     */
    public Optional<ReferenceColoring> coloring(InputRole role) {
        Object member = members.get(role);
        if (member == null) {
            return Optional.empty();
        } // end IF
        if (!(member instanceof ReferenceColoring)) {
            throw new IllegalStateException(
                    "Inputs member " + role + " is not a ReferenceColoring ("
                            + member.getClass().getName() + ")");
        } // end IF
        return Optional.of((ReferenceColoring) member);
    } // end method coloring

    /** Convenience: the bootstrap-base member (rows 2–12 of a bootstrap cycle). */
    public Optional<ReferenceColoring> base() {
        return coloring(InputRole.BASE);
    } // end method base

    /** The stocked roles — an unmodifiable view. */
    public Set<InputRole> roles() {
        return members.keySet();
    } // end method roles

    // ---------- stocking ----------

    /** A copy of this bag with one member added/replaced — the bag stays immutable. */
    public Inputs withMember(InputRole role, Object member) {
        EnumMap<InputRole, Object> copy = new EnumMap<>(InputRole.class);
        copy.putAll(members);
        copy.put(Objects.requireNonNull(role, "role"),
                Objects.requireNonNull(member, "member for " + role));
        return new Inputs(copy);
    } // end method withMember

    /** An empty bag — the bootstrap row's pantry (no members stocked yet). */
    public static Inputs noBase() {
        return EMPTY;
    } // end method noBase

    /** A bag stocked with just the bootstrap base under {@link InputRole#BASE}. */
    public static Inputs withBase(ReferenceColoring base) {
        return EMPTY.withMember(InputRole.BASE, base);
    } // end method withBase

    /** A bag stocked from a role→member map. */
    public static Inputs of(Map<InputRole, ?> members) {
        return members.isEmpty() ? EMPTY : new Inputs(members);
    } // end method of

    @Override
    public String toString() {
        return "Inputs" + members.keySet();
    } // end method toString

} // end class Inputs
