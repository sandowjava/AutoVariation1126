# COMMIT_MESSAGE_0P (120526): Drag-shift triangle boundary fix (W+B <= 11) and setColor null hardening

## Overview

Fixes a long-standing drag-recoloring bug in the MonotriWorkFrame UI: a
selection-group drag that pushed a gray-scale DrawObj outside the Ostwald
triangle recolored it to user-facing hue 1, column 1, step 1 (pure yellow)
instead of rejecting the whole drag. Two layers of changes:

1. **Triangle-boundary validation.** `TemplatePaletteShift.groupDragShiftChecksOK`
   now enforces the full position constraint `{0 <= W <= 11, 0 <= B <= 11,
   W+B <= 11}` via a fifth check on the group's maximum combined W+B sum —
   previously it bounded each axis independently and could not catch a
   position leaving the triangle through the gray-scale hypotenuse.
2. **Null-color hardening.** `DrawObj.setColor(null)` now logs SEVERE and
   throws `IllegalArgumentException` instead of silently substituting the
   code-hue-0 pure-hue fallback that produced the observed yellow; and
   `TemplatePaletteShift.shiftOneDrawObj` throws `IllegalStateException` on
   a null page lookup so the per-object catch leaves that DrawObj unchanged.

## Cause of the bug

The Ostwald triangle's valid positions are exactly `{W >= 0, B >= 0,
W+B <= 11}`; the gray-scale column (column 12, fillOrder 67-78) is the
hypotenuse itself — every gray position satisfies W+B == 11.

`groupDragShiftChecksOK` checked the four axis bounds separately
(highest/lowest W and B against 0-11). A drag with `shiftW + shiftB > 0`
kept every gray's W and B in range while pushing `W+B` past 11 — off the
triangle — so the group check passed. `shiftOneDrawObj` then called
`MonotriPage.getColorByWseriesBseries(newW, newB)`;
`calcFillOrderNumFromWseriesBseries` matched no column and fell through to
`-1`, `getColorByFillOrder(-1)` returned null, and
`DrawObj.setColor(null)` silently defaulted to the pure hue of code
hue 0 — user-facing hue 1, column 1, step 1, pure yellow. The drag
"partially succeeded": the handle DrawObj landed correctly while the gray
went yellow.

The same gap could hide interior DrawObjs: axis extremes can pass while a
middle object's W+B sum exceeds 11.

## Modified classes

- **`com.csurf.templatecore.model.SelectionGroup`** — new
  `getHighestWseriesPlusBseries()`: returns the maximum
  `(whiteSeriesNum + blackSeriesNum)` across all positions in the group,
  parallel to the existing four extremes getters.
- **`com.csurf.templatecore.controller.TemplatePaletteShift`** —
  `groupDragShiftChecksOK` gains check 5: rejects when
  `max(W+B) + shiftW + shiftB > 11`. Because the shift is uniform, the
  group's max sum bounds every object's landing position, making this
  equivalent to the per-object constraint. `shiftOneDrawObj` gains a null
  guard on the `getColorByWseriesBseries` result that throws
  `IllegalStateException` naming the W/B pair, hue page, and DrawObj.
- **`com.csurf.templatecore.model.DrawObj`** — `setColor` on null logs
  `logger.severe` and throws `IllegalArgumentException` naming the
  DrawObj; the silent `MonotriBook.getPureHueColorByCodeHueNum(0)`
  fallback and its DEBUG printlns are removed.

## New classes

- **`pkgVariationModule.GroupDragShiftChecksTest`** (test) — 7 JUnit 5
  tests against `groupDragShiftChecksOK` and `DrawObj.setColor`; see below.

## Flow of execution

1. `MouseListenerDotDrag.mouseReleased` computes the W/B deltas between the
   drag start and end dots and builds `new ShiftSpecify(shiftW, shiftB)`.
2. `PaletteOperationHub.shiftSelectedForDragShift` wraps the selected
   DrawObjs in a `SelectionGroup` and delegates to
   `TemplatePaletteShift.recolorByDragShift`.
3. `recolorByDragShift` calls `groupDragShiftChecksOK`. If any of the five
   checks fails — including the new W+B <= 11 check — it reports
   `onTransformError` and returns with every DrawObj untouched.
4. On success, `shiftOneDrawObj` resolves each DrawObj's shifted W/B pair
   on its own hue's `MonotriPage` and calls `setColor`. A null lookup (now
   unreachable in normal flow, kept as defense-in-depth) throws, is caught
   by the per-object try/catch, is logged SEVERE, and that DrawObj keeps
   its color — no silent default anywhere.

## Regression-test logic

- **`rejectsShiftThroughGrayAxisHypotenuse`** — the reported bug verbatim:
  gray at fillOrder 70 `(W,B) = (3,8)` plus a drag-handle at `(0,0)`,
  shift `(+4,+2)` must now return false (was true before the fix).
- **`allowsShiftAlongGrayAxis`** — `(+1,-1)` keeps W+B == 11; still legal.
- **`allowsGrayToChromaticDrag`** — gray dragged into the triangle interior
  (W+B < 11) is allowed, per confirmed semantics.
- **`acceptsLandingExactlyOnHypotenuse`** — W+B == 11 is the boundary, not
  beyond it.
- **`rejectsInteriorObjectEvenWhenAxisExtremesPass`** — secondary gap: all
  four axis checks pass while an interior object's W+B sum crosses 11.
- **`rejectsNegativeShiftOutOfTriangle`** — negative W or B stays rejected.
- **`setColorNullThrowsAndLeavesColorUnchanged`** — the hardening:
  `setColor(null)` throws `IllegalArgumentException` and `fillColorOstdot`
  is unchanged.

All 7 tests pass: `Tests run: 7, Failures: 0, Errors: 0`.
