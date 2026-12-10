package com.csurf.variationmodule.varyengine.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;


/**
 * The cook-time inputs ("the desk") — a role-keyed, read-only bag of
 * materialized dialog-time objects consumed only by the species cook
 * (D-CTX-4: {@code SmartPicContext} is the materializer; until it lands,
 * an interim controller/helper fills the bag).
 *
 * <p>Keys are {@link InputRole} constants — the same vocabulary that
 * keys the row-run {@code Inputs} pantry. The distinction is consumer
 * and moment, not data: a desk object that rows also need requires a
 * second delivery into the pantry by spec identity.
 *
 * <p>The bag never crosses into the engine — it terminates at the cook
 * dispatcher boundary.
 */
public final class CookSpeciesInputs {

    private static final CookSpeciesInputs EMPTY = new CookSpeciesInputs(Map.of());

    private final Map<InputRole, Object> members;

    private CookSpeciesInputs(Map<InputRole, ?> members) {
        // Class-keyed construction + putAll: EnumMap(Map) throws on an empty
        // source map (it cannot infer the key type from zero entries)
        EnumMap<InputRole, Object> copy = new EnumMap<>(InputRole.class);
        copy.putAll(members);
        this.members = Collections.unmodifiableMap(copy);
    } // end private constructor

    /** Whether the named role carries a member. */
    public boolean has(InputRole role) {
        return members.containsKey(role);
    } // end method has

    /** The member under a role — untyped; species cooks cast per their contract. */
    public Optional<Object> member(InputRole role) {
        return Optional.ofNullable(members.get(role));
    } // end method member

    /** The stocked roles — an unmodifiable view. */
    public Set<InputRole> roles() {
        return members.keySet();
    } // end method roles

    /** A copy of this bag with one member added — the bag stays immutable. */
    public CookSpeciesInputs withMember(InputRole role, Object member) {
        EnumMap<InputRole, Object> copy = new EnumMap<>(InputRole.class);
        copy.putAll(members);
        copy.put(Objects.requireNonNull(role, "role"),
                Objects.requireNonNull(member, "member for " + role));
        return new CookSpeciesInputs(copy);
    } // end method withMember

    /** An empty bag — species with no declared cook-input roles. */
    public static CookSpeciesInputs empty() {
        return EMPTY;
    } // end method empty

    /** A bag stocked from a role→member map. */
    public static CookSpeciesInputs of(Map<InputRole, ?> members) {
        return members.isEmpty() ? EMPTY : new CookSpeciesInputs(members);
    } // end method of

    @Override
    public String toString() {
        return "CookSpeciesInputs" + members.keySet();
    } // end method toString

} // end class CookSpeciesInputs
