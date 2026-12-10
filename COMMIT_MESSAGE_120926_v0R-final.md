# COMMIT_MESSAGE_version 0R (120926): Cook-species encapsulation design — all Cluster-3 questions resolved (design only, no engine changes)

Design direction (unchanged from 0R-prelim1):
- Species variation is encapsulated as cook variation: each species cook
  defines its own inputs and produces all 12 ArtisticGoalSpec recipe rows at
  cook time inside a VariationCycleSpec; the driver only sequences, supplies,
  and verifies — variations are never created at driver time.
- Two input bags, distinguished by consumer and moment (not by data):
  CookSpeciesInputs = role-keyed, read-only bag of materialized dialog-time
  objects consumed only by the species cook ("desk"); Inputs (D2, generalized)
  = named read-only reference objects stratgs read at row run time ("pantry").
- BroadCategorySpec stays pure: identities/values only; materialized objects
  ride CookSpeciesInputs.
- Species declare their cook-input contracts on the VariationGoal enum
  constant; required row-run input members are declared on VariationCycleSpec
  and verified by the driver.
- One shared role vocabulary serves both bags; SmartPicContext is the
  materializer/supplier of cook inputs (D-CTX-4).

Planned classes (not yet coded):
- InputRole — enum in varyengine.model, shared role vocabulary (BASE,
  TEMPLATE_PALETTE, TEMPLATE_PALETTE_A/_B, RELATION_MATRIX, ...).
- VariationGoal enum — constants carry externalId + declared cook-input role
  sets.
- VariationGoalCook — interface: cook(BroadCategorySpec, CookSpeciesInputs).
- VariationCycleSpec — {CycleKind kind, 12 rows, Set<InputRole>
  requiredInputs, Map<InputRole, ReferenceColoring> producedColorings};
  CycleKind enum (BOOTSTRAP_THEN_FREEZE, INDEPENDENT, INDEPENDENT_FREEZE).
- CookSpeciesInputs — role-keyed read-only bag, typed getters.
- Catalog (EnumMap<VariationGoal, Entry>) + cook dispatcher performing the
  boundary coherence check before cook() runs.
- Role-keyed Inputs + single execute(rowSpec, Inputs) + reference-coloring
  contract with a Template-palette adapter.
- ParamKind INPUTS_MEMBER + StratgSpec accessor; stratg 031's new required
  param FREEZE_REFERENCE names which Inputs member the freeze reads.
- PaletteArray — ordered read-only composite member for Explore palette
  arrays (needed by the first array-producing species).
- Dialog-time analyzer classes for FrozenShapesCookTuneUp
  (HuepatternAnalyzer, AnchorPatternLevel, HuePattern).

Open-question resolutions (D-COOK-10..15; Cluster 3 complete):
- O6 -> D-COOK-10: RELATION_MATRIX is a required TuneUp cook-input role;
  the role set covers the whole dialog->cook path including the
  HuepatternAnalyzer (reads RelationMatrix by design intent); bag member =
  the RelationMatrix in effect at dialog end.
- O4 -> D-COOK-11: new ParamKind INPUTS_MEMBER names a member of the
  per-cycle Inputs bag; bound value = InputRole enum constant (one kind
  serves requiredInputs, producedColorings keys, CookSpeciesInputs keys, and
  param values); scalar, required on FREEZE_SHAPES; driver checks resolution
  at pantry-stock time. Answers baseline Q4 (general role-name kind over
  fixed-per-stratg).
- O5 -> D-COOK-12: the HuepatternAnalyzer delivers the (AGAbstractPattern,
  AG1 hueNum) pair; the pair rides BroadCategorySpec; the cook derives the
  dialog AGHuePattern via the shared rotation helper and binds the same pair
  into all 12 rows' 594 specs — "best-fit" and "dialog" AGHuePattern are one
  derivation, equal by construction.
- O7 -> D-COOK-13: enum InputRole in com.csurf.variationmodule
  .varyengine.model beside Inputs/ParamKind/StratgParam.
- O1 -> D-COOK-14: producedColorings = Map<InputRole, ReferenceColoring> —
  role-keyed, by value, first-class (by value forced: manufactured colorings
  are the one fill source the driver cannot re-derive).
- O3 -> D-COOK-15: palette arrays ride as one list-typed member — a
  PaletteArray composite implementing the umbrella member interface;
  convention rule: distinguished-purpose members get separate roles,
  homogeneous ordered collections get one list member.

Remaining deferred items (not gates):
- Reference-coloring interface name; per-member-type names for input
  color-schematics; PALETTE_ARRAY role name; InputRole externalId /
  member-kind metadata.
- Future development (out of scope): Spread/spreadLocation mechanism for
  anchorPatterns and its ripple consequences.

Files added/updated:
- COMMIT_MESSAGE_120926_v0R-final.md (new — this file)
- 120926_v0R_SWE_Cook_species_Encapsulation_Analysis.md (D-COOK-10..15
  recorded; all open questions resolved)
- 120926_v0R_SWE_Cook_species_Implementation_Plan.md (gates resolved; type
  inventory updated: InputRole, INPUTS_MEMBER, FREEZE_REFERENCE,
  PaletteArray)
