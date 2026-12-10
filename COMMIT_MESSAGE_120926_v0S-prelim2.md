# COMMIT_MESSAGE_0S-prelim2 (120926): FrozenShapesCookTuneUp species — palette-based INDEPENDENT_FREEZE cycle + boundary Template loading (Phase 5 partial)

The second species is live end to end: FrozenShapesCookTuneUp runs the
full new machinery — dialog spec → desk bag → dispatcher →
INDEPENDENT_FREEZE cycle spec → boundary Template load → driver
verification → engine FREEZE_REFERENCE resolution — with frozen
drawObjs keeping Template-palette colors in all 12 rows including the
congruity row. 146/146 tests green.

New functionality (Phase 5, partial):
- FrozenShapesCookTuneUp (varyengine.cooks): the palette-based,
  no-bootstrap species — all 12 rows carry 031 with
  FREEZE_REFERENCE=TEMPLATE_PALETTE (row 1 is the congruity row and
  freezes like every other); hues come from the 594 pair
  (ABSTRACT_PATTERN + FIRST_ANCHOR_HUE) the dialog-time analyzer
  produces, not a named 555 anchorPattern; requiredInputs =
  {TEMPLATE_PALETTE}; own RecipeRow table. Interim dialogSpec factories
  build the completed dialog spec (594 pair + 031 frozen choice +
  TEMPLATE_PALETTE identity + variationGoalId); registered in
  CookSpeciesRegistry.
- BroadCategorySpec.inputIdentities (Map<InputRole,String>): the
  spec-identity half of fill rule 1 ("spec identity → fresh file
  load") — the dialog binds which Template each role loads from;
  carried through copyForCooking/equals/hashCode.
- BoundaryInputsLoader (varyengine.controller): resolves each bound
  identity via a fresh TemplateStorage.loadTemplate →
  TemplateReferenceColoring (role → load-kind switch until InputRole
  member-kind metadata lands, D-COOK-13). The funnel stocks the pantry
  from it before driver.run — the loaded member is authoritative at
  cycle start.
- Desk check exercised: TuneUp declares RELATION_MATRIX a required cook
  input (D-COOK-10); the dispatcher fails before cook() when the bag
  lacks it.
- TuneUpCycleTest: verifies frozen drawObjs reinstate Template-palette
  colors in every row (hue+fill-order comparison) and the desk-check
  failure.

Flow of execution (TuneUp):
  dialog → BroadCategorySpec(variationGoalId=TUNEUP, 594 pair, 031
  frozen, inputIdentities{TEMPLATE_PALETTE=name}) → CookSpeciesInputs
  (RELATION_MATRIX) → CookDispatcher (required⊆bag, bag⊆declared,
  category↔family) → FrozenShapesCookTuneUp.cook →
  VariationCycleSpec(INDEPENDENT_FREEZE) → BoundaryInputsLoader (fresh
  Template → TEMPLATE_PALETTE member) → VariationDriver (verifyFillable
  /verifyParamReads/verifyRowCoherence, no BASE needed) → engine
  resolveState (FREEZE_REFERENCE → pantry member) → stratgs.

NOT COMPLETE: Phase 5 remaining — HopskotchPalettesCook (needs a new
per-drawObj A/B palette-selection stratg), the produced-colorings
Explore species (gated on PaletteArray, D-COOK-15), and the dialog-time
analyzer classes (HuepatternAnalyzer/AnchorPatternLevel/HuePattern —
analysis internals out of scope). Phase 6: dialogs + SmartPicContext.
