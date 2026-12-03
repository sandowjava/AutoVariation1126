# COMMIT_MESSAGE_0M-prelim2 (120326): Stratg 594 (synthetic AG hues) implemented; CycleKind decision D5; new spec-roles-and-flow guide

Second preliminary commit for the "VariationGoal" feature (version 0M). It
implements the last piece of decision D1, the **594 stratg**, and adds a long
walk-through document for the spec classes and the proposed species
architecture. It also records decision **D5** (ownership and shape of
`CycleKind`). Still no species cook, dialog or `CycleKind` code: those remain
designed only.

## Feature goals (succinct)

- A **VariationGoal species** is chosen by the user and produces the 12 row
  recipes. Families: FrozenShapes (031 freezes a set) and AGPattern (the
  anchorPattern varies per row).
- Rows can synthesize their four AG hues from a **recipe bound by value**
  (an abstract anchorPattern plus the AG1 hue), with no catalog name. That is
  what 594 does.
- A cycle's behavior is a **declared contract**, not sniffed from recipe
  contents (D5, proposed `CycleKind`).
- A Template palette reaches every row through a role-keyed read-only `Inputs`
  (D2, proposed).

## New classes

- **`SyntheticAGHuePatternAssigner`** (`varyengine.model.stratgs`), stratg
  **594**, HUE phase. Rotates the bound `AGAbstractPattern` to the bound AG1
  hue (user-facing 1-36, range-checked in `execute`) through `HueNumGUI`, and
  writes each decided-AG drawObj's hue. Skips undecided AGs, like 555.
- **`SyntheticAGHuePatternAssignerTest`** (`pkgVariationModule`): spec params,
  by-value binding, resolver registration, hue mapping, wraparound, skipped
  undecided AGs, range failures, equivalence with 555 for a named set.

(`AGAbstractPattern` and its test were committed in 0M-prelim1.)

## Significant changes to existing classes

- **`ParamKind`**: new `AG_ABSTRACT_PATTERN` (an immutable pattern bound by
  value).
- **`StratgParam`**: new `ABSTRACT_PATTERN` and `FIRST_ANCHOR_HUE` (INT,
  documented as user-facing 1-36).
- **`StratgSpec`**: new `bind(StratgParam, AGAbstractPattern)` overload and
  `getAbstractPatternParam(...)`, with the same fail-fast checks as the
  other binders.
- **`StratgType`**: new `ASSIGN_SYNTHETIC_AG_HUES(594, "594", Phase.HUE)`,
  both params required. It executes before 555; a row binds one, never both.
- **`StratgResolver`**: registers the 594 executable.

No change to `ColorChangeEngine`, `VariationDriver`, the specs or the context
classes. That was the point of the schema-driven design (Chapter 7 of the new
guide).

## Proposed classes (designed, not coded)

- `CycleKind` (enum that carries its own contract data) with three kinds:
  `BOOTSTRAP_THEN_FREEZE`, `INDEPENDENT`, and the new `INDEPENDENT_FREEZE`
  (no bootstrap row, a freeze on all 12 rows).
- `VariationCycleSpec` (the cook's output: 12 `ArtisticGoalSpec`s plus a
  `CycleKind`).
- `VariationGoal` enum / `variationGoalId`, the species catalog,
  `VariationGoalCook` and a thin per-family abstract base.
- Role-keyed read-only `Inputs` (D2), a read-only reference-coloring
  interface, a Template-palette adapter, and a freeze reference role param on
  031 (D3).
- Dialog-time analysis for `FrozenShapesCookTuneUp`: `HuepatternAnalyzer`,
  `AnchorPatternLevel`, `HuePattern`.

## Flow of execution (new design)

1. **Dialog time:** the user picks a species, a Template, a frozen set and a
   color direction; analysis (TuneUp only) delivers the pair
   `(AGAbstractPattern, AG1 hueNum)`. Dialog time ends. Result: a
   `BroadCategorySpec` carrying a `variationGoalId`.
2. **Cook time:** the species' `VariationGoalCook` builds 12
   `ArtisticGoalSpec`s, binds the pair into each row's 594 `StratgSpec`
   (partly from the cook's recipe table), and declares the `CycleKind`.
3. **Driver time:** `VariationDriver` verifies the rows against the declared
   kind (replacing today's content-sniffing), builds the role-keyed `Inputs`
   (Template palette and/or bootstrap base), and runs the rows.
4. **Row run time:** `ColorChangeEngine` runs stratgs in descending id order:
   921/920 (AGs), 594 or 555 (hues), 255 (ostDots), 031 (freeze, last).
   594 rotates the pattern to the AG1 hue and sets hues through
   `RunState.setHue`.
5. **Result:** `VariationResult` keeps the `ArtisticGoalSpec`, so the row's
   recipe stays recoverable.

## New documents

- `120326_v0M_SONNET_VariationGoal_Spec_roles_and_flow.md` (new): a guide for
  an intermediate Java programmer. Covers roles of the spec classes, binding
  and schemas from first principles, the 594 worked example, `RunState` /
  `Proposal` / `VariationResult`, the proposed classes, 15 design patterns used,
  pitfalls, a status appendix and a glossary. Every claim is tagged
  `[CODE]`, `[DECIDED]` or `[PROPOSED]`.
- `COMMIT_MESSAGE_120326_v0M-prelim2.md` (new): this file.

## Revised documents

- `113026_v0M_SONNET_Run-time_AnchorPattern_Analysis_prelim1.md`: revision 7;
  new Section 17.8 (decision **D5**: three `CycleKind`s, species-level choice,
  enum owns its contract data, rejected owners, orientation table); the three
  "owner of `CycleKind` undecided" statements updated; species taxonomy
  recorded as postponed.
- `112926_v0M_SWE-2_VariationGoal_feature_architecture_prelim1.md`: the AGPattern
  example anchorPattern changed from `(1,18,15,21)` to `(1,19,16,22)` and its
  row variants to match (hue arithmetic only).

The 112926 design document is intentionally unchanged and kept as a
historical record; a new design document will supersede it.

## Verification

`mvn -q test` passes (exit code 0), including
`SyntheticAGHuePatternAssignerTest`.
