package pkgVariationModule;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.variationmodule.varyengine.model.AGAbstractPattern;
import com.csurf.variationmodule.varyengine.model.AnchorHueSet;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Verification of {@link AGAbstractPattern}: validation (0-35, first entry 0), rotation through
 * {@link HueNumGUI} including wraparound, and the two-digit readable form.
 */
class AGAbstractPatternTest {

    private static HueNumGUI fromCodeFacing(int codeFacingHueNum) {
        return HueNumGUI.getHueNumGUIInstance(codeFacingHueNum + 1);
    }

    private static void assertCodeFacingHues(AnchorHueSet set, int... expectedCodeFacing) {
        for (int ag = 1; ag <= 4; ag++) {
            Assertions.assertEquals(expectedCodeFacing[ag - 1] + 1, set.hueNumForAG(ag), "AG" + ag);
        }
    }

    // ---------- validation ----------

    @Test
    void firstEntryMustBeZero() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AGAbstractPattern(1, 2, 4, 6));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AGAbstractPattern(35, 0, 0, 0));
    }

    @Test
    void entriesOutsideZeroTo35_areRejected() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AGAbstractPattern(0, -1, 0, 0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AGAbstractPattern(0, 0, 36, 0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AGAbstractPattern(0, 0, 0, 100));
    }

    @Test
    void duplicatesAndNonAscendingAreLegal_extremeCaseAllZeros() {
        Assertions.assertDoesNotThrow(() -> new AGAbstractPattern(0, 0, 0, 0));
        Assertions.assertDoesNotThrow(() -> new AGAbstractPattern(0, 18, 9, 9));
        Assertions.assertDoesNotThrow(() -> new AGAbstractPattern(0, 35, 0, 35));
    }

    // ---------- rotation ----------

    @Test
    void rotate_atZero_keepsTheCutterOrientation() {
        assertCodeFacingHues(new AGAbstractPattern(0, 2, 4, 6).rotateTo(fromCodeFacing(0)), 0, 2, 4, 6);
    }

    @Test
    void rotate_toCodeFacing10() {
        assertCodeFacingHues(new AGAbstractPattern(0, 2, 4, 6).rotateTo(fromCodeFacing(10)), 10, 12, 14, 16);
    }

    @Test
    void rotate_toCodeFacing30_wrapsThe36To0() {
        AnchorHueSet set = new AGAbstractPattern(0, 2, 4, 6).rotateTo(fromCodeFacing(30));
        assertCodeFacingHues(set, 30, 32, 34, 0);
        Assertions.assertEquals(1, set.hueNumForAG(4));   // user-facing 1 == code-facing 0
    }

    @Test
    void rotate_userFacingHueNumsLandInAnchorHueSet() {
        AnchorHueSet set = new AGAbstractPattern(0, 2, 4, 6).rotateTo(HueNumGUI.getHueNumGUIInstance(11));
        Assertions.assertEquals(new AnchorHueSet(11, 13, 15, 17), set);
    }

    @Test
    void rotate_allZerosGivesFourIdenticalHues() {
        AnchorHueSet set = new AGAbstractPattern(0, 0, 0, 0).rotateTo(HueNumGUI.getHueNumGUIInstance(36));
        Assertions.assertEquals(new AnchorHueSet(36, 36, 36, 36), set);
    }

    @Test
    void rotate_nullFirstAnchorHue_isRejected() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AGAbstractPattern(0, 2, 4, 6).rotateTo(null));
    }

    // ---------- accessors, equality, readable form ----------

    @Test
    void toString_usesTwoDigits() {
        Assertions.assertEquals("00-02-04-06", new AGAbstractPattern(0, 2, 4, 6).toString());
        Assertions.assertEquals("00-18-09-35", new AGAbstractPattern(0, 18, 9, 35).toString());
        Assertions.assertEquals("00-00-00-00", new AGAbstractPattern(0, 0, 0, 0).toString());
    }

    @Test
    void equalsAndHashCode_followTheFourInts() {
        AGAbstractPattern a = new AGAbstractPattern(0, 2, 4, 6);
        AGAbstractPattern b = new AGAbstractPattern(0, 2, 4, 6);
        Assertions.assertEquals(a, b);
        Assertions.assertEquals(a.hashCode(), b.hashCode());
        Assertions.assertNotEquals(a, new AGAbstractPattern(0, 2, 4, 7));
    }

    @Test
    void offsets_returnsADefensiveCopy() {
        AGAbstractPattern pattern = new AGAbstractPattern(0, 2, 4, 6);
        int[] copy = pattern.offsets();
        copy[1] = 30;
        Assertions.assertEquals(2, pattern.offsetForAG(2));
        Assertions.assertArrayEquals(new int[]{0, 2, 4, 6}, pattern.offsets());
    }

    @Test
    void offsetForAG_rejectsAgOutsideOneToFour() {
        AGAbstractPattern pattern = new AGAbstractPattern(0, 2, 4, 6);
        Assertions.assertThrows(IllegalArgumentException.class, () -> pattern.offsetForAG(0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> pattern.offsetForAG(5));
    }
}
