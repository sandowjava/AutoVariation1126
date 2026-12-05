package pkgVariationModule;

import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.ostwald.domainmonotri.model.MonotriPage;
import com.csurf.ostwald.domainmonotri.model.OstHueColumnStep;
import com.csurf.ostwald.domainmonotri.model.OstPosition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Invariant and round-trip checks for the Ostwald-triangle position arithmetic.
 * Every position on the triangle satisfies, for column C, step S, white series W,
 * black series B:
 *   W == S - 1
 *   B == C - S
 *   W + B == C - 1        (each column is the diagonal of constant W+B)
 *
 * The OstPosition singleton table (built by the hand-coded per-column blocks in
 * createOstPositionFromFillOrderNum), the param-bundle factory
 * createParamBundleFromFillOrderNum, the OstHueColumnStep constructors, and the
 * inverse map calcFillOrderNumFromWseriesBseries must all agree on these
 * identities for every one of the 78 positions.
 */
class OstHueColumnStepInvariantTest {

    private static final int POSITION_COUNT = 78;
    private static final int COLUMN_EDGE = 12;

    @Test
    void all78OstPositionsSatisfyInvariant() {
        for (int fo = 1; fo <= POSITION_COUNT; fo++) {
            OstPosition pos = OstPosition.getInstance(fo);
            int col = pos.getColumnNum();
            int step = pos.getStepNum();
            int w = pos.getWhiteSeriesNum();
            int b = pos.getBlackSeriesNum();

            assertEquals(step - 1, w,
                    "fillOrder " + fo + ": W != step - 1");
            assertEquals(col - step, b,
                    "fillOrder " + fo + ": B != column - step");
            assertEquals(col - 1, w + b,
                    "fillOrder " + fo + ": W + B != column - 1");
        }
    }

    @Test
    void constructedStepsSatisfyInvariantAll78() {
        // Convenience constructor -> createParamBundleFromFillOrderNum ->
        // OstPosition cross-checks -> verifyPositionInvariant.
        for (int fo = 1; fo <= POSITION_COUNT; fo++) {
            OstHueColumnStep ohcs = new OstHueColumnStep(0, fo);

            assertEquals(ohcs.getStep() - 1, ohcs.getSeriesW(),
                    "fillOrder " + fo + ": seriesW != step - 1");
            assertEquals(ohcs.getColumn() - ohcs.getStep(), ohcs.getSeriesB(),
                    "fillOrder " + fo + ": seriesB != column - step");
            assertEquals(ohcs.getColumn() - 1, ohcs.getSeriesW() + ohcs.getSeriesB(),
                    "fillOrder " + fo + ": seriesW + seriesB != column - 1");
            assertEquals(fo, ohcs.getFillOrderNum());
        }
    }

    @Test
    void columnStepConstructorRoundTripsAll78() {
        // (fillOrder -> position -> column,step) -> ctor (HueNumGUI, col, step)
        // -> getColorByOHCS lookup -> same OstPosition back.
        HueNumGUI hue = HueNumGUI.getHueNumGUIInstance(1);
        for (int fo = 1; fo <= POSITION_COUNT; fo++) {
            OstPosition pos = OstPosition.getInstance(fo);

            OstHueColumnStep ohcs =
                    new OstHueColumnStep(hue, pos.getColumnNum(), pos.getStepNum());

            assertEquals(fo, ohcs.getFillOrderNum(),
                    "(col=" + pos.getColumnNum() + ",step=" + pos.getStepNum()
                            + ") did not look up fillOrder " + fo);
            assertSame(pos, ohcs.getOstPosition(),
                    "ctor-2 must resolve the same OstPosition singleton");
        }
    }

    @Test
    void convertColumnStepMatchesPositionAll78() {
        for (int fo = 1; fo <= POSITION_COUNT; fo++) {
            OstPosition pos = OstPosition.getInstance(fo);
            int[] wb = OstPosition.convertColumnStepToWseriesBseries(
                    pos.getColumnNum(), pos.getStepNum());

            assertEquals(pos.getWhiteSeriesNum(), wb[0],
                    "fillOrder " + fo + ": converted W mismatch");
            assertEquals(pos.getBlackSeriesNum(), wb[1],
                    "fillOrder " + fo + ": converted B mismatch");
        }
    }

    @Test
    void fillOrderRoundTripsThroughWseriesBseriesAll78() {
        // Inverse map: position -> (W,B) -> calcFillOrderNumFromWseriesBseries -> fillOrder.
        for (int fo = 1; fo <= POSITION_COUNT; fo++) {
            OstPosition pos = OstPosition.getInstance(fo);
            int back = MonotriPage.calcFillOrderNumFromWseriesBseries(
                    pos.getWhiteSeriesNum(), pos.getBlackSeriesNum());

            assertEquals(fo, back,
                    "fillOrder " + fo + " did not round-trip through W/B series");
        }
    }

    @Test
    void wseriesBseriesOracleAcrossFullSquare() {
        // Oracle over the whole 12x12 W/B square: on-triangle iff W+B <= 11.
        for (int w = 0; w <= COLUMN_EDGE - 1; w++) {
            for (int b = 0; b <= COLUMN_EDGE - 1; b++) {
                int fo = MonotriPage.calcFillOrderNumFromWseriesBseries(w, b);
                if (w + b > COLUMN_EDGE - 1) {
                    assertEquals(-1, fo,
                            "(" + w + "," + b + ") is off-triangle and must return -1");
                } else {
                    assertTrue(fo >= 1 && fo <= POSITION_COUNT,
                            "(" + w + "," + b + ") must map to a valid fillOrder");
                    OstPosition pos = OstPosition.getInstance(fo);
                    assertEquals(w, pos.getWhiteSeriesNum(),
                            "fillOrder " + fo + " resolved wrong W");
                    assertEquals(b, pos.getBlackSeriesNum(),
                            "fillOrder " + fo + " resolved wrong B");
                    assertEquals(w + b + 1, pos.getColumnNum(),
                            "fillOrder " + fo + " resolved wrong column");
                }
            }
        }
    }
}
