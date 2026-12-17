# spreadLocation — conceptual design decisions (running record)

Status: conceptual discussion only. No code changes. Decisions below were confirmed by the user.
Not covered here: serialization, AGHuePattern identity/naming, UI, and the VariationGoal species themselves
(only the Spread-related notes in decisions 18 and 28).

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
  `AnchorPatternPrelim` (legacy, huepattern package).
- **graphic intelligence / color intelligence**: color intelligence is a branch of graphic intelligence (graphic
  intelligence includes it). `ShapeColorPrefs` will later also hold forms of graphic intelligence that are NOT
  color intelligence (spatial relations between DrawObjs, viewer-interpretation relations, graphical prominence
  attributes, foreground/background). Today `valueTarget` (lightness/darkness) counts as both graphic and color
  intelligence, and the AG assignment is an implicit form of graphic intelligence.
- **target / preference**: the targets in `ShapeColorPrefs` are `valueTarget` and `spreadLocation`; the
  preferences are `agPrefs`. `defaultAG` is the baseline AG assignment.
- **hue-variance mechanism**: a mechanism through which stored intelligence is applied to vary hues. The
  anchorPattern mechanism (`AGHuePattern`, with AG selection driven by `agPrefs` and `defaultAG`) is the
  foremost one. The Spread mechanism (Spreads held by `AGHuePattern`, `spreadLocation` held by
  `ShapeColorPrefs`) is a subsidiary or secondary one: an extension and a refinement of the `AGHuePattern`
  mechanism.

## Class roles
- New immutable `Spread` class, probably in package `variationmodule` (model). `SpreadPrelim` (huepattern)
  is conceptual reference only and will NOT be modified.
- `AGHuePattern` will hold four `Spread`s. "A specified state for the Spread for each anchor" is modeled
  as a new immutable instance.
- `ShapeColorPrefs` gets a `spreadLocation` member (real-valued).
- `RelationMatrix` remains the collection of the color and graphic intelligence of the SmartDrawObjs in a SmartPic.
- SmartPic is viewed as a facade adding color/graphic intelligence to a Template.
  The RelationMatrix holds a collection of color intelligence and graphic intelligence as represented by the
  `ShapeColorPrefs` member for each DrawObj. Additional graphic intelligence will be added to `ShapeColorPrefs`
  in future development. The collection of color intelligence and graphic intelligence is represented by
  targets and preferences in `ShapeColorPrefs` for each DrawObj. The targets and preferences allow
  intelligence to be applied to various "hue-variance" mechanisms that are in effect (such as the Spread
  mechanism which works with the `spreadLocation` target). The `AGHuePattern` represents color intelligence at
  the conceptual level of "hue harmony". The `AGHuePattern` represents the foremost "hue-variance" mechanism and
  the Spread mechanism is a subsidiary or secondary "hue-variance" mechanism, an extension and a refinement of
  the `AGHuePattern` mechanism. The Spread mechanism straddles two classes: the Spreads belong to the
  `AGHuePattern`, and `spreadLocation` belongs to `ShapeColorPrefs` (the RelationMatrix). The join is: Spread +
  `spreadLocation` give the hueNum (see "Location -> hueNum rule").
  The `valueTarget` (lightness/darkness) in `ShapeColorPrefs` allows intelligence and variability to be applied
  to the selection of a particular color within a specified hue. The `agPrefs` preferences in `ShapeColorPrefs`
  allow intelligence and variability to be applied to selection of an AnchorGroup under controlled conditions;
  they contribute to the anchorPattern hue-variance mechanism, because the AG selected determines which anchor
  hue applies (`defaultAG` is the baseline AG, which stratgs may override, decision 7).
  The variation engine creates palette variations by applying controlled variations in the parameters of the
  color intelligence and graphic intelligence mechanisms, using the appropriate user-selected VariationGoal
  species. The parameters that vary are the mechanisms' own (anchor hues, Spread extents / enlarge-shrink factor,
  AG decisions, and value choices based on `valueTarget`). The stored `ShapeColorPrefs` values in the
  RelationMatrix are fixed during a run (decision 6; the engine sees them through the read-only `RMatrixFacts`
  contract). Not all VariationGoal species use the combination of the RelationMatrix and `AGHuePattern`
  mechanisms, but the combination is one of the most important methods of creating palette variations. For this
  reason, a container class for this combination is under consideration (for future development in connection
  with the functionality of a persistent SmartPic "snapshot"). Conceptually, the two mechanisms are very closely
  linked.
- Working state: a mutable working state (separate from the immutable `Spread`/`AGHuePattern`) holds, per AG,
  `(anchorHue, CCW extent, CW extent)` and the per-drawObj AG assignment. It may be partial or invalid
  while the user edits. Finalization validates it and produces the immutable results.
- Container class (deferred; all further discussion belongs to the SmartPic snapshot discussion): it would
  hold the RelationMatrix plus the anchorPattern used in the recipe that produced a particular palette
  variation; later possibly linked to the 12 Template variations.

## Decisions
1. Spread limits are arbitrary and NOT symmetrical (each side has its own extent).
2. Spread representation uses relative extents (design requirement), not absolute hues.
3. `Spread` uses `HueNumGUI.circularAddOrSubtract` for circular arithmetic and enforces its invariants:
   anchor inside the limits; extents valid; wrap-around across 36 -> 1 works.
4. Zero extent on both sides = today's behavior (every location maps to the anchorHue). Confirmed as the
   compatibility mechanism.
5. Spread limits are used to calculate an int hueNum for each SmartDrawObj (design requirement).
6. spreadLocation is fixed per shape in the RelationMatrix. Variation comes from changing the anchor pattern
   (`AGHuePattern`: spread widths, anchors). This fits the facts-only contract. "Fixed" applies during a
   variation run (the engine never changes it); it may still be edited at authoring time (see 13).
7. A shape moved to a different AG by a stratg keeps its spreadLocation (-0.8 in AG1 -> -0.8 of AG2's
   spread). It is a design requirement that stratgs can decide an AG different from defaultAG (e.g. 921).
8. Invariant: `round(CW extent) + round(CCW extent) <= 35`. This guarantees the inverse mapping
   (hueNum -> location) is single-valued. Enforced by `Spread`. Supersedes the earlier "18+18 is legal".
9. Authoring time: spreadLocation is relative to the anchor pattern the user finalizes in the
   "AG-APattern UI" use case. It is DERIVED at finalization from (Template hue, the drawObj's single
   assigned AG, that AG's finalized Spread). This is the inverse mapping (hueNum -> location): let k be the
   signed integer offset of the Template hue from the anchorHue (positive = CW, negative = CCW, circular
   arithmetic) and e the real-valued extent on that side. Then `location = clamp(k / e, -1, 1)`, and k = 0 gives
   location 0 (see decision 23). The Template hue must lie inside the Spread (decision 10). The opposite
   direction (location -> hueNum) multiplies: `k = roundHalfAway(location * e)` (see "Location -> hueNum rule").
   Example: CW extent 4, location 0.25 -> offset 1.0 -> k = 1; conversely k = 1 gives 1 / 4 = 0.25.
10. Finalization requires: every drawObj assigned to exactly one AG, four fully defined Spreads, and each
    AG's Spread containing the hue of each of its members. Spreads of different AGs may overlap, and
    anchors/Spreads may be identical. Overlap is allowed and expected.
11. The user may assign a drawObj to more than one AG only as a temporary state. This is not a hard
    requirement and is confined to the working state. The final `defaultAG` is a single value.
12. Moving an anchorHue in the working state moves its limits with it (extents preserved), as a unit. This
    is a design requirement. A later scenario may allow moving only the anchor inside the Spread.
13. At authoring time, spreadLocation may be edited after derivation (details deferred to the UI discussion).
    During a variation run it is fixed (see 6). The stored value is authoritative. So the RelationMatrix holds
    intent, which may differ from the Template's own hues.
14. (withdrawn) Originally: "The saved `RelationMatrix` records the reference anchor pattern it was derived
    against." Withdrawn on 12/16 for these reasons:
    - It was a persistence and containment claim, which belongs to the container and SmartPic snapshot
      discussion. That discussion is deferred and, apart from one conceptual statement, closed.
    - At run time a location is interpreted against the Spread in effect, and the recipe that produced a palette
      variation supplies that anchor pattern, not an authoring-time "reference" one. Decisions 6, 7 and 13
      already make the stored value authoritative.
    - The authoring-time fact (locations are derived relative to the finalized anchor pattern) is already
      recorded in decision 9.
15. Storage type: `spreadLocation` is a `double` at the storage level (`ShapeColorPrefs`, `DraftRow`, `ShapeRow`
    DTO, JSON), for serialization consistency with the other real-valued members.
16. Shrinking a Spread to zero extent is allowed.
17. The default enlarge/shrink method is "proportional": both limits (CW and CCW extents) are multiplied by the
    same "enlarge/shrink factor". The anchorHue does not move. Examples (CW, CCW in hueSteps):
    (2, 2) x 1.5 -> (3, 3); (2, 2) x 0.5 -> (1, 1); (2, 2) x 0.25 -> (0.5, 0.5);
    (2, 3) x 0.4 -> (0.8, 1.2); (2, 3) x 0.15 -> (0.3, 0.45).
18. The enlarge/shrink factor will be used by VariationGoal species that work with Spread and `spreadLocation`
    to create the 12 variations. It is NOT the only mechanism those species will use.
19. Future UI: the user will adjust the CW and CCW limits independently. Deferred with the UI development.
20. Stopping at the sum limit (decision 3 invariant) during enlargement: detailed discussion deferred.
21. Scaled extents stay real-valued; rounding happens only at the final offset (confirmed 12/16).
22. Rounding is half away from zero with a tolerance of about 1e-9 for floating-point ties (confirmed).
23. Inverse mapping: `locationOf(h) = clamp(k / e, -1, 1)`, with `k = 0` mapping to location 0 (confirmed).
24. Enlarge/shrink factor domain: finite and >= 0. Factor 0 gives exact zero extents. Factor < 0 (and NaN or
    infinite) is rejected. The upper bound stays with the deferred sum-limit discussion (confirmed).
25. "Effective zero" approach: a side whose extent is below 0.5 (including exactly 0) has integer reach 0 and
    collapses to the anchorHue. A Spread with both extents below 0.5 stays valid and is "collapsed". A Spread with
    one zero (or sub-0.5) extent and one larger extent also stays valid, and only the small side collapses
    (confirmed).
26. Proportional scaling leaves the anchorHue fixed and scales only the two extents (confirmed).
27. Reversibility of Spread scaling is a DESIGN REQUIREMENT, because the UI gives the user interactive control
    over a continuous range of Spread variation with live recoloring (see the rationale below).
28. Noted, out of scope here: "effective zero" is a necessary conceptual attribute of the results of the 12
    variations, although VariationGoal species that use Spreads are unlikely to use it fully. The design intent
    for the future development for the SmartPic snapshot is that any of the 12 variations (12 Template instances)
    can be selected by the user and used as the basis for a new SmartPic instance for further interactive work,
    which requires the inclusion of the RelationMatrix and the anchorPattern that are in the provenance of the
    selected Template instance; the effective zero approach preserves the proper color intelligence of the
    anchorPattern that was in effect for the creation of the selected Template instance. The larger discussion
    of the SmartPic snapshot will address the full context and associated questions for this design intent. The
    VariationGoal species that use Spreads are involved in this discussion, but the center of this discussion is
    the SmartPic snapshot functionality.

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
5. Not in the minimal plan: UI, working-state classes, container class, serialization of `spreadLocation`,
   automated AG assignment, enlarge/shrink, editing of locations.

Proposed defaults (to be confirmed or vetoed next session):
- `locationOf` throws `IllegalArgumentException` for a hue outside the Spread; callers check `contains` first.
- `hueNumAt` rejects a location outside [-1, 1] instead of clamping.
- `Spread` enforces only the sum cap and extent >= 0, so one side may reach 35 (18 per side stays an assumption).
- anchorHue range is 1-36, matching `AnchorHueSet`.

## Editor and persistence impact (analysis only, no code changed)
Assessment of making `spreadLocation` editable in `RelationMatrixEditorFrame` / `RelationMatrixEditorController`.
Not yet read: the `ShapeRow` DTO definition, the JSON mapper configuration, and the round-trip tests.
Conclusion: the edit interaction is small, but the feature is not confined to the two editor classes. The editor
edits a `RelationMatrixDraft` (`DraftRow`), not `ShapeColorPrefs`, so a new `ShapeColorPrefs` member alone is
neither saved nor loaded.

### Data path
```
JSON row -> ShapeRow -> ShapeColorPrefs (both SmartPicFactory load paths)
         -> DraftRow -> table cell -> DraftRow
         -> draft.toDocument -> ShapeRow -> JSON
```

### Editor classes (small)
- Frame: add a `COL_SPREAD` constant, grow `COLS`, add a column name, a `getValueAt` branch and an editable cell.
  The existing numeric renderer already covers columns from `COL_VALUE` onward.
- Controller: `cellEdited` dispatches on literal column numbers (3 = Value Target, 4 = Default AG,
  `column - 4` = AG preference index), and the frame's constants are private. Append the new column AFTER the
  four AG preference columns; inserting it earlier silently breaks the `column - 4` arithmetic. Optionally
  share the column constants between frame and controller.
- Add a branch accepting only [-1, 1], reusing the existing error-message and `markDirty()` flow. Write the check
  as `!(v >= -1 && v <= 1)`: `Double.parseDouble` accepts "NaN", and the existing Value Target and AG preference
  checks (`v < 0 || v > 1`) let NaN through (pre-existing quirk, not part of this work).

### Changes beyond the two editor classes
1. `ShapeRow` DTO (in `SmartPicFactory`): add `spreadLocation`. If it is a primitive `double` filled by Jackson,
   an absent field becomes 0.0, so existing v1 and v2 files load unchanged (matches the zero-extent / current
   behavior default).
2. `ShapeColorPrefs`: add the member and accessor. Keep the current 3-argument constructor as an overload
   delegating with 0.0, so existing callers and tests do not change.
3. `SmartPicFactory`: pass the value in BOTH `createSmartPicByPosition` and `createSmartPicByUuid`; add a finite
   and [-1, 1] check in `validate`.
4. `RelationMatrixDraft.DraftRow`: add field, accessor and setter; copy it in the row-from-document constructor
   and in `toDocument`.
5. `RelationMatrix.toDocument`: copy `prefs.spreadLocation()` into the row.
6. Tests: extend the existing round-trip coverage (save, reload, edit, save) and add validation cases.

Format compatibility: make the field optional and do not bump `formatVersion`. To verify: whether the mapper
rejects unknown properties (builds without the field could not read new files). Open choice: always write the
field (re-saved files gain `spreadLocation: 0.0`) or omit it when 0.0.

### Semantic points the editor does not solve
- **No preview.** The editor can only type a number. Showing which hue a location produces needs the reference
  anchor pattern (decision 14), which this editor does not have. At most it could show the recorded reference as
  read-only; that field belongs to the deferred persistence discussion.
- **Rebinding moves values with the row.** A location derived for one drawObj stays on its row when the row is
  rebound to a different drawObj, as the other prefs do. For a value derived from a specific shape's hue this is
  more fragile. "Bind by Position" behaves the same. A status warning is probably enough initially.
- **No derivation in the editor.** Computing locations from a finalized anchor pattern and AG assignment belongs
  to the "AG-APattern UI" finalization step. The editor only edits the stored value.
- **The engine is a separate step.** `RMatrixFacts` has no `spreadLocation` accessor yet (plan step 4). Editing
  the value has no effect on variation until the engine join exists.
- **Containment is automatic.** Any stored location in [-1, 1] lies inside the Spread by construction, so the
  editor needs no hue-containment check. Whether an AG's Spread suits the shape's intended hue is a
  graphic-intelligence judgment the editor cannot make.

### Effort
Editor classes: small and mechanical. The real decisions are the missing-field default, the range / NaN policy
and the format version. Settle them in the same step as the `ShapeColorPrefs` change so model, file format and
editor stay consistent.

## Proportional enlarge/shrink and rounding (CONFIRMED 12/16; rationale for decisions 21-28)

### Why reversibility is a requirement (decision 27)
The UI direction is that the user drags a continuous control over Spread variation and watches the recoloring
while doing so. The Spread therefore varies continuously, while the hueNums actually applied to the drawObjs in
the selected AG are rounded. The user must be able to sweep the control down through a collapse and back up and
see the original colors again. That only works if scaling never destroys information. The Spread state
(anchorHue, CCW extent, CW extent) and every shape's `spreadLocation` are never rewritten by scaling. The
hueNum of a shape is a pure function of (Spread, location). The consequences below all follow from protecting
this.

Implementation note (recommendation): to avoid accumulated floating-point drift during interactive dragging, the
UI should keep the base Spread and apply the cumulative factor to it, not scale the already-scaled Spread over
and over. Factor 0 is the only point where scaling loses the extents (0 * anything = 0), so the base Spread must
also be retained to restore them.

### Rounding principle (decision 21)
Scaled extents stay real-valued and are NOT rounded when the factor is applied. Rounding happens only at the
final offset (the existing rule: half away from zero, then one `circularAddOrSubtract(int)` call). Rounding the
extents at scale time would make x0.4 followed by x2.5 fail to restore the original and would erase the
asymmetry between the two sides (see the (2, 3) x 0.4 example). Rounding only the final offset keeps scaling
reversible up to floating-point error.

### Factor domain (decision 24)
The factor must be finite and >= 0. Factor 0 gives exact zero extents (shrinking to zero is allowed, decision 16).
A negative factor has no meaning (it would flip the sign of an extent, and extents are distances, >= 0), so it
is rejected, as are NaN and infinity. The upper bound is tied to the sum limit (round(cw) + round(ccw) <= 35),
whose stopping behavior is deferred (decision 20).

### Anchor fixed (decision 26)
Proportional scaling multiplies only the two extents. The anchorHue does not move, so the hue that all
locations are measured from stays stable while the user adjusts the Spread. Moving an anchorHue (decision 12) is
a separate operation that moves the limits with it.

### Two senses of "zero" and the effective-zero approach (decisions 16, 25)
- Exact zero: an extent is 0.0 (factor 0, or an extent authored as 0). Every location on that side maps to the
  anchorHue. Scaling cannot recover it.
- Effective zero: an extent is non-zero but < 0.5. At location +-1 the offset is < 0.5 and rounds to 0, so every
  location on that side still maps to the anchorHue. Behavior is identical to exact zero, yet the real extent
  survives, so a later enlarge recovers it.

Decision: the effective-zero approach is used. A Spread with an extent below 0.5 is NOT invalid and is NOT
snapped to 0 (snapping would break reversibility, decision 27). It simply has integer reach 0 on that side.
- Both extents below 0.5: the Spread is "collapsed". Every location maps to the anchorHue, as for exact zero.
- One extent zero (or below 0.5) and the other larger, for example CW 0, CCW 3: valid. The small side collapses
  to the anchorHue (locations on that side all give the anchorHue) and the other side works normally. Scaling
  keeps a zero side at zero (0 * f = 0) and scales the other side.
- The effective-zero state is an attribute of the results of the 12 variations (decision 28).

Example (2, 2) x 0.25 -> (0.5, 0.5):
- Offset at location +-1 is exactly 0.5, which rounds half away from zero to 1. So the Spread is NOT effectively
  zero: the adjacent hue is reachable, but only at location exactly +-1. At 0.99 the offset is 0.495 -> 0.
- This is a knife edge: extent 0.5 reaches the neighbor at +-1, extent 0.4999 does not. It follows directly from
  the confirmed tie rule, so it is accepted rather than special-cased.
- Floating-point noise can break ties (for example 0.1 * 15 = 1.5000000000000002 but another path may give
  1.4999999999999998). Decision 22: round half away from zero with a tolerance of about 1e-9, implemented as
  sign * floor(abs + 0.5 + tolerance). Do not use `Math.round`, which rounds negative halves toward positive
  infinity. Without the tolerance, the same mathematical Spread could give different hueNums depending on how
  the extent was computed, which would be visible as flicker during interactive dragging.

Example (2, 3) x 0.4 -> (0.8, 1.2):
- Integer reach at +-1 is round(0.8) = 1 on the CW side and round(1.2) = 1 on the CCW side. The 2:3 asymmetry
  is invisible in the integer reach, but the real extents keep it.
- It still shows in the location ranges that reach the neighbor: CW locations in [0.625, 1] (offset >= 0.5),
  CCW locations in [-1, -0.4167] (offset >= 0.5). Locations between 0 and those thresholds stay on the anchorHue.
- Rounding the extents to 1 and 1 at shrink time would destroy the asymmetry and the reversibility. Hence the
  principle above.

Example (2, 3) x 0.15 -> (0.3, 0.45):
- Both extents are < 0.5, so the Spread is effectively zero: every location maps to the anchorHue, although the
  extents are 0.3 and 0.45, not 0. This is a threshold, not a discrete event.
- The real extents are retained, so enlarging by the reciprocal restores them; a Spread explicitly shrunk to
  exact zero (factor 0) cannot be recovered by scaling because 0 * anything = 0.

### Inverse mapping: the issue and the rule (decision 23)
The forward map (location -> hueNum) is: offset = location * e, where e is the CW extent for location >= 0 and
the CCW extent for location < 0; k = roundHalfAway(offset); hueNum = anchorHue +- k (circular). The inverse
(hueNum -> location) is needed when locations are derived from a finalized anchor pattern and a Template hue
("AG-APattern UI" finalization) and for display. A hue is a member of a Spread side when its integer offset k
satisfies |k| <= R, where R = roundHalfAway(e) is the integer reach of that side.

The issue: the obvious inverse is location = k / e. But R can be LARGER than e. That happens whenever the
fractional part of e is >= 0.5 (e = 2.5 gives R = 3, e = 0.8 gives R = 1, e = 0.5 gives R = 1). For such sides
the farthest member hue (|k| = R) gets k / e > 1:
- e = 2.5, k = 3: 3 / 2.5 = 1.2
- e = 0.5, k = 1: 1 / 0.5 = 2.0
A location above 1 is outside the legal domain [-1, 1] and `hueNumAt` rejects it. So the Spread would claim to
contain a hue for which no legal location exists, and the round trip `hueAt(locationOf(h)) == h` would break.
The same thing happens at the limits for the (0.8, 1.2) result of the x0.4 example (1 / 0.8 = 1.25).

The rule: `locationOf(h) = clamp(k / e, -1, 1)`.
- For |k| < R: k <= R - 1 <= e - 0.5 < e, so k / e < 1 and the forward map gives back exactly k.
- For |k| = R and R <= e: k / e <= 1, no clamping, forward gives k.
- For |k| = R and R > e: clamped to +-1, forward gives round(e) = R. This is the case the clamp exists for.
- Examples: e = 2.5: k = 1 -> 0.4, k = 2 -> 0.8, k = 3 -> clamp(1.2) = 1.0 (offset 2.5 -> 3). e = 0.5:
  k = 1 -> clamp(2.0) = 1.0 (offset 0.5 -> 1).
- Guard for zero and collapsed sides (decision 25): k = 0 always maps to location 0, for every e including
  e = 0, so there is no 0 / 0. For a side with R = 0 (e < 0.5, including 0), any k != 0 on that side is outside
  the Spread, and `locationOf` throws `IllegalArgumentException` (callers check `contains` first). This is why a
  Spread with one zero extent needs no special case beyond the k = 0 guard.
- The forward map is many-to-one (many locations give the same hueNum), so the inverse returns one canonical
  representative: the location whose offset is exactly k (k / e), or 0 for the anchorHue. This does not affect
  reversibility, because scaling never rewrites stored locations.
- Floating-point: k / e * e may differ from k in the last bits. The rounding tolerance (decision 22) absorbs
  this, so the round trip holds.
- Uniqueness: because round(cw) + round(ccw) <= 35 (decision 3 invariant, evaluated on the rounded extents),
  the CW and CCW arcs never overlap on the circle, so a member hue belongs to exactly one side and the inverse
  is unique.

## Open questions
- (Resolved 12/16: rounding principle, tolerance, clamped inverse, factor domain, effective zero, fixed anchor;
  see decisions 21-28.)
- Sum-limit stopping rule during enlargement (deferred, decision 20).
- Independent CW/CCW limit adjustment (deferred with the UI, decision 19).
- Container class for the RelationMatrix and `AGHuePattern` combination (conceptually: the RelationMatrix plus
  the anchorPattern used in the recipe that produced a given palette variation): all further discussion (roles,
  invariants, embed vs reference, relation to `SmartPic`, persistence) is part of the SmartPic snapshot
  discussion, deferred to future development work.
- Deferred: serialization format details (field naming, format version, compatibility), AGHuePattern
  identity/name integrity, UI (including editing spreadLocation, multiple AG assignment, the window and
  controller), automated initial AG assignment (and overlapping Spreads there), species,
  ShapeColorPrefs range validation (-1..1) (see the editor and persistence impact section).
