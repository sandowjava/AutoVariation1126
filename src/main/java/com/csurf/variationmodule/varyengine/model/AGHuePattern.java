package com.csurf.variationmodule.varyengine.model;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;

import java.util.Objects;


/**
 * A named variation-domain anchor-hue pattern: an {@link AnchorHueSet}
 * (the four AG center hues) plus a canonical {@code name}.
 *
 * <p>Composition, not subclassing — {@link AnchorHueSet} stays a sealed
 * value type; this class adds naming (and, later, anchorPattern knowledge
 * such as analogous/complementary/triadic/quadratic levels). The name is
 * the instance's identity: canonical form is {@code "NN-NN-NN-NN[-suffix]"}
 * (zero-padded AG-order hue prefix, optional descriptive suffix) —
 * see {@link AGHuePatterns}.
 *
 * <p>Hues need not be distinct; the only validation is the inherited
 * {@link AnchorHueSet} range check (1–36).
 *
 * <p><b>Spreads (v0T):</b> each instance also carries four anchorless
 * {@link Spread}s (AG1..AG4) bounding how far a drawObj's hue may sit from its
 * AG's anchorHue. Two instance kinds (D-AGP-6): <b>cataloged</b> instances are
 * named, registered in {@link AGHuePatterns}, and carry {@link Spread#ZERO}
 * until authored spreads exist — the zero-extent compatibility path lives in
 * the existing constructors' delegation; <b>ephemeral</b> instances are built
 * by {@link #synthetic}, are row-local and uncataloged (never
 * {@code AGHuePatterns.put} or serialized to {@code AGHuePatternDoc}), and may
 * carry real per-row spreads. Equality stays name-only; a synthetic name
 * carries no spread information.
 */
public final class AGHuePattern {

    /** Number of anchor groups the pattern carries. */
    private static final int NUM_AGS = 4;

    private final String name;
    private final AnchorHueSet anchorHueSet;
    private final Spread[] spreads;   // anchorless, AG1..AG4 at indexes 0..3

    public AGHuePattern(String name, int hueAG1, int hueAG2, int hueAG3, int hueAG4) {
        this(name, new AnchorHueSet(hueAG1, hueAG2, hueAG3, hueAG4));
    } // end constructor

    public AGHuePattern(String name, AnchorHueSet anchorHueSet) {
        this(name, anchorHueSet, zeroSpreads());
    } // end constructor

    /**
     * The full internal ctor — the single place the zero-extent compatibility
     * delegation lands, and the construction path for ephemeral instances.
     */
    private AGHuePattern(String name, AnchorHueSet anchorHueSet, Spread[] spreads) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("AGHuePattern name cannot be null or blank");
        } // end IF
        Objects.requireNonNull(anchorHueSet, "anchorHueSet");
        Objects.requireNonNull(spreads, "spreads");
        if (spreads.length != NUM_AGS) {
            throw new IllegalArgumentException(
                    "spreads must have exactly " + NUM_AGS
                            + " entries (AG1..AG4); got " + spreads.length);
        } // end IF
        for (int i = 0; i < spreads.length; i++) {
            Objects.requireNonNull(spreads[i], "spreads[" + i + "]");
        } // end FOR
        this.name = name;
        this.anchorHueSet = anchorHueSet;
        this.spreads = spreads.clone();
    } // end constructor

    /**
     * A row-local, uncataloged anchorPattern: {@code anchorHueSet} supplies the
     * four AG anchor hues; {@code spreads} the four anchorless extents.
     * The generated name is the canonical prefix plus {@code "-synt"}.
     */
    public static AGHuePattern synthetic(AnchorHueSet anchorHueSet, Spread[] spreads) {
        return new AGHuePattern(canonicalPrefix(anchorHueSet) + "-synt", anchorHueSet, spreads);
    } // end method synthetic

    /**
     * As {@link #synthetic(AnchorHueSet, Spread[])} but the generated name
     * carries the row tag: {@code "NN-NN-NN-NN-syntNN"} (two digits, zero-padded)
     * — a debugging aid supplied via the {@code rowTag} stratg param.
     */
    public static AGHuePattern synthetic(AnchorHueSet anchorHueSet, Spread[] spreads, int rowTag) {
        return new AGHuePattern(
                String.format("%s-synt%02d", canonicalPrefix(anchorHueSet), rowTag),
                anchorHueSet, spreads);
    } // end method synthetic

    /** The canonical name — the catalog key. */
    public String getName() {
        return name;
    } // end method getName

    /** The wrapped four-hue value object. */
    public AnchorHueSet getAnchorHueSet() {
        return anchorHueSet;
    } // end method getAnchorHueSet

    /** Convenience delegate: the anchor hue for {@code ag} (1–4). */
    public HueNumGUI anchorHueForAG(int ag) {
        return anchorHueSet.anchorHueForAG(ag);
    } // end method anchorHueForAG

    /** Convenience delegate: raw user-facing hue number for {@code ag} (1–4). */
    public int hueNumForAG(int ag) {
        return anchorHueSet.hueNumForAG(ag);
    } // end method hueNumForAG

    /** The four anchor hues in AG order — for JSON serialization. */
    public int[] hueNums() {
        return new int[]{hueNumForAG(1), hueNumForAG(2),
                hueNumForAG(3), hueNumForAG(4)};
    } // end method hueNums

    /** The anchorless {@link Spread} for {@code ag} (1–4). */
    public Spread spreadForAG(int ag) {
        checkAG(ag);
        return spreads[ag - 1];
    } // end method spreadForAG

    /** The placed view — {@code spreadForAG(ag)} anchored at {@code anchorHueForAG(ag)}. */
    public AnchoredSpread anchoredSpreadForAG(int ag) {
        return spreadForAG(ag).atAnchor(anchorHueForAG(ag));
    } // end method anchoredSpreadForAG

    /** Convenience join: {@code anchoredSpreadForAG(ag).hueNumAt(location)}. */
    public HueNumGUI hueNumAt(int ag, double location) {
        return anchoredSpreadForAG(ag).hueNumAt(location);
    } // end method hueNumAt

    private static Spread[] zeroSpreads() {
        return new Spread[]{Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO};
    } // end method zeroSpreads

    private static String canonicalPrefix(AnchorHueSet anchorHueSet) {
        return String.format("%02d-%02d-%02d-%02d",
                anchorHueSet.hueNumForAG(1), anchorHueSet.hueNumForAG(2),
                anchorHueSet.hueNumForAG(3), anchorHueSet.hueNumForAG(4));
    } // end method canonicalPrefix

    private static void checkAG(int ag) {
        if (ag < 1 || ag > NUM_AGS) {
            throw new IllegalArgumentException(
                    "ag " + ag + " out of range 1.." + NUM_AGS);
        } // end IF
    } // end method checkAG

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } // end IF
        if (!(o instanceof AGHuePattern)) {
            return false;
        } // end IF
        AGHuePattern other = (AGHuePattern) o;
        return name.equals(other.name);
    } // end method equals

    @Override
    public int hashCode() {
        return Objects.hash(name);
    } // end method hashCode

    @Override
    public String toString() {
        return name;
    } // end method toString

} // end class AGHuePattern
