# COMMIT_MESSAGE_0S-prelim1 (120926): Cook-species variation pipeline — Phases 0–4 implemented (implementation in progress)

The 0R design is now executing code: the cook-species encapsulation is
wired end to end from dialog spec through dispatcher, cook, declared
cycle contract, driver, and engine — with the existing FrozenShapes
recipe running through the full new path as the first registered species.
144/144 tests green.

New functionality:
- Shared role vocabulary: InputRole enum (BASE, TEMPLATE_PALETTE,
  TEMPLATE_PALETTE_A/_B, RELATION_MATRIX) keys three distinct things —
  the cook-time desk bag, the row-run pantry, and INPUTS_MEMBER param
  values.
- Reference-coloring contract: ReferenceColoring (ag/hue/ostDot per
  drawObj id); VariationResult implements it; TemplateReferenceColoring
  adapts a saved Template's palette (ag/hue undefined by contract).
- Generalized Inputs: the row-run pantry is a role-keyed, immutable bag
  (has/member/coloring/base/roles/withMember; noBase/withBase/of) —
  replaces Optional<VariationResult> base().
- Contract layer: VariationCycleSpec{kind, rows, requiredInputs,
  producedColorings} enforces exactly 12 rows and produced⊆required;
  CycleKind (BOOTSTRAP_THEN_FREEZE, INDEPENDENT, INDEPENDENT_FREEZE);
  VariationGoal enum carries externalId + required/optional cook-input
  role sets per species (Option C); VariationGoalCook is the 2-arg cook
  contract; BroadCategorySpec carries variationGoalId;
  VariationGoalCatalog is the EnumMap registry + Entry record.
- Dispatch + funnel: CookDispatcher resolves variationGoalId → cook and
  performs the real boundary check (required⊆bag, bag⊆declared,
  category↔family) before cook() runs; runCleanCycle is the single
  funnel (BroadCategorySpec, CookSpeciesInputs, RMatrixFacts) — the desk
  bag terminates at the dispatcher.
- Driver fill + verification: pantry = boundary loads + producedColorings
  folded + BASE restocked after row 1; verifyFillable, verifyParamReads
  (every bound INPUTS_MEMBER param resolves at stock time — D-COOK-11),
  verifyRowCoherence per kind — all loud at stock time, never mid-cycle.
- StratgParam.FREEZE_REFERENCE (ParamKind.INPUTS_MEMBER) is required on
  FREEZE_SHAPES; the engine resolves each row's freeze reference from
  its own 031 spec — the run state's base is now a ReferenceColoring,
  not necessarily the bootstrap result.
- Species machinery: new varyengine.cooks package —
  FrozenShapesCookQuadraticVariety (the renamed legacy recipe,
  BOOTSTRAP_THEN_FREEZE, requiredInputs={BASE}) + CookSpeciesRegistry
  (the single registration site) + InterimCookInputsFactory (fills the
  desk bag until SmartPicContext lands, D-CTX-4).

Flow of execution:
  dialog → BroadCategorySpec (variationGoalId + bound params, identities
  only) → CookSpeciesInputs (materialized objects, the desk) →
  CookDispatcher (catalog resolve + boundary check) → species cook →
  VariationCycleSpec → VariationDriver (stock pantry, verify, sequence
  rows, restock BASE) → ColorChangeEngine.execute(spec, facts, inputs)
  → resolveState (031 FREEZE_REFERENCE → pantry member →
  VariationRunState.withBase) → stratgs → materialize →
  extract12VariationPalettes.

Modified classes: StratgParam, StratgType, ParamKind, StratgSpec,
BroadCategorySpec, Inputs, VariationResult, VariationRunState,
ColorChangeEngine, VariationDriver, VariationPaletteExtractor,
FrozenShapesCategory (binds FREEZE_REFERENCE=BASE on freeze rows),
SmartPicTopUIController (migrated to the funnel); tests EngineTest,
ExtractorTest, NestedExecutionTest, SmartPicCycleTest, SpecStackTest.

NOT COMPLETE: implementation is at Phase 4 of the plan. Remaining —
Phase 5 species (FrozenShapesCookTuneUp with TEMPLATE_PALETTE member,
INDEPENDENT_FREEZE, dialog-time analyzer classes HuepatternAnalyzer/
AnchorPatternLevel/HuePattern, congruity row; HopskotchPalettesCook;
produced-colorings Explore species gated on PaletteArray) and Phase 6
dialogs + SmartPicContext (replaces the interim materializer).
