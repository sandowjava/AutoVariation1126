package com.csurf.variationmodule.varyengine.model;

import java.util.Set;


/**
 * The read-only facts a Stratg may consult — the per-drawObj authored data
 * ({@code defaultAG}, {@code agPref}, {@code valueTarget}) held in
 * {@code ShapeColorPrefs} and exposed to the engine through an adapter such
 * as {@code SmartPicRMatrixFacts}.
 *
 * <p>Facts are never modified by Stratgs (stateless/deterministic
 * contract, parent §4.3). {@code PureCore.compute(facts, params)}
 * receives only this — no run state, no base, no flags (D5).
 *
 * <p>All indices are shape IDs 1..N and AG IDs 1–4. Hue numbers are
 * user-facing 1–36 (the legacy convention — see the 1–36-indexed
 * lum table).
 */
public interface RMatrixFacts {

    int numShapes();

    Set<Integer> shapeIds();

    /**
     * The authored default AG for a shape, from
     * {@code ShapeColorPrefs.defaultAG()}. <b>Authored, never derived:</b>
     * stratg 921 level 4 reads this directly (OQ9); no argmax.
     */
    int defaultAG(int shape);

    /**
     * The authored preference weight for {@code ag} (1–4), from
     * {@code ShapeColorPrefs.agPref(int)}. Used by 921's levels 1–3
     * (min / mid-min / mid-max derivation).
     */
    double agPref(int shape, int ag);

    /** The authored value target (luminance 0..1) that 255 matches against. */
    double valueTarget(int shape);

    /**
     * The authored normalized position ({@code [-1, 1]}) of the shape's hue
     * inside its AG's Spread — 0 = on the anchorHue. Engine contract:
     * {@code NaN} = "no authored location" (absent from the file — the
     * AG-APattern UI finalization step has not run), so authored 0.0 stays
     * distinguishable from unauthored. The 0.0 default keeps pre-Spread fact
     * tables (e.g. {@code AuthoredRMatrixFactsTable}) compatible.
     */
    default double spreadLocation(int shape) {
        return 0.0;
    } // end default method spreadLocation

    /** Optional provenance: a name for the shape, when the fact source knows one. */
    default String shapeName(int shape) {
        return "shape-" + shape;
    } // end default method shapeName

} // end interface Facts
