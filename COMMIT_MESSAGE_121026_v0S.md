COMMIT_MESSAGE_0S (121026): FrozenShapes closeSatur species — stratg 256 nearest-saturation ostDot pick + all-rows Template-palette freeze (INDEPENDENT_FREEZE) + "QuadVariety (closeSatur)" menu item — final commit for v0S

# New species

FrozenShapesCookCloseSatur — a Quadratic-lineage FrozenShapes species that
colors each drawObj by the value-range candidate whose **absolute
saturation is closest to the Template palette's** saturation for that
drawObj (stratg 256), and freezes **every** row — including row 1 —
against the Template palette. The cycle is INDEPENDENT_FREEZE: rows are
independent, no bootstrap base is produced or consumed, and frozen
drawObjs keep the Template palette's colors in all 12 rows.

# New classes

- `AssignOstDotsByValueSaturStratg` (stratg 256,
  ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR): mirrors 255's skeleton — skips
  UNDECIDED-hue drawObjs, resolves the Inputs coloring named by the
  SATURATION_REFERENCE role binding, fails loudly naming the drawObj
  id/name + role when the reference lacks a drawObj's ostDot, and
  delegates the pick to MonotriBook.getOstDotByValueSaturTargets.
- `FrozenShapesCookCloseSatur`: the species cook — cooks the shared
  12-row recipe under FrozenShapesCategory.Descriptor.CLOSE_SATUR and
  wraps it in an INDEPENDENT_FREEZE VariationCycleSpec with required
  row-run input {TEMPLATE_PALETTE} and no produced colorings. Provides
  the two interim dialogSpec factories (frozen-set key / explicit
  frozen-shape set), which also bind the Template identity into
  inputIdentities.
- `CloseSaturCycleTest`: end-to-end coverage — Template-palette freeze on
  every row including row 1, and an independent recomputation asserting
  every non-frozen drawObj got the nearest-saturation candidate within
  the value window (first candidate wins ties).

# Modified classes

- `StratgParam`: added SATURATION_REFERENCE (ParamKind.INPUTS_MEMBER).
- `StratgType`: added id 256 — Phase.COLOR, required params
  {VALUE_RANGE, SATURATION_REFERENCE}; 255's inert CONTROL_LEVEL is
  deliberately absent.
- `StratgResolver`: registered 256.
- `MonotriBook`: added getOstDotByValueSaturTargets — same value-range
  candidate window as 255, then argmin |absSaturation − target|, first
  candidate retained on ties; throws on an empty candidate set.
- `FrozenShapesCategory`: the descriptor seam — nested OstDotPickPolicy
  (FIRST_IN_SCAN emits 255 / CLOSEST_SATURATION emits 256), FreezeCoverage
  (TABLE_DRIVEN / ALL_ROWS), and Descriptor constants QUADRATIC and
  CLOSE_SATUR. All pre-existing cook(...) signatures delegate to
  QUADRATIC, so Quadratic's emitted rows are bit-identical; buildRow now
  emits PG4 through the descriptor's pick policy and freeze goals through
  the descriptor's coverage + freeze-reference role. VALUE_RANGE
  extraction keys on the descriptor's stratg type so the 256 row spec
  binds correctly.
- `VariationGoal`: added FROZEN_SHAPES_CLOSE_SATUR (no cook-input roles —
  TEMPLATE_PALETTE is a row-run Inputs member, not a cook input).
- `CookSpeciesRegistry`: registered the species as "FrozenShapes —
  Close-Saturation Variety" in the FrozenShapes family.
- `SmartPicTopUIFrame`: new Actions callback
  createCloseSaturVariations() and the "QuadVariety (closeSatur)" menu
  item in the VariationGoals menu.
- `SmartPicTopUIController`: createVariations() refactored into
  createVariationsFor(goal) — each menu item pins its species so
  consecutive runs are deterministic (the variationGoalId field still
  serves the future species chooser); dialogSpecFor gained the
  CLOSE_SATUR branch, binding the current Template identity as
  TEMPLATE_PALETTE.

# Flow of execution

Menu item → Actions.createCloseSaturVariations() →
createVariationsFor(FROZEN_SHAPES_CLOSE_SATUR) pins the goal → the
shared two-parameter chooser (anchorPattern name + frozenSet/user set)
→ dialogSpecFor → FrozenShapesCookCloseSatur.dialogSpec(pattern, frozen
choice, currentTemplateIdentity) → runCleanCycle → the cook emits 12 row
specs, each carrying PG4/256 with SATURATION_REFERENCE → TEMPLATE_PALETTE
plus a PG1A/031 freeze goal with FREEZE_REFERENCE → TEMPLATE_PALETTE →
per row, the boundary loads the named Template fresh into the Inputs
pantry → stratg 256 picks each decided-hue drawObj's nearest-saturation
candidate → materialize resolves frozen drawObjs to the palette reference
→ 12 VariationResults → extract12VariationPalettes → 12 Templates
displayed in VariationDisplayFrame.

# New documents

- `121026_v0S_SWE_Species_Analysis_ostDot_by_Value_Close-Satur.md`: the
  analysis that designed the species and resolved the row-1 freeze
  conflict (shared RECIPE table vs. closeSatur's all-rows freeze) via the
  three-field recipe Descriptor.
- `121026_v0S_SWE_Species_Design_Plan_ostDot_by_Value_Close-Satur.md`:
  the file-by-file implementation plan with sequencing, test plan, and
  no-change list.
- `COMMIT_MESSAGE_121026_v0S.md`: this commit message.
- dev_storage additions: two new 4-hue Templates
  (heroEye121026TanMauvsDk-4hues-v2groups, heroEye121026allOrngRed-4hues-v1groups),
  their palettes, one AGHuePattern (08-10-06-07-allOrngRed), and one
  authored-AGPrefs file — the test-data lineage used during development.

# Verified

mvn test — 148/148 green, including the two new CloseSaturCycleTest
cases and unchanged Quadratic regression coverage.
