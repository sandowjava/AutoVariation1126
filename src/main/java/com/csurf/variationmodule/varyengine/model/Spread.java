package com.csurf.variationmodule.varyengine.model;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;

import java.util.Objects;


/**
 * An anchorless Spread: the two real-valued extents (CCW and CW, in hue steps) that
 * bound how far a drawObj's hue may sit from its AG's anchorHue — plus all the math
 * mapping between a normalized {@code spreadLocation} ({@code [-1, 1]}) and a hue.
 *
 * <p><b>Anchorless by decision (D-AGP-1/2):</b> the anchor hue is not part of the
 * essence — the {@link AnchorHueSet} supplies each AG's anchor; every mapping
 * method takes it as a parameter, and {@link #atAnchor(HueNumGUI)} produces the
 * placed {@link AnchoredSpread} view (the {@code AGAbstractPattern.rotateTo}
 * parallel). {@code Spread} is the sole owner of the math; {@code AnchoredSpread}
 * delegates here.
 *
 * <p><b>Forward mapping</b> ({@link #hueNumAt}): {@code k = roundHalfAway(location * e)}
 * on the side selected by the location's sign (positive → CW extent, negative → CCW
 * extent, 0 → the anchor), then one {@link HueNumGUI#circularAddOrSubtract} — circular
 * arithmetic stays in {@code HueNumGUI}.
 *
 * <p><b>Inverse mapping</b> ({@link #locationOf}): {@code k = anchor.circularDifferenceTo(hue)};
 * {@code k == 0} → 0.0; otherwise {@code clamp(k / e, -1, 1)} on the side selected by
 * {@code k}'s sign. The clamp exists because the integer reach {@code roundHalfAway(e)}
 * can exceed {@code e} (e = 2.5 → reach 3 → 3/2.5 = 1.2 clamps to 1.0).
 *
 * <p><b>Strict contract (decided):</b> {@link #locationOf} throws when the hue is
 * outside the Spread; {@link #contains} is public so callers check first. The
 * UI-level policy (reject / clamp / enlarge — the AG-APattern UI discussion) stays
 * deferred; the class stays strict.
 *
 * <p><b>Invariant:</b> {@code ccwReach() + cwReach() <= 35} — the rounded extents can
 * never overlap around the back of the 36-step circle, so at most one side can
 * contain the antipodal hue (the +18 convention in
 * {@link HueNumGUI#circularDifferenceTo} is therefore unambiguous).
 */
public final class Spread {

    /** The zero-extent Spread — the compatibility identity: every location maps to the anchor. */
    public static final Spread ZERO = new Spread(0.0, 0.0);

    /**
     * Tolerance on the half-away-from-zero rounding, so floating-point noise just
     * under a 0.5 boundary cannot flip the tie direction (the design document's
     * rounding principle — {@code Math.round} is not used).
     */
    private static final double ROUND_TOLERANCE = 1e-9;

    private final double extentCCW;   // real-valued hue steps, finite and >= 0
    private final double extentCW;

    /**
     * @param extentCCW CCW extent in real-valued hue steps
     * @param extentCW  CW extent in real-valued hue steps
     * @throws IllegalArgumentException when either extent is negative, NaN, or infinite,
     *                                  or when the rounded extents sum to more than 35
     */
    public Spread(double extentCCW, double extentCW) {
        if (!Double.isFinite(extentCCW) || extentCCW < 0) {
            throw new IllegalArgumentException(
                    "extentCCW must be finite and >= 0; got " + extentCCW);
        } // end IF
        if (!Double.isFinite(extentCW) || extentCW < 0) {
            throw new IllegalArgumentException(
                    "extentCW must be finite and >= 0; got " + extentCW);
        } // end IF
        this.extentCCW = extentCCW;
        this.extentCW = extentCW;
        if (ccwReach() + cwReach() > 35) {
            throw new IllegalArgumentException(
                    "rounded extents must satisfy ccwReach + cwReach <= 35; got "
                            + ccwReach() + " + " + cwReach()
                            + " from CCW=" + extentCCW + " CW=" + extentCW);
        } // end IF
    } // end constructor

    public double extentCCW() {
        return extentCCW;
    } // end method extentCCW

    public double extentCW() {
        return extentCW;
    } // end method extentCW

    /** Integer CCW reach in hue steps — {@code roundHalfAway(extentCCW)}. */
    public int ccwReach() {
        return roundHalfAway(extentCCW);
    } // end method ccwReach

    /** Integer CW reach in hue steps — {@code roundHalfAway(extentCW)}. */
    public int cwReach() {
        return roundHalfAway(extentCW);
    } // end method cwReach

    /**
     * Forward mapping: the hue {@code location} selects inside this Spread placed
     * at {@code anchor}. {@code location} must be in {@code [-1, 1]} (NaN rejected);
     * 0 maps to the anchor, positive travels CW, negative CCW. Under zero extents
     * every legal location maps to the anchor.
     */
    public HueNumGUI hueNumAt(HueNumGUI anchor, double location) {
        Objects.requireNonNull(anchor, "anchor");
        if (!(location >= -1 && location <= 1)) {
            throw new IllegalArgumentException(
                    "location must be in [-1, 1]; got " + location);
        } // end IF
        double extent = location > 0 ? extentCW : extentCCW;
        int k = roundHalfAway(location * extent);
        return anchor.circularAddOrSubtract(k);
    } // end method hueNumAt

    /**
     * Whether {@code hue} lies inside this Spread placed at {@code anchor} — the
     * anchor itself always counts as inside (even under zero extents).
     */
    public boolean contains(HueNumGUI anchor, HueNumGUI hue) {
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(hue, "hue");
        int k = anchor.circularDifferenceTo(hue);
        if (k == 0) {
            return true;
        } // end IF
        return k > 0 ? k <= cwReach() : -k <= ccwReach();
    } // end method contains

    /**
     * Inverse mapping: the normalized location of {@code hue} inside this Spread
     * placed at {@code anchor}. {@code k == 0} (the anchor) gives 0.0; otherwise
     * {@code clamp(k / e, -1, 1)} on the side selected by {@code k}'s sign.
     *
     * @throws IllegalArgumentException when {@code hue} is outside the Spread —
     *                                  callers check {@link #contains} first (strict contract)
     */
    public double locationOf(HueNumGUI anchor, HueNumGUI hue) {
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(hue, "hue");
        int k = anchor.circularDifferenceTo(hue);
        if (k == 0) {
            return 0.0;
        } // end IF
        double extent = k > 0 ? extentCW : extentCCW;
        int reach = k > 0 ? cwReach() : ccwReach();
        if (Math.abs(k) > reach) {
            throw new IllegalArgumentException(
                    "hue " + hue.getUserFacingHueNum() + " lies outside this Spread at anchor "
                            + anchor.getUserFacingHueNum() + " (k=" + k
                            + ", reach=" + reach + ")");
        } // end IF
        // |k| <= reach implies extent > 0 — reach >= 1 requires extent >= ~0.5.
        double location = k / extent;
        return Math.max(-1.0, Math.min(1.0, location));
    } // end method locationOf

    /**
     * Proportional enlarge/shrink: both extents multiplied by {@code factor};
     * the anchor is untouched (it is not stored). Factor must be finite and >= 0;
     * 0 gives exact zero extents and stays reversible. Enlarging past the sum cap
     * throws via the constructor.
     */
    public Spread scaledBy(double factor) {
        if (!Double.isFinite(factor) || factor < 0) {
            throw new IllegalArgumentException(
                    "scale factor must be finite and >= 0; got " + factor);
        } // end IF
        return new Spread(extentCCW * factor, extentCW * factor);
    } // end method scaledBy

    /** Places this Spread at {@code anchor} — the {@code rotateTo} parallel. */
    public AnchoredSpread atAnchor(HueNumGUI anchor) {
        return new AnchoredSpread(anchor, this);
    } // end method atAnchor

    /** Round half away from zero, with {@link #ROUND_TOLERANCE} against fp noise. */
    private static int roundHalfAway(double v) {
        int sign = v < 0 ? -1 : 1;
        return sign * (int) Math.floor(Math.abs(v) + 0.5 + ROUND_TOLERANCE);
    } // end method roundHalfAway

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } // end IF
        if (!(o instanceof Spread other)) {
            return false;
        } // end IF
        return Double.compare(extentCCW, other.extentCCW) == 0
                && Double.compare(extentCW, other.extentCW) == 0;
    } // end method equals

    @Override
    public int hashCode() {
        return Objects.hash(extentCCW, extentCW);
    } // end method hashCode

    @Override
    public String toString() {
        return "Spread(ccw=" + extentCCW + ", cw=" + extentCW + ")";
    } // end method toString

} // end class Spread
