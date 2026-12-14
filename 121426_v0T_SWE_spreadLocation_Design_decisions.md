# spreadLocation — conceptual design decisions (running record)

Status: conceptual discussion only. No code changes. Decisions below were confirmed by the user.
Not covered here: serialization, AGHuePattern identity/naming, UI, VariationGoal species.

## Terms
- **hueStep**: a real-valued (float/double) measurement; 36.0 hueSteps = the whole hue circle.
  Discussed with integer values for convenience only. Not implemented with ints.
- **anchorHue**: always has a location (a user-facing hueNum 1-36, as given by `AnchorHueSet`), even when
  a discussion does not name it.
- **extent**: the distance in hueSteps from the anchorHue to one spread limit (real-valued).
- **reach**: `round(extent)`, the largest integer hue offset a location can produce on that side.
- **spread limit**: one per side (CW, CCW), defined relative to the anchorHue, using standard circular
  addition/subtraction. Per-side range 0-18 hueSteps is an assumption, not a requirement. The sum
  constraint below IS an invariant.
- **spread operation**: working with a Spread: creating one, or enlarging/shrinking it.
- **spreadLocation**: per-shape value, normalized and anchorHue-relative, -1..1.
  0 = anchorHue, +1 = CW limit, -1 = CCW limit (positive = CW, negative = CCW).
- **Terminology rule — "anchor pattern"**: do NOT use the bare word "pattern" in this discussion unless it
  refers to something unrelated to the anchorPattern concept (the code has many unrelated patterns).
  "anchor pattern" / "anchorPattern" is the preferred generic term. For a specific representation, name the
  class or the concept: `AnchorHueSet` (four anchor hues), `AGHuePattern` (named anchor pattern;
  to hold four `Spread`s), `AGAbstractPattern` (abstract anchor pattern: rotatable offsets, AG1 at 0),
  `AnchorPatternPrelim` (legacy, huepattern package). "Reference anchor pattern" = the anchor pattern a
  matrix's authored values were measured against (if recorded).

## Class roles
- New immutable `Spread` class, probably in package `variationmodule` (model). `SpreadPrelim` (huepattern)
  is conceptual reference only and will NOT be modified.
- `AGHuePattern` will hold four `Spread`s. "A specified state for the Spread for each anchor" is modeled
  as a new immutable instance.
- `ShapeColorPrefs` gets a `spreadLocation` member (real-valued).
- `RelationMatrix` remains the totality of the color intelligence of the SmartDrawObjs in a SmartPic.
- SmartPic is viewed as a facade adding color/graphic intelligence to a Template. The matrix holds relative
  intent; the anchor pattern (`AGHuePattern`) holds absolute geometry; the engine joins them.
- Working state: a mutable working state (separate from the immutable `Spread`/`AGHuePattern`) holds, per AG,
  `(anchorHue, CCW extent, CW extent)` and the per-drawObj AG assignment. It may be partial or invalid
  while the user edits. Finalization validates it and produces the immutable results.
- Container class (candidate, deferred): holds a `RelationMatrix` plus the reference anchor pattern;
  later possibly linked to the 12 Template variations.

## Decisions
1. Spread limits are arbitrary and NOT symmetrical (each side has its own extent).
2. Spread representation uses relative extents (design requirement), not absolute hues.
3. `Spread` uses `HueNumGUI.circularAddOrSubtract` for circular arithmetic and enforces its invariants:
   anchor inside the limits; extents valid; wrap-around across 36 -> 1 works.
4. Zero extent on both sides = today's behavior (every location maps to the anchorHue). Confirmed as the
   compatibility mechanism.
5. Spread limits are used to calculate an int hueNum for each SmartDrawObj (design requirement).
6. spreadLocation is fixed per shape in the matrix. Variation comes from changing the anchor pattern
   (`AGHuePattern`: spread widths, anchors). This fits the facts-only contract. "Fixed" applies during a
   variation run (the engine never changes it); it may still be edited at authoring time (see 13).
7. A shape moved to a different AG by a stratg keeps its spreadLocation (-0.8 in AG1 -> -0.8 of AG2's
   spread). It is a design requirement that stratgs can decide an AG different from defaultAG (e.g. 921).
8. Invariant: `round(CW extent) + round(CCW extent) <= 35`. This guarantees the inverse mapping
   (hueNum -> location) is single-valued. Enforced by `Spread`. Supersedes the earlier "18+18 is legal".
9. Authoring time: spreadLocation is relative to the anchor pattern the user finalizes in the
   "AG-APattern UI" use case. It is DERIVED at finalization from (Template hue, the drawObj's single
   assigned AG, that AG's finalized Spread): signed offset from the anchorHue divided by the extent on that side.
10. Finalization requires: every drawObj assigned to exactly one AG, four fully defined Spreads, and each
    AG's Spread containing the hue of each of its members. Spreads of different AGs may overlap, and
    anchors/Spreads may be identical. Overlap is allowed and expected.
11. The user may assign a drawObj to more than one AG only as a temporary state. This is not a hard
    requirement and is confined to the working state. The final `defaultAG` is a single value.
12. Moving an anchorHue in the working state moves its limits with it (extents preserved), as a unit. This
    is a design requirement. A later scenario may allow moving only the anchor inside the Spread.
13. At authoring time, spreadLocation may be edited after derivation (details deferred to the UI discussion).
    During a variation run it is fixed (see 6). The stored value is authoritative. So the matrix holds
    intent, which may differ from the Template's own hues.
14. The saved `RelationMatrix` records the reference anchor pattern it was derived against (form deferred).

## Location -> hueNum rule (confirmed)
- Extents and locations stay real-valued throughout.
- Only the FINAL offset is rounded to an int. That is the only point where
  `HueNumGUI.circularAddOrSubtract(int)` is called.
- Rounding is symmetric (equal-magnitude locations with equal extents on the two sides give equal-magnitude
  offsets), unlike `PaletteGenerator.calcNewHueBySmarts`, which uses `Math.round`.
  Ties at exactly .5 round half-away-from-zero (confirmed).
- Location +1 / -1 lands on the CW / CCW limit hue, which is the anchorHue +/- round(extent). This is exactly
  the extent for integer extents.
- Positive locations scale by the CW extent, negative by the CCW extent. A side with extent 0 sends every
  location on that side to the anchorHue.
- Inverse mapping (hueNum -> location) is used at finalization and for display. `Spread` should offer both
  directions, and for any hue inside the Spread `hueAt(locationOf(h)) == h`.

## Minimal implementation plan (model layer only, tests first)
Assumes the current shapes of `AGHuePattern`, `ShapeColorPrefs` and the engine call sites. Verify each by
reading the code before implementing.
1. `Spread` (new, immutable, `variationmodule` model): `anchorHue`, `ccwExtent`, `cwExtent` (real-valued).
   - Invariants: anchorHue 1-36; extents finite and >= 0; `round(CW) + round(CCW) <= 35`.
   - `hueNumAt(location)`: scales by the CW or CCW extent, rounds half-away-from-zero, and calls
     `HueNumGUI.circularAddOrSubtract` once.
   - `locationOf(hueNum)` (inverse) and `contains(hueNum)`.
   - Tests: round trip `hueAt(locationOf(h)) == h` over all anchors and integer extents; wrap across 36 -> 1;
     zero extents map everything to the anchorHue; +/-1 lands on `anchor +/- round(extent)`; symmetric
     rounding and the .5 tie; rejection of a sum above 35.
2. `AGHuePattern` holds four `Spread`s. Add a factory building four zero-extent Spreads from an
   `AnchorHueSet` (the compatibility mechanism).
3. `ShapeColorPrefs` gets `spreadLocation` (real-valued, default 0.0).
4. Engine join: where an AG's anchor hue is used today, use `spread(ag).hueNumAt(spreadLocation)`. With
   zero-extent Spreads and location 0 the behavior is identical, so the existing test suite is the regression gate.
   Locate the call sites by code search first.
5. Not in the minimal plan: UI, working-state classes, container class, recording the reference anchor pattern
   in the matrix (decision 14), serialization of `spreadLocation`, automated AG assignment, enlarge/shrink,
   editing of locations.

Proposed defaults (to be confirmed or vetoed next session):
- `locationOf` throws `IllegalArgumentException` for a hue outside the Spread; callers check `contains` first.
- `hueNumAt` rejects a location outside [-1, 1] instead of clamping.
- `Spread` enforces only the sum cap and extent >= 0, so one side may reach 35 (18 per side stays an assumption).
- anchorHue range is 1-36, matching `AnchorHueSet`.

## Open questions
- Spread operations (enlarge/shrink): what is preserved, whether limits change independently, whether
  shrinking to zero is allowed, and stopping at the sum limit. Deferred, to be discussed with the UI.
- Container class holding the `RelationMatrix` and the reference anchor pattern: roles, invariants, embed vs
  reference, relation to `SmartPic`, persistence. Preliminary discussion pending.
- Deferred: serialization, AGHuePattern identity/name integrity, UI (including editing spreadLocation,
  multiple AG assignment, the window and controller), automated initial AG assignment (and overlapping
  Spreads there), species, numeric type of spreadLocation at the storage level,
  ShapeColorPrefs range validation (-1..1).
