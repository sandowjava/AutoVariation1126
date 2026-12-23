package com.csurf.variationmodule.varyengine.model;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;

import java.util.Objects;


/**
 * A placed Spread: an anchor hue paired with an anchorless {@link Spread}
 * (D-AGP-3). Thin immutable delegate — {@link Spread} remains the sole owner of
 * the forward/inverse math; this class exists because both consumers want the
 * per-AG placed object: the row-run forward map ({@link #hueNumAt}) and the
 * AG-APattern UI finalization inverse map ({@link #locationOf}).
 *
 * <p>Created only via {@link Spread#atAnchor(HueNumGUI)} — the
 * {@code AGAbstractPattern.rotateTo} parallel.
 */
public final class AnchoredSpread {

    private final HueNumGUI anchorHue;
    private final Spread spread;

    AnchoredSpread(HueNumGUI anchorHue, Spread spread) {
        this.anchorHue = Objects.requireNonNull(anchorHue, "anchorHue");
        this.spread = Objects.requireNonNull(spread, "spread");
    } // end constructor

    public HueNumGUI anchorHue() {
        return anchorHue;
    } // end method anchorHue

    public Spread spread() {
        return spread;
    } // end method spread

    /** Forward map, delegated: {@code spread.hueNumAt(anchorHue, location)}. */
    public HueNumGUI hueNumAt(double location) {
        return spread.hueNumAt(anchorHue, location);
    } // end method hueNumAt

    /** Membership, delegated: {@code spread.contains(anchorHue, hue)}. */
    public boolean contains(HueNumGUI hue) {
        return spread.contains(anchorHue, hue);
    } // end method contains

    /** Strict inverse map, delegated: {@code spread.locationOf(anchorHue, hue)}. */
    public double locationOf(HueNumGUI hue) {
        return spread.locationOf(anchorHue, hue);
    } // end method locationOf

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } // end IF
        if (!(o instanceof AnchoredSpread other)) {
            return false;
        } // end IF
        return anchorHue.equals(other.anchorHue) && spread.equals(other.spread);
    } // end method equals

    @Override
    public int hashCode() {
        return Objects.hash(anchorHue, spread);
    } // end method hashCode

    @Override
    public String toString() {
        return "AnchoredSpread(anchor=" + anchorHue.getUserFacingHueNum() + ", " + spread + ")";
    } // end method toString

} // end class AnchoredSpread
