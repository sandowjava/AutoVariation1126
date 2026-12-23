package pkgVariationModule;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.variationmodule.varyengine.model.AnchoredSpread;
import com.csurf.variationmodule.varyengine.model.Spread;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Verification of {@link AnchoredSpread}: it is a pure delegate — every method
 * is equivalent to the corresponding anchor-parameterized {@link Spread} call —
 * plus its accessors and equality.
 */
class AnchoredSpreadTest {

    private static HueNumGUI hue(int userFacing) {
        return HueNumGUI.getHueNumGUIInstance(userFacing);
    }

    @Test
    void accessors_exposeThePair() {
        Spread s = new Spread(3, 4);
        AnchoredSpread as = s.atAnchor(hue(10));
        Assertions.assertSame(hue(10), as.anchorHue());
        Assertions.assertSame(s, as.spread());
    }

    @Test
    void hueNumAt_delegatesToTheAnchoredForwardMap() {
        Spread s = new Spread(3, 4);
        AnchoredSpread as = s.atAnchor(hue(10));
        for (double loc = -1.0; loc <= 1.0; loc += 0.25) {
            Assertions.assertSame(s.hueNumAt(hue(10), loc), as.hueNumAt(loc), "loc=" + loc);
        }
        Assertions.assertSame(hue(14), as.hueNumAt(1.0));
    }

    @Test
    void contains_andLocationOf_delegate() {
        Spread s = new Spread(2, 4);
        AnchoredSpread as = s.atAnchor(hue(10));
        Assertions.assertTrue(as.contains(hue(14)));
        Assertions.assertFalse(as.contains(hue(15)));
        Assertions.assertEquals(s.locationOf(hue(10), hue(12)), as.locationOf(hue(12)), 1e-9);
        Assertions.assertThrows(IllegalArgumentException.class, () -> as.locationOf(hue(15)));
    }

    @Test
    void atAnchor_rejectsNullAnchor() {
        Assertions.assertThrows(NullPointerException.class, () -> new Spread(3, 4).atAnchor(null));
    }

    @Test
    void equalsAndHashCode_followThePair() {
        Spread s = new Spread(3, 4);
        AnchoredSpread a = s.atAnchor(hue(10));
        AnchoredSpread b = new Spread(3, 4).atAnchor(hue(10));
        Assertions.assertEquals(a, b);
        Assertions.assertEquals(a.hashCode(), b.hashCode());
        Assertions.assertNotEquals(a, s.atAnchor(hue(11)));
        Assertions.assertNotEquals(a, new Spread(3, 5).atAnchor(hue(10)));
    }
}
