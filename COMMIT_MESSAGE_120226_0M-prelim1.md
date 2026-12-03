# COMMIT_MESSAGE_0M-prelim1 (120226): VariationGoal architecture design, run-time anchorPattern analysis, and the new AGAbstractPattern class

Design-heavy commit for the "VariationGoal" feature (version 0M, preliminary 1).
The design documents are the main product: they define how a user-chosen
VariationGoal species produces the 12 palette variations, and they record
decisions D1-D4 about how a run-time anchorPattern reaches the rows. One piece
is implemented: the immutable `AGAbstractPattern` value class, the "rotatable
cookie-cutter" of four anchor-hue positions. The rest (the 594 stratg, the new
`ParamKind`, the analysis classes) is designed but not written yet.

## New functionality being designed

- **VariationGoal species and families.** A species is a hand-built cook that
  turns a `BroadCategorySpec` into 12 rows (each row a list of `StratgSpec`s).
  Two families: **FrozenShapes** (031 freezes a user-chosen set; `BOOTSTRAP_THEN_FREEZE`
  or independent rows) and **AGPattern** (the anchorPattern varies row by row;
  `INDEPENDENT`).
- **FrozenShapesCookTuneUp (new species, sketched).** The Template palette's hue
  pattern is analyzed at dialog time to produce a "best-fit" anchorPattern for
  the user's unfrozen shapes; frozen drawObjs keep the Template palette colors in
  all 12 rows; row 1 is the "congruity row". Rows are independent.
- **Decisions recorded in the analysis document (Section 15-17):**
  - **D1:** the row's `StratgSpec` carries the recipe as an (AGAbstractPattern,
    AG1 hueNum) pair; one new stratg synthesizes the hues at row run time.
  - **D2:** the Template palette reaches every row through a role-keyed,
    read-only `Inputs`.
  - **D3:** the freeze reference role is a param of stratg 031.
  - **D4:** the AG1 hueNum param is **user-facing 1-36** (`FIRST_ANCHOR_HUE` is no
    longer code-facing); `AGAbstractPattern` itself stays code-facing 0-35.

## New and changed classes

**Implemented**

- `AGAbstractPattern` (`varyengine.model`): immutable; four code-facing ints,
  each 0-35, first int always 0 (12 o'clock orientation); duplicates allowed.
  `rotateTo(HueNumGUI firstAnchorHue)` returns an `AnchorHueSet`, using
  `HueNumGUI.circularAddOrSubtract` for all circular arithmetic. `toString` gives
  the two-digit form, e.g. `00-02-04-06`.
- `AGAbstractPatternTest`: validation (range, first entry 0, duplicates),
  rotation including wraparound, `toString`, equality, defensive copy.
- **Rename (reference updates across engine, stratgs, extractor, controller, frame
  and tests):** `Facts` -> `RMatrixFacts`, `SmartPicFacts` ->
  `SmartPicRMatrixFacts`, `AuthoredFactsTable` -> `AuthoredRMatrixFactsTable`.
  Intended as name-only; the full `mvn test` run passes.

**Designed, not yet implemented**

- **594 stratg `SyntheticAGHuePatternAssigner`** (phase HUE): rotates the bound
  AGAbstractPattern to the bound AG1 hue and writes each decided-AG shape's hue,
  like 555 but with a synthesized `AnchorHueSet`. Skips undecided AGs.
- `ParamKind.AG_ABSTRACT_PATTERN` (bound by value), plus the `StratgParam`
  entries and a `StratgSpec.bind` overload.
- Dialog-time analysis classes: `HuepatternAnalyzer`, `AnchorPatternLevel`,
  `HuePattern`.

## Flow of execution

1. **Dialog time (designed):** the user picks a species, a Template, the frozen
   set and a color direction. `HuepatternAnalyzer` (with `AnchorPatternLevel` and
   three `HuePattern` inputs) delivers the best-fit anchorPattern, expressed as
   the (AGAbstractPattern, AG1 hueNum) pair. Dialog time ends here.
2. **Cook time:** the species' cook binds the pair into each row's `StratgSpec`
   inside a `BroadCategorySpec`-driven cycle.
3. **Driver time:** `VariationDriver` supplies the Template palette to `Inputs`
   and runs the 12 rows.
4. **Row run time:** `ColorChangeEngine` runs each row's stratgs in descending
   id order: 921/920 (AGs) -> 594 (hues, designed) or 555 -> 255 (ostDots) ->
   031 (freeze, last). The 594 resolves the AG1 hue with
   `HueNumGUI.getHueNumGUIInstance`, calls `AGAbstractPattern.rotateTo`, and
   sets each hue through `RunState.setHue`.
5. **Result:** `VariationResult` keeps the `ArtisticGoalSpec`, so the pair is
   recoverable from the spec.

## Documents

- `112926_v0M_SWE-2_VariationGoal_architecture_Design_prelim1.md` (new)
- `112926_v0M_SWE-2_VariationGoal_feature_architecture_prelim1.md` (new). Its
  section 6 example is corrected (hue 0 became 1, since `AnchorHueSet` accepts
  only 1-36) and `FIRST_ANCHOR_HUE` is now user-facing 1-36.
- `113026_v0M_SONNET_Run-time_AnchorPattern_Analysis_prelim1.md` (new): revisions
  1-6, Sections 15-17 (decisions D1-D4, FrozenShapesCookTuneUp sketch, taxonomy entry).

## Data

New sample files under `dev_storage/` (aghuepatterns, agprefs, palettes,
templates) for the heroEye 112626 and 112826 patterns.

## Verification

`mvn -q test` passes (exit code 0), including the new `AGAbstractPatternTest`.
