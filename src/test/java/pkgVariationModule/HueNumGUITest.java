package pkgVariationModule;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Verification of {@link HueNumGUI#circularDifferenceTo}: direction, wraparound,
 * the antipodal +18 convention, range (-18, 18], and the inverse-of-
 * circularAddOrSubtract property over all hue pairs.
 */
class HueNumGUITest {

    private static HueNumGUI hue(int userFacing) {
        return HueNumGUI.getHueNumGUIInstance(userFacing);
    }

    @Test
    void differenceTo_sameHue_isZero() {
        Assertions.assertEquals(0, hue(7).circularDifferenceTo(hue(7)));
        Assertions.assertEquals(0, hue(36).circularDifferenceTo(hue(36)));
    }

    @Test
    void differenceTo_cwNeighbor_isPositive() {
        Assertions.assertEquals(1, hue(7).circularDifferenceTo(hue(8)));
        Assertions.assertEquals(5, hue(7).circularDifferenceTo(hue(12)));
    }

    @Test
    void differenceTo_ccwNeighbor_isNegative() {
        Assertions.assertEquals(-1, hue(7).circularDifferenceTo(hue(6)));
        Assertions.assertEquals(-5, hue(7).circularDifferenceTo(hue(2)));
    }

    @Test
    void differenceTo_wrapsAroundBothEnds() {
        // 1 is one step CW of 36; 36 is one step CCW of 1.
        Assertions.assertEquals(1, hue(36).circularDifferenceTo(hue(1)));
        Assertions.assertEquals(-1, hue(1).circularDifferenceTo(hue(36)));
        Assertions.assertEquals(-17, hue(18).circularDifferenceTo(hue(1)));
        Assertions.assertEquals(17, hue(1).circularDifferenceTo(hue(18)));
    }

    @Test
    void differenceTo_antipodalHue_isPlus18() {
        // The antipode could be -18 or +18; the convention is +18 (CW side).
        Assertions.assertEquals(18, hue(1).circularDifferenceTo(hue(19)));
        Assertions.assertEquals(18, hue(19).circularDifferenceTo(hue(1)));
        Assertions.assertEquals(18, hue(10).circularDifferenceTo(hue(28)));
    }

    @Test
    void differenceTo_allPairs_stayInMinus18ToPlus18ExclusiveMinus() {
        for (int a = 1; a <= 36; a++) {
            for (int b = 1; b <= 36; b++) {
                int k = hue(a).circularDifferenceTo(hue(b));
                Assertions.assertTrue(k > -18 && k <= 18,
                        "k=" + k + " for " + a + " -> " + b);
            }
        }
    }

    @Test
    void differenceTo_isTheInverseOfCircularAddOrSubtract_allPairs() {
        for (int a = 1; a <= 36; a++) {
            for (int b = 1; b <= 36; b++) {
                HueNumGUI from = hue(a);
                HueNumGUI target = hue(b);
                Assertions.assertSame(target,
                        from.circularAddOrSubtract(from.circularDifferenceTo(target)),
                        a + " -> " + b);
            }
        }
    }

    @Test
    void getInstance_outOfRange_throwsIllegalArgumentException() {
        // the factory's own guard — previously these surfaced as ArrayIndexOutOfBounds
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> HueNumGUI.getHueNumGUIInstance(0));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> HueNumGUI.getHueNumGUIInstance(37));
        // and the valid extremes still resolve
        Assertions.assertEquals(1, hue(1).getUserFacingHueNum());
        Assertions.assertEquals(36, hue(36).getUserFacingHueNum());
    }
}
