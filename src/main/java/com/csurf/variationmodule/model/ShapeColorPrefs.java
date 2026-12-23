package com.csurf.variationmodule.model;

/**
 * The authored per-shape color preferences: a value target, the default
 * anchor group (AG), a preference weight for each of the four AGs, and
 * the {@code spreadLocation} — a normalized position ({@code [-1, 1]})
 * of the shape's hue inside its AG's Spread (0 = on the anchorHue;
 * {@code NaN} = not yet authored — the AG-APattern UI finalization step
 * has not run).
 *
 * <p>Immutable. Instances are created by the SmartPicFactory from a parsed
 * AGprefs defaults file; the values correspond to the legacy literals
 * authored in {@code SmartPicShapeRoster2.setColorFuncAttribsForAllShapes}.
 *
 * <p>Domain object: no dependency on the variation engine.
 */
public final class ShapeColorPrefs {

    /** Number of anchor groups the prefs weigh. */
    public static final int NUM_AGS = 4;

    private final double valueTarget;
    private final int defaultAG;
    private final double[] agPrefs; // index 0 = pref for AG1 ... index 3 = pref for AG4
    private final double spreadLocation;

    /**
     * Compat ctor: {@code spreadLocation} defaults to 0.0 (the authored
     * hue sits on the anchorHue — the pre-Spread behavior).
     */
    public ShapeColorPrefs(double valueTarget, int defaultAG, double[] agPrefs) {
        this(valueTarget, defaultAG, agPrefs, 0.0);
    }

    /**
     * @param valueTarget    the authored target value (lightness) for the shape
     * @param defaultAG      the authored default anchor group, 1..{@value #NUM_AGS}
     * @param agPrefs        exactly {@value #NUM_AGS} preference weights for AG1..AG4
     * @param spreadLocation normalized position in {@code [-1, 1]} inside the AG's
     *                       Spread; {@code NaN} means "no authored location" and is
     *                       accepted; out-of-range and infinite values are rejected
     */
    public ShapeColorPrefs(double valueTarget, int defaultAG, double[] agPrefs, double spreadLocation) {
        if (defaultAG < 1 || defaultAG > NUM_AGS) {
            throw new IllegalArgumentException("defaultAG " + defaultAG + " out of range 1.." + NUM_AGS);
        }
        if (agPrefs == null || agPrefs.length != NUM_AGS) {
            throw new IllegalArgumentException("agPrefs must have exactly " + NUM_AGS + " weights");
        }
        if (spreadLocation < -1 || spreadLocation > 1) {
            throw new IllegalArgumentException("spreadLocation must be in [-1, 1] or NaN "
                    + "(not authored); got " + spreadLocation);
        }
        this.valueTarget = valueTarget;
        this.defaultAG = defaultAG;
        this.agPrefs = agPrefs.clone();
        this.spreadLocation = spreadLocation;
    }

    /** The authored target value (lightness) for the shape. */
    public double valueTarget() {
        return this.valueTarget;
    }

    /** The authored default anchor group, 1..4. Authoritative; never argmax of the prefs. */
    public int defaultAG() {
        return this.defaultAG;
    }

    /** The authored preference weight for the given anchor group, 1..4. */
    public double agPref(int ag) {
        if (ag < 1 || ag > NUM_AGS) {
            throw new IllegalArgumentException("ag " + ag + " out of range 1.." + NUM_AGS);
        }
        return this.agPrefs[ag - 1];
    }

    /** Defensive copy of all four preference weights, in AG order 1..4. */
    public double[] agPrefs() {
        return this.agPrefs.clone();
    }

    /**
     * The normalized position ({@code [-1, 1]}) of the shape's hue inside its
     * AG's Spread — 0.0 = on the anchorHue, {@code NaN} = not yet authored;
     * authoritative (the stored value is used as-is; the engine never
     * re-derives it).
     */
    public double spreadLocation() {
        return this.spreadLocation;
    }

    @Override
    public String toString() {
        return "ShapeColorPrefs{valueTarget=" + valueTarget
                + ", defaultAG=" + defaultAG
                + ", agPrefs=[" + agPrefs[0] + ", " + agPrefs[1] + ", "
                + agPrefs[2] + ", " + agPrefs[3] + "]"
                + ", spreadLocation=" + spreadLocation + "}";
    }
}
