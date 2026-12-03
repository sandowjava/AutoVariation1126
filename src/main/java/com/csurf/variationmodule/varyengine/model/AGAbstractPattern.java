package com.csurf.variationmodule.varyengine.model;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;

import java.util.Arrays;


/**
 * An abstract "cookie-cutter" of four anchor-hue positions, meant to be rotated onto the 36-step
 * hue circle. "Abstract" here does NOT mean base class or interface: the pattern is abstract in the
 * sense that it has no fixed location until {@link #rotateTo(HueNumGUI)} places its first anchor hue.
 *
 * <p>The pattern is always held in the same orientation: the first entry (the AG1 indicator) sits at
 * the 12 o'clock (zero) position, so the first stored int is always 0. The other three entries are the
 * clockwise step distances of AG2, AG3 and AG4 from AG1.
 *
 * <p><b>Design decision: this class uses CODE-FACING hueNums (0-35), not user-facing hueNums (1-36).</b>
 * It is not a user-facing class. The stored ints are therefore code-facing step offsets in the range 0-35.
 * All circular addition happens through {@link HueNumGUI#circularAddOrSubtract(int)}; this class does no
 * modular arithmetic of its own. The hue passed to {@link #rotateTo(HueNumGUI)} and the hues in the
 * returned {@link AnchorHueSet} are user-facing, as everywhere else in the varyengine model.
 *
 * <p>Only two rules are validated: every int is in 0-35, and the first int is 0. Duplicates are legal;
 * the extreme case (0, 0, 0, 0) is allowed. The entries need not ascend. Immutable.
 *
 * <p>Example: the pattern (0, 2, 4, 6) rotated so its first anchor hue is at code-facing hueNum 10 gives
 * code-facing hueNums 10, 12, 14, 16. Rotated to code-facing 30 it gives 30, 32, 34 and 0 (36 wraps to 0).
 */
public final class AGAbstractPattern {

    private static final int MAX_CODE_FACING_HUE_NUM = 35;
    private static final int AG_COUNT = 4;

    private final int[] offsets = new int[AG_COUNT];   // [ag-1]; code-facing step offsets, offsets[0] == 0

    public AGAbstractPattern(int offsetAG1, int offsetAG2, int offsetAG3, int offsetAG4) {
        offsets[0] = requireCodeFacing(offsetAG1);
        offsets[1] = requireCodeFacing(offsetAG2);
        offsets[2] = requireCodeFacing(offsetAG3);
        offsets[3] = requireCodeFacing(offsetAG4);
        if (offsets[0] != 0) {
            throw new IllegalArgumentException(
                    "the first (AG1) entry of an AGAbstractPattern must be 0 (12 o'clock), was " + offsetAG1);
        } // end IF
    } // end constructor

    private static int requireCodeFacing(int codeFacingHueNum) {
        if (codeFacingHueNum < 0 || codeFacingHueNum > MAX_CODE_FACING_HUE_NUM) {
            throw new IllegalArgumentException(
                    "code-facing hueNum " + codeFacingHueNum + " out of range 0.." + MAX_CODE_FACING_HUE_NUM);
        } // end IF
        return codeFacingHueNum;
    } // end method requireCodeFacing

    /** The code-facing step offset (0-35) of {@code ag} (1-4) from the first anchor hue. */
    public int offsetForAG(int ag) {
        if (ag < 1 || ag > AG_COUNT) {
            throw new IllegalArgumentException("ag " + ag + " out of range 1.." + AG_COUNT);
        } // end IF
        return offsets[ag - 1];
    } // end method offsetForAG

    /** A copy of the four code-facing offsets in AG order. */
    public int[] offsets() {
        return Arrays.copyOf(offsets, AG_COUNT);
    } // end method offsets

    /**
     * Rotates the cookie-cutter so that AG1's anchor hue is {@code firstAnchorHue}; AG2-AG4 follow at
     * their offsets, clockwise, wrapping around the 36-step circle via {@link HueNumGUI#circularAddOrSubtract(int)}.
     *
     * @param firstAnchorHue where AG1's anchor hue is placed (a user-facing {@link HueNumGUI})
     * @return the four anchor hues in AG order (user-facing hue numbers inside the {@link AnchorHueSet})
     */
    public AnchorHueSet rotateTo(HueNumGUI firstAnchorHue) {
        if (firstAnchorHue == null) {
            throw new IllegalArgumentException("firstAnchorHue cannot be null");
        } // end IF
        return new AnchorHueSet(
                firstAnchorHue.circularAddOrSubtract(offsets[0]).getUserFacingHueNum(),
                firstAnchorHue.circularAddOrSubtract(offsets[1]).getUserFacingHueNum(),
                firstAnchorHue.circularAddOrSubtract(offsets[2]).getUserFacingHueNum(),
                firstAnchorHue.circularAddOrSubtract(offsets[3]).getUserFacingHueNum());
    } // end method rotateTo

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } // end IF
        if (!(o instanceof AGAbstractPattern)) {
            return false;
        } // end IF
        return Arrays.equals(offsets, ((AGAbstractPattern) o).offsets);
    } // end method equals

    @Override
    public int hashCode() {
        return Arrays.hashCode(offsets);
    } // end method hashCode

    /** Readable form with two digits per entry, e.g. {@code "00-02-04-06"}. */
    @Override
    public String toString() {
        return String.format("%02d-%02d-%02d-%02d", offsets[0], offsets[1], offsets[2], offsets[3]);
    } // end method toString

} // end class AGAbstractPattern
