package com.csurf.variationmodule.varyengine.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;


/**
 * The VariationGoal registry (the single extension point for adding
 * goals): an {@code EnumMap<VariationGoal, Entry>} of registered
 * species. This class is a pure registry — species registration lives
 * outside {@code varyengine.model} (in the cooks package) so the model
 * layer never depends on concrete species.
 *
 * <p>Entry minimum (baseline C6): {@code variationGoalId},
 * {@code displayName}, {@code familyId}, {@code cook}. Param-usage
 * flags, describe(), and sort order remain deferred.
 */
public final class VariationGoalCatalog {

    /**
     * One catalog entry — the minimum species descriptor.
     *
     * @param variationGoalId the {@link VariationGoal} constant — key AND payload
     *                        (its enum constant already carries externalId +
     *                        the declared cook-input role sets)
     * @param displayName     the user-facing name for goal pickers
     * @param familyId        the user's-mental-model family label (e.g.
     *                        "FrozenShapes") — a label, not a class
     * @param cook            the species cook
     */
    public record Entry(VariationGoal variationGoalId,
                        String displayName,
                        String familyId,
                        VariationGoalCook cook) {
        public Entry {
            Objects.requireNonNull(variationGoalId, "variationGoalId");
            Objects.requireNonNull(displayName, "displayName");
            Objects.requireNonNull(familyId, "familyId");
            Objects.requireNonNull(cook, "cook");
        } // end compact constructor
    } // end record Entry

    private final EnumMap<VariationGoal, Entry> entries = new EnumMap<>(VariationGoal.class);

    /** Registers a species entry keyed by its {@link VariationGoal}. Returns this for chaining. */
    public VariationGoalCatalog register(Entry entry) {
        Objects.requireNonNull(entry, "entry");
        entries.put(entry.variationGoalId(), entry);
        return this;
    } // end method register

    /** The entry for a goal — throws loudly on an unregistered species. */
    public Entry get(VariationGoal goal) {
        Entry entry = entries.get(Objects.requireNonNull(goal, "goal"));
        if (entry == null) {
            throw new IllegalArgumentException(
                    "no catalog entry for VariationGoal " + goal
                            + " (" + goal.getExternalId() + ") — register the species cook first");
        } // end IF
        return entry;
    } // end method get

    /** The entry for an external-id string (as written on a {@link BroadCategorySpec}). */
    public Optional<Entry> byExternalId(String externalId) {
        for (Entry entry : entries.values()) {
            if (entry.variationGoalId().getExternalId().equals(externalId)) {
                return Optional.of(entry);
            } // end IF
        } // end FOR
        return Optional.empty();
    } // end method byExternalId

    /** The registered goals — an unmodifiable view. */
    public Set<VariationGoal> registered() {
        return Collections.unmodifiableSet(entries.keySet());
    } // end method registered

    /** All entries — an unmodifiable view. */
    public Map<VariationGoal, Entry> entries() {
        return Collections.unmodifiableMap(entries);
    } // end method entries

} // end class VariationGoalCatalog
