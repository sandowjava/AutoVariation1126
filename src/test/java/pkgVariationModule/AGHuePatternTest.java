package pkgVariationModule;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.variationmodule.varyengine.model.AGHuePattern;
import com.csurf.variationmodule.varyengine.model.AnchorHueSet;
import com.csurf.variationmodule.varyengine.model.AnchoredSpread;
import com.csurf.variationmodule.varyengine.model.Spread;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Verification of the Spread-bearing {@link AGHuePattern}: the internal
 * spreads ctor and its validation, the {@code synthetic} factories and their
 * generated names ({@code -synt} / {@code -syntNN}), the per-AG accessors, the
 * zero-extent compatibility of the cataloged path, and name-only equality.
 */
class AGHuePatternTest {

    private static HueNumGUI hue(int userFacing) {
        return HueNumGUI.getHueNumGUIInstance(userFacing);
    }

    private static AnchorHueSet set() {
        return new AnchorHueSet(13, 10, 6, 8);
    }

    private static Spread[] spreads() {
        return new Spread[]{new Spread(0, 0), new Spread(1, 2),
                new Spread(3, 4), new Spread(2, 3)};
    }

    // ---------- synthetic naming ----------

    @Test
    void synthetic_nameIsCanonicalPrefixPlusSynt() {
        AGHuePattern p = AGHuePattern.synthetic(set(), spreads());
        Assertions.assertEquals("13-10-06-08-synt", p.getName());
    }

    @Test
    void synthetic_nameCarriesTheRowTag() {
        Assertions.assertEquals("13-10-06-08-synt07",
                AGHuePattern.synthetic(set(), spreads(), 7).getName());
        Assertions.assertEquals("13-10-06-08-synt12",
                AGHuePattern.synthetic(set(), spreads(), 12).getName());
    }

    @Test
    void synthetic_prefixZeroPadsEveryHue() {
        AGHuePattern p = AGHuePattern.synthetic(new AnchorHueSet(1, 2, 3, 4), spreads());
        Assertions.assertEquals("01-02-03-04-synt", p.getName());
    }

    @Test
    void synthetic_rejectsBadSpreads() {
        Assertions.assertThrows(NullPointerException.class,
                () -> AGHuePattern.synthetic(set(), null));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> AGHuePattern.synthetic(set(), new Spread[]{Spread.ZERO}));
        Assertions.assertThrows(NullPointerException.class,
                () -> AGHuePattern.synthetic(set(),
                        new Spread[]{Spread.ZERO, Spread.ZERO, Spread.ZERO, null}));
        Assertions.assertThrows(NullPointerException.class,
                () -> AGHuePattern.synthetic(null, spreads()));
    }

    // ---------- per-AG accessors ----------

    @Test
    void spreadForAG_returnsTheBoundSpreads() {
        Spread[] in = spreads();
        AGHuePattern p = AGHuePattern.synthetic(set(), in);
        for (int ag = 1; ag <= 4; ag++) {
            Assertions.assertSame(in[ag - 1], p.spreadForAG(ag), "AG" + ag);
        }
    }

    @Test
    void spreadForAG_rejectsAgOutsideOneToFour() {
        AGHuePattern p = AGHuePattern.synthetic(set(), spreads());
        Assertions.assertThrows(IllegalArgumentException.class, () -> p.spreadForAG(0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> p.spreadForAG(5));
    }

    @Test
    void anchoredSpreadForAG_placesTheSpreadAtTheAGsAnchorHue() {
        AGHuePattern p = AGHuePattern.synthetic(set(), spreads());
        // AG3: anchor hue 6, Spread(3,4) -> forward +4 lands on 10.
        AnchoredSpread as = p.anchoredSpreadForAG(3);
        Assertions.assertSame(hue(6), as.anchorHue());
        Assertions.assertSame(hue(10), as.hueNumAt(1.0));
        Assertions.assertEquals(new Spread(3, 4).atAnchor(hue(6)), as);
    }

    @Test
    void hueNumAt_isTheOneLineJoin() {
        AGHuePattern p = AGHuePattern.synthetic(set(), spreads());
        // AG4: anchor 8, Spread(2,3): loc -1.0 -> -2 -> 6; loc 1.0 -> +3 -> 11.
        Assertions.assertSame(hue(6), p.hueNumAt(4, -1.0));
        Assertions.assertSame(hue(11), p.hueNumAt(4, 1.0));
        Assertions.assertSame(hue(8), p.hueNumAt(4, 0.0));
    }

    // ---------- cataloged path: zero-extent compatibility ----------

    @Test
    void catalogedCtor_carriesZeroSpreads() {
        AGHuePattern p = new AGHuePattern("13-10-06-08", set());
        for (int ag = 1; ag <= 4; ag++) {
            Assertions.assertEquals(Spread.ZERO, p.spreadForAG(ag), "AG" + ag);
            // hueNumAt degenerates to the anchor hue for every location.
            Assertions.assertSame(p.anchorHueForAG(ag), p.hueNumAt(ag, -1.0), "AG" + ag);
            Assertions.assertSame(p.anchorHueForAG(ag), p.hueNumAt(ag, 1.0), "AG" + ag);
            Assertions.assertTrue(p.anchoredSpreadForAG(ag).contains(p.anchorHueForAG(ag)));
        }
    }

    // ---------- name-only equality ----------

    @Test
    void equality_isNameOnly_evenAcrossDifferentSpreads() {
        AGHuePattern a = AGHuePattern.synthetic(set(), spreads());   // name "13-10-06-08-synt", real spreads
        // same name via the cataloged ctor -> equal despite zero vs. real spreads
        AGHuePattern b = new AGHuePattern("13-10-06-08-synt", set());
        Assertions.assertEquals(a, b);
        Assertions.assertEquals(a.hashCode(), b.hashCode());
        // a different generated name -> not equal
        Assertions.assertNotEquals(a, AGHuePattern.synthetic(set(), spreads(), 7));
    }
}
