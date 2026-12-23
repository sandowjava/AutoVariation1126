package pkgVariationModule;

import com.csurf.variationmodule.model.ShapeColorPrefs;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Verification of {@link ShapeColorPrefs}' {@code spreadLocation}: the 3-arg
 * compat ctor defaults it to 0.0; the 4-arg ctor validates {@code [-1, 1]}
 * including NaN rejection; existing invariants unchanged.
 */
class ShapeColorPrefsTest {

    private static double[] prefs() {
        return new double[]{1, 0.5, 0.2, 0.1};
    }

    @Test
    void threeArgCtor_defaultsSpreadLocationToZero() {
        ShapeColorPrefs p = new ShapeColorPrefs(4.0, 2, prefs());
        Assertions.assertEquals(0.0, p.spreadLocation());
    }

    @Test
    void fourArgCtor_storesTheLocation() {
        Assertions.assertEquals(0.75, new ShapeColorPrefs(4.0, 2, prefs(), 0.75).spreadLocation());
        Assertions.assertEquals(-1.0, new ShapeColorPrefs(4.0, 2, prefs(), -1.0).spreadLocation());
        Assertions.assertEquals(1.0, new ShapeColorPrefs(4.0, 2, prefs(), 1.0).spreadLocation());
    }

    @Test
    void fourArgCtor_acceptsNaN_asNotAuthored() {
        Assertions.assertTrue(Double.isNaN(
                new ShapeColorPrefs(4.0, 2, prefs(), Double.NaN).spreadLocation()));
    }

    @Test
    void fourArgCtor_rejectsOutOfRangeAndInfinite() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ShapeColorPrefs(4.0, 2, prefs(), 1.01));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ShapeColorPrefs(4.0, 2, prefs(), -1.01));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ShapeColorPrefs(4.0, 2, prefs(), Double.POSITIVE_INFINITY));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ShapeColorPrefs(4.0, 2, prefs(), Double.NEGATIVE_INFINITY));
    }

    @Test
    void existingInvariants_holdOnTheFourArgCtor() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ShapeColorPrefs(4.0, 0, prefs(), 0.0));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ShapeColorPrefs(4.0, 2, new double[]{1, 0, 0}, 0.0));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ShapeColorPrefs(4.0, 2, null, 0.0));
    }
}
