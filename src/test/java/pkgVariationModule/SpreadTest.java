package pkgVariationModule;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.variationmodule.varyengine.model.Spread;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Verification of {@link Spread}: constructor validation (finite, >= 0, the
 * rounded sum cap <= 35), the forward map (rounding, wraparound, zero-extent
 * identity), contains, the strict locationOf (incl. the non-integer-extent
 * clamp), scaledBy, and equality.
 */
class SpreadTest {

    private static HueNumGUI hue(int userFacing) {
        return HueNumGUI.getHueNumGUIInstance(userFacing);
    }

    // ---------- constructor validation ----------

    @Test
    void ctor_rejectsNegativeNaNAndInfiniteExtents() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new Spread(-1, 0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new Spread(0, -0.1));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new Spread(Double.NaN, 0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new Spread(0, Double.NaN));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Spread(Double.POSITIVE_INFINITY, 0));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Spread(0, Double.NEGATIVE_INFINITY));
    }

    @Test
    void ctor_roundedSumCapAt35() {
        Assertions.assertDoesNotThrow(() -> new Spread(18, 17));       // reach 18 + 17 = 35
        Assertions.assertDoesNotThrow(() -> new Spread(17.4, 17.4));   // reach 17 + 17 = 34
        Assertions.assertThrows(IllegalArgumentException.class, () -> new Spread(18, 18));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Spread(17.5, 17.5));                          // reach 18 + 18 = 36
        Assertions.assertThrows(IllegalArgumentException.class, () -> new Spread(0, 36));
    }

    // ---------- forward mapping ----------

    @Test
    void hueNumAt_locationZero_isTheAnchor() {
        Spread s = new Spread(3, 4);
        Assertions.assertSame(hue(10), s.hueNumAt(hue(10), 0.0));
    }

    @Test
    void hueNumAt_scalesLocationByTheSignsSide() {
        Spread s = new Spread(3, 4);
        Assertions.assertSame(hue(12), s.hueNumAt(hue(10), 0.5));   // 0.5 * 4 = 2 CW
        Assertions.assertSame(hue(14), s.hueNumAt(hue(10), 1.0));   // 4 CW
        Assertions.assertSame(hue(8), s.hueNumAt(hue(10), -0.5));   // 0.5 * 3 rounds to 2 CCW
        Assertions.assertSame(hue(7), s.hueNumAt(hue(10), -1.0));   // 3 CCW
    }

    @Test
    void hueNumAt_wrapsAroundBothEnds() {
        Spread s = new Spread(4, 4);
        Assertions.assertSame(hue(3), s.hueNumAt(hue(35), 1.0));    // 35 + 4 wraps to 3
        Assertions.assertSame(hue(34), s.hueNumAt(hue(2), -1.0));   // 2 - 4 wraps to 34
    }

    @Test
    void hueNumAt_roundsHalfAwayFromZero() {
        // 0.5 * 5 = 2.5 -> 3 (half away from zero)
        Spread s = new Spread(5, 5);
        Assertions.assertSame(hue(13), s.hueNumAt(hue(10), 0.5));
        // -0.5 * 5 = -2.5 -> -3
        Assertions.assertSame(hue(7), s.hueNumAt(hue(10), -0.5));
        // exactly at an integer stays: 0.4 * 5 = 2.0 -> 2
        Assertions.assertSame(hue(12), s.hueNumAt(hue(10), 0.4));
    }

    @Test
    void hueNumAt_rejectsLocationsOutsideMinus1To1_includingNaN() {
        Spread s = new Spread(3, 4);
        Assertions.assertThrows(IllegalArgumentException.class, () -> s.hueNumAt(hue(10), 1.01));
        Assertions.assertThrows(IllegalArgumentException.class, () -> s.hueNumAt(hue(10), -1.01));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> s.hueNumAt(hue(10), Double.NaN));
    }

    @Test
    void hueNumAt_zeroExtents_everyLocationMapsToTheAnchor() {
        for (double loc = -1.0; loc <= 1.0; loc += 0.25) {
            Assertions.assertSame(hue(22), Spread.ZERO.hueNumAt(hue(22), loc), "loc=" + loc);
        }
    }

    @Test
    void hueNumAt_effectiveZero_belowHalfStepCollapsesToAnchor() {
        // Extent < 0.5 -> reach 0 -> still collapses to the anchor without snapping.
        Spread s = new Spread(0.4, 0.49);
        Assertions.assertSame(hue(9), s.hueNumAt(hue(9), 1.0));
        Assertions.assertSame(hue(9), s.hueNumAt(hue(9), -1.0));
    }

    // ---------- contains ----------

    @Test
    void contains_theAnchor_evenUnderZeroExtents() {
        Assertions.assertTrue(Spread.ZERO.contains(hue(5), hue(5)));
        Assertions.assertFalse(Spread.ZERO.contains(hue(5), hue(6)));
    }

    @Test
    void contains_usesTheSignsSideReach() {
        Spread s = new Spread(2, 4);   // reach: 2 CCW, 4 CW at anchor 10 -> {8..14}
        Assertions.assertTrue(s.contains(hue(10), hue(14)));   // +4, inside CW reach
        Assertions.assertTrue(s.contains(hue(10), hue(8)));    // -2, inside CCW reach
        Assertions.assertFalse(s.contains(hue(10), hue(15)));  // +5, outside CW reach
        Assertions.assertFalse(s.contains(hue(10), hue(7)));   // -3, outside CCW reach
    }

    @Test
    void contains_wrapsAround() {
        Spread s = new Spread(3, 3);
        Assertions.assertTrue(s.contains(hue(36), hue(2)));    // 36 + 2 wraps to 2
        Assertions.assertTrue(s.contains(hue(2), hue(35)));    // 2 - 3 wraps to 35
        Assertions.assertFalse(s.contains(hue(36), hue(4)));
    }

    // ---------- locationOf (strict) ----------

    @Test
    void locationOf_anchorIsZero() {
        Assertions.assertEquals(0.0, new Spread(3, 4).locationOf(hue(10), hue(10)));
        Assertions.assertEquals(0.0, Spread.ZERO.locationOf(hue(10), hue(10)));
    }

    @Test
    void locationOf_memberHues() {
        Spread s = new Spread(3, 4);
        Assertions.assertEquals(0.5, s.locationOf(hue(10), hue(12)), 1e-9);   // k=2 / e=4
        Assertions.assertEquals(1.0, s.locationOf(hue(10), hue(14)), 1e-9);   // k=4 / e=4
    }

    @Test
    void locationOf_memberHues_ccwSide() {
        Spread s = new Spread(3, 4);
        // k = -2 -> -2 / 3 = -0.666...
        Assertions.assertEquals(-2.0 / 3.0, s.locationOf(hue(10), hue(8)), 1e-9);
        Assertions.assertEquals(-1.0, s.locationOf(hue(10), hue(7)), 1e-9);   // k=-3 / e=3
    }

    @Test
    void locationOf_throwsOutsideTheSpread() {
        Spread s = new Spread(2, 4);
        Assertions.assertThrows(IllegalArgumentException.class, () -> s.locationOf(hue(10), hue(15)));
        Assertions.assertThrows(IllegalArgumentException.class, () -> s.locationOf(hue(10), hue(7)));
        Assertions.assertThrows(IllegalArgumentException.class, () -> s.locationOf(hue(10), hue(28))); // antipode
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> Spread.ZERO.locationOf(hue(10), hue(11)));
    }

    @Test
    void locationOf_clampsWhenReachExceedsTheRealExtent() {
        // e = 0.5 -> reach 1; k = 1 is inside but k/e = 2.0 clamps to 1.0.
        Assertions.assertEquals(1.0, new Spread(0.5, 0.5).locationOf(hue(10), hue(11)), 1e-9);
        Assertions.assertEquals(-1.0, new Spread(0.5, 0.5).locationOf(hue(10), hue(9)), 1e-9);
        // e = 2.5 -> reach 3; k = 3 inside, 3/2.5 = 1.2 clamps to 1.0.
        Assertions.assertEquals(1.0, new Spread(2.5, 2.5).locationOf(hue(10), hue(13)), 1e-9);
    }

    // ---------- round trip ----------

    @Test
    void roundTrip_everyMemberHueRecoversItself_integerExtentsAllAnchors() {
        Spread s = new Spread(3, 4);
        for (int anchor = 1; anchor <= 36; anchor++) {
            HueNumGUI a = hue(anchor);
            for (int k = -3; k <= 4; k++) {
                HueNumGUI member = a.circularAddOrSubtract(k);
                Assertions.assertSame(member,
                        s.hueNumAt(a, s.locationOf(a, member)),
                        "anchor=" + anchor + " k=" + k);
            }
        }
    }

    @Test
    void roundTrip_memberHues_nonIntegerExtents() {
        // reach 3 > e 2.5: the outer member lands at the clamped 1.0 but still
        // round-trips through the forward map (reach-based both ways).
        Spread s = new Spread(2.5, 2.5);
        for (int k = -3; k <= 3; k++) {
            HueNumGUI member = hue(10).circularAddOrSubtract(k);
            Assertions.assertSame(member,
                    s.hueNumAt(hue(10), s.locationOf(hue(10), member)), "k=" + k);
        }
    }

    // ---------- scaledBy ----------

    @Test
    void scaledBy_multipliesBothExtents() {
        Spread s = new Spread(3, 4).scaledBy(0.5);
        Assertions.assertEquals(1.5, s.extentCCW(), 1e-9);
        Assertions.assertEquals(2.0, s.extentCW(), 1e-9);
    }

    @Test
    void scaledBy_factorZeroGivesExactZero() {
        Spread s = new Spread(3, 4).scaledBy(0.0);
        Assertions.assertEquals(Spread.ZERO, s);
        Assertions.assertSame(hue(10), s.hueNumAt(hue(10), 1.0));
    }

    @Test
    void scaledBy_rejectsBadFactors() {
        Spread s = new Spread(3, 4);
        Assertions.assertThrows(IllegalArgumentException.class, () -> s.scaledBy(-0.1));
        Assertions.assertThrows(IllegalArgumentException.class, () -> s.scaledBy(Double.NaN));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> s.scaledBy(Double.POSITIVE_INFINITY));
    }

    @Test
    void scaledBy_pastTheSumCapThrows() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Spread(10, 10).scaledBy(2.0));   // reach 20 + 20 = 40 > 35
    }

    // ---------- equality / readable form ----------

    @Test
    void equalsAndHashCode_followTheTwoExtents() {
        Assertions.assertEquals(new Spread(3, 4), new Spread(3.0, 4.0));
        Assertions.assertEquals(new Spread(3, 4).hashCode(), new Spread(3.0, 4.0).hashCode());
        Assertions.assertNotEquals(new Spread(3, 4), new Spread(4, 3));
        Assertions.assertEquals(Spread.ZERO, new Spread(0, 0));
    }

    @Test
    void toString_namesBothExtents() {
        Assertions.assertEquals("Spread(ccw=3.0, cw=4.0)", new Spread(3, 4).toString());
    }
}
