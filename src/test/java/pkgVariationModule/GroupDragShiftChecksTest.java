package pkgVariationModule;

import com.csurf.ostwald.domainmonotri.model.ColorPtOstDot;
import com.csurf.ostwald.domainmonotri.model.MonotriBook;
import com.csurf.ostwald.domainmonotri.model.MonotriPage;
import com.csurf.templatecore.controller.TemplatePaletteShift;
import com.csurf.templatecore.model.DrawObj;
import com.csurf.templatecore.model.SelectionGroup;
import com.csurf.templatecore.model.ShiftSpecify;
import org.junit.jupiter.api.Test;

import java.awt.geom.GeneralPath;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for the drag-shift triangle-boundary fix and the associated
 * null-color hardening, both added 120526.
 *
 * The Ostwald triangle constraint is {W >= 0, B >= 0, W+B <= 11}; the gray-scale
 * axis IS W+B == 11. TemplatePaletteShift.groupDragShiftChecksOK now enforces
 * the full constraint: the four per-axis checks plus a group-wide check that
 * max(W+B) + shiftW + shiftB cannot exceed 11.
 *
 * Defensive layers behind that check: shiftOneDrawObj throws
 * IllegalStateException on a null page lookup (the per-object catch in
 * recolorByDragShift logs it and leaves that DrawObj unchanged), and
 * DrawObj.setColor(null) logs SEVERE and throws IllegalArgumentException.
 *
 * Historical bug: the checks bounded each axis independently, so a drag that
 * pushed a position through the hypotenuse passed validation, looked up a
 * non-existent fillOrder (-1), got a null ColorPtOstDot, and setColor(null)
 * silently substituted the pure hue of code hue 0 (user-facing hue 1,
 * column 1, step 1 = pure yellow).
 */
public class GroupDragShiftChecksTest {

    private final TemplatePaletteShift paletteShift = new TemplatePaletteShift();
    private final MonotriPage yellowPage = MonotriBook.getInstance().getMonoTriPage(0);

    private DrawObj drawObjAt(String name, int fillOrderNum) {
        ColorPtOstDot dot = yellowPage.getColorByFillOrder(fillOrderNum);
        assertNotNull(dot, "test setup: expected a dot at fillOrder " + fillOrderNum);
        return new DrawObj(name, new GeneralPath(), dot);
    }

    private SelectionGroup groupOf(DrawObj... drawObjs) {
        Set<DrawObj> set = new HashSet<>();
        for (DrawObj d : drawObjs) {
            set.add(d);
        }
        return new SelectionGroup(set);
    }

    @Test
    void rejectsShiftThroughGrayAxisHypotenuse() {
        // Gray at fillOrder 70 = column 12, (W,B) = (3,8), W+B = 11.
        // Drag (+4,+2): each axis stays within 0-11, but new W+B = 17 > 11.
        DrawObj gray = drawObjAt("gray", 70);
        DrawObj handle = drawObjAt("handle", 1); // pure hue, (W,B) = (0,0)
        SelectionGroup group = groupOf(gray, handle);

        assertFalse(paletteShift.groupDragShiftChecksOK(group, new ShiftSpecify(4, 2)),
                "shift (+4,+2) pushes the gray dot past the W+B <= 11 hypotenuse");
    }

    @Test
    void allowsShiftAlongGrayAxis() {
        // Gray (3,8): drag (+1,-1) keeps W+B == 11 -> another gray position.
        DrawObj gray = drawObjAt("gray", 70);
        SelectionGroup group = groupOf(gray);

        assertTrue(paletteShift.groupDragShiftChecksOK(group, new ShiftSpecify(1, -1)));
    }

    @Test
    void allowsGrayToChromaticDrag() {
        // Gray (3,8): drag (-2,-3) -> (1,5), W+B = 6, inside the triangle.
        DrawObj gray = drawObjAt("gray", 70);
        SelectionGroup group = groupOf(gray);

        assertTrue(paletteShift.groupDragShiftChecksOK(group, new ShiftSpecify(-2, -3)));
    }

    @Test
    void acceptsLandingExactlyOnHypotenuse() {
        // fillOrder 30 = column 6 -> (W,B) = (3,2), W+B = 5.
        // Drag (+3,+3) -> (6,5), W+B = 11 exactly: lands on the gray axis, allowed.
        DrawObj dot = drawObjAt("mid", 30);
        SelectionGroup group = groupOf(dot);

        assertTrue(paletteShift.groupDragShiftChecksOK(group, new ShiftSpecify(3, 3)),
                "landing exactly on W+B == 11 is still inside the triangle");
    }

    @Test
    void rejectsInteriorObjectEvenWhenAxisExtremesPass() {
        // fillOrder 30 -> (3,2), W+B = 5; fillOrder 1 -> (0,0).
        // Drag (+4,+3): W max 3+4=7 <= 11, B max 2+3=5 <= 11, mins stay >= 0 -
        // every per-axis check passes, but the (3,2) object lands at (7,5), W+B = 12.
        DrawObj mid = drawObjAt("mid", 30);
        DrawObj handle = drawObjAt("handle", 1);
        SelectionGroup group = groupOf(mid, handle);

        assertFalse(paletteShift.groupDragShiftChecksOK(group, new ShiftSpecify(4, 3)),
                "per-axis extremes must not hide an interior object crossing W+B == 11");
    }

    @Test
    void rejectsNegativeShiftOutOfTriangle() {
        DrawObj dot = drawObjAt("nearZero", 1); // (0,0)
        SelectionGroup group = groupOf(dot);

        assertFalse(paletteShift.groupDragShiftChecksOK(group, new ShiftSpecify(-1, 0)));
        assertFalse(paletteShift.groupDragShiftChecksOK(group, new ShiftSpecify(0, -1)));
    }

    @Test
    void setColorNullThrowsAndLeavesColorUnchanged() {
        // 120526 hardening: setColor(null) must not silently substitute the
        // code-hue-0 pure yellow default; it throws and the DrawObj keeps its color.
        DrawObj gray = drawObjAt("gray", 70);
        ColorPtOstDot original = gray.getCurrentColor();

        assertThrows(IllegalArgumentException.class, () -> gray.setColor(null));
        assertSame(original, gray.getCurrentColor(),
                "failed setColor must not mutate the DrawObj's color");
    }
}
