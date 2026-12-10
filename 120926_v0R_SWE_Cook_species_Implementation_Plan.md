# Cook Species Encapsulation: Implementation Plan

**File:** `120926_v0R_SWE_Cook_species_Implementation_Plan.md`
**Date:** December 9, 2026
**Status:** Plan agreed in discussion; no code written yet.
**Companion documents:**
- `120926_v0R_SWE_Cook_species_Encapsulation_Analysis.md` (the full analysis
  record this plan is grounded in — vocabulary, taxonomy, rejected
  alternatives, decisions)
- `120326_v0M_SONNET_VariationGoal_Design_v1baseline.md` (the design baseline;
  this plan implements it — it does not supersede it)
- `120626_v0M_SWE_Reify_SmartPicContext_Analysis_prelim1.md` (SmartPicContext;
  D-CTX-4 = materializer of cook inputs)

---

## 1. Purpose

Implementation plan for encapsulating **cook variation**: each species cook
defines its own inputs, produces all 12 `ArtisticGoalSpec` recipe rows at cook
time inside a `VariationCycleSpec`, and the driver only sequences, supplies,
and verifies — never creates variations. This plan sequences the work so that
every phase lands testable and the riskiest member (`producedColorings`) is
validated last.

## 2. Settled foundations (decisions this plan implements)

From the analysis doc's decision table:

- Cook signature: `cook(BroadCategorySpec, CookSpeciesInputs)` — one uniform
  signature for all species.
- `BroadCategorySpec` = identities/values only (serializable spec-data);
  `CookSpeciesInputs` = role-keyed, read-only bag of materialized objects.
- One shared role vocabulary for `CookSpeciesInputs` members and `Inputs`
  members (same source can legitimately play both roles).
- Species' declared cook-input role set (required ∪ optional) lives on the
  `VariationGoal` **enum constant**.
- `VariationCycleSpec` = `{CycleKind kind, List<ArtisticGoalSpec> rows,
  Set<InputRole> requiredInputs, Map<InputRole, ReferenceColoring>
  producedColorings}`.
- Driver fill rules: spec identity → fresh file load; `producedColorings` →
  fold from the cycle spec; bootstrap base → restock after row 1.
- Cook-boundary coherence check is a real check owned by the cook dispatcher.
- SmartPicContext is the materializer of cook inputs (D-CTX-4); an interim
  materializer may fill `CookSpeciesInputs` until it lands.

## 3. Terminology used in this plan

`CookSpeciesInputs` (desk bag), row-run inputs / `Inputs` members (pantry),
"input color-schematic" (umbrella for member types), "row recipe ingredient"
(bound params + row-run inputs + RMatrixFacts), bound params, `RMatrixFacts`
(the word "facts" alone is prohibited), anchorPattern, hue pattern, drawObj id,
SmartPic usage session.

---

## 4. Phases, dependency-ordered

### Phase 0 — Shared vocabulary

**Work:**
- Role vocabulary type (working name `InputRole`; final name/location decided
  at write time — open question O7). Shared by `CookSpeciesInputs` and
  `Inputs`.
- `VariationGoal` enum — initially one constant for the existing species;
  constants carry `requiredCookSpeciesInputs` ∪ `optionalCookSpeciesInputs`
  from day one, plus `externalId` for serialization (`BroadCategoryType`
  precedent).

**Depends on:** nothing.
**Blocks:** every interface signature below.
**Exit:** compiles; a species cannot be declared without a role set.

### Phase 1 — Engine-side `Inputs` generalization (baseline D2)

**Work:**
- Role-keyed `Inputs` bag replacing `Optional<VariationResult> base()`.
- Single engine entry point `execute(rowSpec, Inputs)` replacing the two
  `ColorChangeEngine.execute` overloads.
- Reference-coloring contract (interface name deferred — D2's "reference
  coloring" stays for now); `VariationResult` and a Template-palette adapter
  implement it.
- `VariationRunState` construction from "reference given" (D2).

**Depends on:** Phase 0 (role vocabulary).
**Parallel-safe with:** Phase 2.
**Test:** authored `Inputs` fixtures + stub colorings; existing golden
fixtures must still pass through the generalized path.

### Phase 2 — Contract layer

**Work:**
- `VariationCycleSpec` — four members as decided.
- `CycleKind` enum — `BOOTSTRAP_THEN_FREEZE`, `INDEPENDENT`,
  `INDEPENDENT_FREEZE`.
- `VariationGoalCook` interface — two-arg signature.
- `variationGoalId` field on `BroadCategorySpec` (decided to exist, not
  coded).
- Catalog: `EnumMap<VariationGoal, Entry>`; minimum entry
  `{variationGoalId, displayName, familyId, cook}` (baseline C6).

**Depends on:** Phase 0.

### Phase 3 — `CookSpeciesInputs` + cook dispatcher

**Work:**
- `CookSpeciesInputs` type: role-keyed, read-only, typed getters.
- Cook dispatcher (the layer between dialog and cook):
  1. Resolve `variationGoalId` → cook via catalog.
  2. Boundary coherence check — every declared required role present in the
     bag; spec identity ↔ bag object coherence where checkable; spec is for
     this species/family. Fail loudly, before `cook()` runs.
  3. Invoke `cook(spec, inputs)`.
- Entry point: `runCleanCycle` becomes the funnel for
  `(BroadCategorySpec, CookSpeciesInputs, RMatrixFacts)` — the bag enters at
  the boundary and **terminates at the dispatcher**; it never crosses into the
  engine. (Exact signature pinned at write time.)
- Interim materializer: controller/helper fills `CookSpeciesInputs` until
  `SmartPicContext` lands (D-CTX-4).

**Depends on:** Phases 0, 2.

### Phase 4 — Driver fill + verification

**Work:**
- Driver reads `kind`, `requiredInputs`, `producedColorings` from the cycle
  spec.
- Build `Inputs` by the three rules:
  - spec identity → **fresh file load** at driver time (authoritative saved
    Template palette; not the dialog-fresh object);
  - `producedColorings` → folded from the cycle spec;
  - bootstrap base → restocked after row 1 runs.
- Verify: every declared member fillable; every param-named read resolves
  against the stocked bag; rows coherent with `kind` (existing verify work).
- Failure behavior: loud, at dispatch/stock time — never mid-cycle.

**Depends on:** Phases 1 (Inputs mechanics), 2 (cycle-spec members).

### Phase 5 — Species under the new machinery, in validation order

1. **Rename existing cook** → `FrozenShapesCookQuadraticVariety`; register in
   catalog. Exercises: dispatcher, boundary check, `BOOTSTRAP_THEN_FREEZE`,
   bootstrap-base restock.
2. **`FrozenShapesCookTuneUp`** — exercises spec identities, `TEMPLATE_PALETTE`
   member, `INDEPENDENT_FREEZE`, dialog-time analyzer classes
   (`HuepatternAnalyzer`, `AnchorPatternLevel`, `HuePattern` — new code).
   All gates resolved: O4 = `INPUTS_MEMBER` param kind, bound value = role
   enum constant (031 binds `FREEZE_REFERENCE`); O5 = analyzer delivers the
   `(AGAbstractPattern, AG1 hueNum)` pair on the spec, cook derives the
   dialog AGHuePattern; O6 = `RELATION_MATRIX` required (bag member =
   RelationMatrix in effect at dialog end).
3. **Two-palette species** (`HopskotchPalettesCook`) — exercises multiple
   row-run input members.
4. **Produced-colorings Explore species** — validates `producedColorings`
   (the designed-but-unexercised fourth member). **Gate:** O3 (palette array
   representation). Do not ship Explore machinery on theory alone.

**Depends on:** Phases 0–4; each species needs its dialog slice (Phase 6).

### Phase 6 — Dialog/UI + SmartPicContext (parallel workstream)

**Work:**
- Species chooser menu item ("Choose VariationGoal for 12 variations" in
  `CreateSmartPicFrame`), species dialogs, goal-picker surfacing the declared
  role set ("this species needs: saved Template + frozen set + ...").
- `SmartPicContext` implementation absorbing the materializer role
  (replaces the Phase 3 interim materializer).

**Depends on:** Phase 0 vocabulary (dialog is role-driven); otherwise
decoupled — the variation pipeline must not block on it.

---

## 5. Type/signature inventory

**New types:**
- `InputRole` — enum in `varyengine.model`, shared role vocabulary
  (`BASE`, `TEMPLATE_PALETTE`, `TEMPLATE_PALETTE_A`/`_B`,
  `RELATION_MATRIX`, …).
- `VariationGoal` — enum, constants carry declared cook-input role sets +
  `externalId`.
- `VariationGoalCook` — interface, `cook(spec, cookSpeciesInputs)`.
- `VariationCycleSpec` — `{kind, rows, requiredInputs, producedColorings}`.
- `CycleKind` — three constants.
- `CookSpeciesInputs` — role-keyed read-only bag, typed getters.
- Catalog + entry (`EnumMap<VariationGoal, Entry>`).
- Cook dispatcher (boundary check + invocation).
- Reference-coloring contract (name deferred) + Template-palette adapter.
- `PaletteArray` — ordered read-only composite member for Explore palette
  arrays (implements the umbrella member interface; needed by the first
  array-producing species, not before).
- Analyzer classes for TuneUp (dialog time; analysis internals out of scope
  here).

**Modified types:**
- `Inputs` — role-keyed members (not just `base`).
- `ColorChangeEngine` — single `execute(rowSpec, Inputs)`; delete the two
  overloads.
- `VariationDriver` — kind dispatch, fill rules, verification.
- `VariationPaletteExtractor.runCleanCycle` — single entry path with the bag.
- `BroadCategorySpec` — `variationGoalId`; identities/values only.
- `ParamKind` — new `INPUTS_MEMBER` constant; bound value = role enum.
- `FREEZE_SHAPES` (031) — declares the new required param
  `FREEZE_REFERENCE` (`INPUTS_MEMBER` kind); existing cooks must bind it.
- Species cook classes (renamed/new).

## 6. Testing strategy per seam

- **Vocabulary/enum:** compile-time completeness is the test.
- **`Inputs` generalization:** authored fixtures + stub colorings;
  `AuthoredRMatrixFactsTable` golden fixtures must pass unchanged through the
  generalized path.
- **Dispatcher:** authored `CookSpeciesInputs` bags (complete, missing-role,
  incoherent identity↔object) → assert loud failures.
- **Cook:** hand-built spec + bag → assert emitted rows, declared kind,
  `requiredInputs`, `producedColorings`.
- **Driver:** each `CycleKind` verified against conforming and non-conforming
  row sets.
- **Species:** golden rows per species (the TuneUp row table when authored).

## 7. Gates and deferred items

- **O1 — RESOLVED:** `producedColorings` = `Map<InputRole,
  ReferenceColoring>` — role-keyed, by value, first-class; scalar-vs-list
  value shape deferred to O3.
- **O3 — RESOLVED:** palette arrays ride as one list-typed member —
  `PaletteArray` composite (ordered, read-only) implementing the umbrella
  member interface; convention rule: distinguished-purpose members →
  separate roles, homogeneous ordered collections → one list member.
- **O4 — RESOLVED:** `INPUTS_MEMBER` param kind; bound value = role enum
  constant; required on `FREEZE_SHAPES`; driver checks resolution at
  pantry-stock time.
- **O5 — RESOLVED:** analyzer delivers the pair on the spec; cook derives
  the dialog AGHuePattern via the rotation helper.
- **O6 — RESOLVED:** `RelationMatrix` IS a required TuneUp cook-input role
  (analyzer reads it by design intent; member = RelationMatrix in effect at
  dialog end).
- **O7 — RESOLVED:** `enum InputRole` in `varyengine.model`.
- Reference-coloring interface name — deferred (vocabulary decision only).
- Per-member-type names for input color-schematics — deferred.

## 8. Risks and out-of-scope

- **`producedColorings` unvalidated until Phase 5 step 4** — by design; the
  member ships only when a real species needs it.
- **`SmartPicContext` timing** — pipeline works with interim materializer;
  context is the eventual owner but not a blocker.
- **Analyzer internals** (huePattern analysis, best-fit selection) — out of
  scope for this plan; the plan only fixes where their outputs ride.
- **Row recipes per species** — authored per species; the plan fixes the
  machinery, not the recipes.
