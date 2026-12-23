COMMIT_MESSAGE_0T (122326): anchored-spread AGHuePattern implementation — Spread/AnchoredSpread value types + circularDifferenceTo, four-Spread AGHuePattern with synthetic factories, spreadLocation authoring seam end-to-end, stratg 595 ASSIGN_ANCHORED_SPREAD_HUES + spread-aware 555, Phase-5 ctx artifact slot retaining the anchorPattern in effect on VariationResult — final commit for v0T

# Design direction

Implements the full `122226` design analysis / `122326` plan (Phases 0–5):

- **Anchorless Spread owns the geometry**: `Spread` stores only the two
  real-valued extents (extentCCW, extentCW) and does all math with the anchor
  passed per call — `hueNumAt(anchor, location)`, `contains`, strict
  `locationOf`, `scaledBy`, `atAnchor`. Circular arithmetic stays in
  `HueNumGUI` (new `circularDifferenceTo`, signed offset in (-18, +18],
  antipode +18). `AnchoredSpread` is the thin immutable placed view,
  paralleling `AGAbstractPattern.rotateTo`. Invariant:
  `roundHalfAway(CCW) + roundHalfAway(CW) <= 35`.
- **AGHuePattern carries four immutable Spreads** (one per AG). The existing
  catalog ctor delegates with `Spread.ZERO`s — the regression invariant:
  zero extents + `spreadLocation 0.0` reproduce prior behavior exactly.
  `synthetic(...)` factories create row-local uncataloged instances named
  `NN-NN-NN-NN-syntNN`; an optional `ROW_TAG` param supplies NN.
- **spreadLocation is authored on ShapeColorPrefs** (-1..1, NaN = "not
  authored"; the 3-arg ctor produces NaN, distinct from authored 0.0). It
  propagates `SmartPicFactory` (positional + UUID paths) -> `RelationMatrix`
  serialization (NaN <-> absent) -> `RelationMatrixDraft`. `RMatrixFacts`
  gains `spreadLocation(shape)` (default `0.0`); `SmartPicRMatrixFacts`
  delegates. Stratgs normalize NaN -> `0.0` at read time.
- **Data flow = Approach B**: a cycle-shared `AnchorHueSet` plus a per-row
  four-Spread list bind on the new `StratgType` `ASSIGN_ANCHORED_SPREAD_HUES`
  (595, `Phase.HUE`; params `ANCHOR_HUE_SET`, `SPREAD_SET`, `ROW_TAG`; new
  `ParamKind`s; `List<Spread>` stored via `List.copyOf` for bound-value
  immutability). 555 joins the same `hueNumAt(ag, location)` mapping on its
  cataloged instance.
- **Phase-5 retention via the ctx artifact slot** (the plan's recommended
  channel): the row's anchor-assign stratg (555/594/595) records the
  `AGHuePattern` in effect on the `StratgContext`; the engine collects it
  into `VariationResult.agHuePatternInEffect`. An empty answer means "no
  anchorPattern in effect" — distinct from "not recorded". A second record
  on one context throws (a row binds one anchor-assign stratg). Records on
  a nested inner context die with the inner call.

# Classes involved

New: `Spread`, `AnchoredSpread`, `AnchoredSpreadHueAssigner` (595).

Modified: `HueNumGUI` (`circularDifferenceTo`); `AGHuePattern` (four-Spread
storage, compat ctor, `synthetic` factories, `spreadForAG` /
`anchoredSpreadForAG` / `hueNumAt(ag, location)`); `ShapeColorPrefs`
(`spreadLocation` + NaN-as-unauthored validation); `RMatrixFacts` +
`SmartPicRMatrixFacts`; `SmartPicFactory`, `RelationMatrix`,
`RelationMatrixDraft` (propagation); `ParamKind`, `StratgParam`, `StratgSpec`
(typed `AnchorHueSet` / `List<Spread>` bind/get); `StratgType`,
`StratgResolver`; `AssignAnchorHuesStratg` (555 join);
`SyntheticAGHuePatternAssigner` (594 records a zero-Spread synthetic);
`StratgContext` + `BasicStratgContext` (artifact slot);
`ColorChangeEngine` (collect); `VariationRunState.materialize` overload;
`VariationResult` (`agHuePatternInEffect` member, in equals/hashCode).

New tests: `HueNumGUITest`, `SpreadTest`, `AnchoredSpreadTest`,
`AGHuePatternTest`, `ShapeColorPrefsTest`, `SpreadLocationPropagationTest`,
`AnchoredSpreadHueAssignerTest`, `AGHuePatternRetentionTest`.

# Flow of execution

Row run (595): spec binds the cycle-shared `ANCHOR_HUE_SET` + per-row
`SPREAD_SET` (+ optional `ROW_TAG`) -> `AnchoredSpreadHueAssigner.execute`
builds `AGHuePattern.synthetic(set, spreads, rowTag)` -> records it on the
ctx artifact slot -> per drawObj: skip undecided AG -> normalize NaN
`spreadLocation` -> `pattern.hueNumAt(ag, location)` -> `state.setHue` ->
255/256 palette. Absent `SPREAD_SET` -> four `Spread.ZERO`s -> anchor hues
(594 parity).

Row run (555): cataloged `AGHuePattern` -> record -> same join, identical
hues under zero extents. Row run (594): rotate the `AGAbstractPattern` to
`FIRST_ANCHOR_HUE` -> records a zero-Spread synthetic.

Retention: after the stratg loop the engine reads
`ctx.producedAgHuePattern()` and passes it into
`VariationRunState.materialize(spec, pattern)` -> `VariationResult`.

# Documents

- `COMMIT_MESSAGE_122326_v0T.md`: this commit message.
- The design analysis and implementation plan docs were committed in
  `COMMIT_MESSAGE_0T-prelim3`.

# Verified

`mvn test` — 224 tests run, 0 failures, 0 errors, 0 skipped (includes the 8
new test classes covering: circularDifferenceTo direction/wrap/antipode,
Spread validation/mapping/round-trips, AGHuePattern synthetic naming and
spread accessors, spreadLocation propagation end-to-end, stratg 595
metadata/join/NaN/ROW_TAG/undecided-AG behavior, and Phase-5 retention
including the explicit "none in effect" and second-record rejection).
