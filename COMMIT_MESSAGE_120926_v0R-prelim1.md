# COMMIT_MESSAGE_version 0R-prelim1 (120926): Cook-species encapsulation design — analysis docs + implementation plan (design only, no engine changes)

Design direction:
- Species variation is encapsulated as cook variation: each species cook
  defines its own inputs and produces all 12 ArtisticGoalSpec recipe rows at
  cook time inside a VariationCycleSpec; the driver only sequences, supplies,
  and verifies — variations are never created at driver time.
- Two input bags, distinguished by consumer and moment (not by data):
  CookSpeciesInputs = role-keyed, read-only bag of materialized dialog-time
  objects consumed only by the species cook ("desk"); Inputs (D2, generalized)
  = named read-only reference objects stratgs read at row run time ("pantry").
  A desk object that rows also need requires a second delivery into Inputs.
- BroadCategorySpec stays pure: identities/values only (serializable
  spec-data); materialized objects ride CookSpeciesInputs.
- Species declare their cook-input contracts: required/optional role sets
  live on the VariationGoal enum constant (mirrors StratgType param sets);
  required row-run input members are declared by the cook on
  VariationCycleSpec and verified by the driver (answers baseline Q6).
- One shared role vocabulary serves both bags.
- SmartPicContext is the materializer/supplier of cook inputs (D-CTX-4).

Planned classes (not yet coded):
- InputRole (working name) — shared role vocabulary type.
- VariationGoal enum — constants carry externalId + declared cook-input role
  sets.
- VariationGoalCook — interface: cook(BroadCategorySpec, CookSpeciesInputs).
- VariationCycleSpec — {CycleKind kind, 12 rows, Set requiredInputs,
  Map producedColorings}; CycleKind enum (BOOTSTRAP_THEN_FREEZE, INDEPENDENT,
  INDEPENDENT_FREEZE).
- CookSpeciesInputs — role-keyed read-only bag, typed getters.
- Catalog (EnumMap<VariationGoal, Entry>) + cook dispatcher performing the
  boundary coherence check before cook() runs (real check, not convention).
- Role-keyed Inputs + single execute(rowSpec, Inputs) entry point +
  reference-coloring contract with a Template-palette adapter.
- Driver fill by three rules: spec identity -> fresh file load;
  producedColorings -> folded from cycle spec; bootstrap base -> restocked
  after row 1.
- Dialog-time analyzer classes for FrozenShapesCookTuneUp
  (HuepatternAnalyzer, AnchorPatternLevel, HuePattern).
- Species cooks in validation order: FrozenShapesCookQuadraticVariety
  (rename), FrozenShapesCookTuneUp, HopskotchPalettesCook, an Explore
  produced-colorings species.

Open questions / remaining analysis before implementation:
- O1 producedColorings final shape (role-keyed map by value — recommended).
- O3 palette array representation for Explore species.
- O4 param kind for naming Inputs members on StratgSpecs (baseline Q4
  generalized).
- O5 analyzer-result binding form (name vs decomposed pair).
- O6 whether RelationMatrix is a required cook-input role for TuneUp.
- O7 role type name/location.
- Reference-coloring interface name and per-member-type names for input
  color-schematics — deferred.

Files added/updated:
- 120926_v0R_SWE_Cook_species_Implementation_Plan.md (new)
- 120926_v0R_SWE_Cook_species_Encapsulation_Analysis.md (new)
- 120926_v0M_SWE_CookVariation_and_Inputs_Analysis_prelim1.md (new)
- 120626_v0M_SWE_Reify_SmartPicContext_Analysis_prelim1.md (D-CTX-4 added)
- Minor comment annotations in SmartPic.java / SmartPicFactory.java
- New dev_storage data files (palettes, templates, AGHuePattern)
