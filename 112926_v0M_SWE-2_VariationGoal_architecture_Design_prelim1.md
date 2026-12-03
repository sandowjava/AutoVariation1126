# VariationGoal Feature — Design Analysis (v0M, design prelim 1)

**Companion to** `112926_v0M_SWE-2_VariationGoal_feature_architecture_prelim1.md`
(feature/user-goal overview). This document is the **complete design
analysis as understood today**: all settled decisions, their rationale, the
verified mechanics of the existing code, and every open question with its
candidate resolutions.

**Status markers:** **[settled]** = agreed design; **[open]** = deferred or
undecided; **[recommendation]** = proposed default pending confirmation.

---

## 1. The feature and the user's goals

"Create 12 Variations" currently runs one built-in recipe over a frozen
drawObj set. The feature makes the artistic goal **user-selectable** and
**extensible**:

- The user picks a **variation goal** from a catalog.
- The dialog asks only the questions that goal requires — the family's
  **input vocabulary**.
- The system produces **12 variations** — a fixed count for every goal and
  family (`VariationConstants.STANDARD_VARIATION_COUNT`; a single named
  constant, never per-cycle data). **Rationale:** palette extraction and
  the 12-slot display grid assume a fixed count — a uniform product
  contract; a named constant removes a magic number and structurally
  prohibits per-family drift (no count field exists on `VariationCycleSpec`
  because there is nothing to vary).

The catalog is the **single extension point**: adding a goal = registering
an entry. The user thinks in **families** defined by their first decision:

- **FrozenShapes** — "freeze some drawObjs, then vary the coloring of the
  unfrozen ones." A species combining freezing with synthesized patterns
  still belongs here: the freeze decision comes first.
- **AGPattern** — "vary the placement of the four anchor hues (AG1–AG4)
  across the variations."

**Family assignment follows the user's mental model, not implementation
similarity.** Two species in different families may share identical internal
mechanics; what separates them is what the user decided first.

---

## 2. Terminology

- **Family** — a contract (`CycleKind`) + a uniform input vocabulary (the
  same `BroadCategorySpec` shape). "Accepts the param" is uniform across
  species; *consumption* is species-defined — and per-row within the recipe.
- **Species** — one user-selectable goal within a family: same inputs and
  contract, its own recipe/direction. (Preferred over "variety" in design
  discussion.)
- **Cook** — the object that transforms a `BroadCategorySpec` into a
  `VariationCycleSpec`. `VariationGoalCook` interface; one abstract base
  per family owns param extraction/validation + shared row builders;
  species are subclasses supplying the recipe table.
- **Recipe / recipe row** — the species's per-row direction; 12 rows per
  cook. Each row specifies the stratgs and bindings for one variation.
- **Naming** — consistent family class-name prefix (`FrozenShapesCook*`,
  `AGPatternCook*`); other name parts are user-facing/arbitrary.
  *Quadratic, Triadic, Complem, Analg* denote **anchorPattern
  hue-distribution types** (art-world standard), **not** recipe mechanics.
- **hueNum** — code-facing hue numbers are **0–35**; rotation wraps mod 36
  (hueNum 36 ≡ 0). `HueNumGUI` is used as a warning-flag convention where
  code-facing vs user-facing hues could be confused — an aid, not a
  universal requirement.
- **Facts** — renamed `RMatrixFacts` (`SmartPicRMatrixFacts`,
  `AuthoredRMatrixFactsTable`, test stub `StubRMatrixFacts`); name-only
  change.

---

## 3. The pipeline — [settled]

```
dialog → BroadCategorySpec → species cook → VariationCycleSpec → VariationDriver → results → palettes
```

1. **Dialog** produces a `BroadCategorySpec`: `categoryType` (family),
   `variationGoalId` (species), and the family's input vocabulary bound as
   params inside member specs. `copyForCooking()` deep-copies for the cook.
2. **Catalog** resolves `variationGoalId → cook` — the single extension
   point (§10).
3. **Cook** extracts and validates params, synthesizes any derived values
   (e.g., named patterns), and emits a `VariationCycleSpec`.
4. **`VariationCycleSpec{CycleKind kind, List<ArtisticGoalSpec> specs}`**
   is the cook's *declared* execution contract.
5. **`VariationDriver`** dispatches on `kind`, executes via
   `ColorChangeEngine`, and verifies coherence (§7.4).
6. **`VariationPaletteExtractor`** projects `VariationResult`s to palettes;
   `runCleanCycle(BroadCategorySpec, RMatrixFacts)` is the entry —
   the current raw-arg overloads and the inline `new FrozenShapesCategory()`
   are removed (§11).

**Rationale for the layering:**

- **Why a spec object instead of raw params** — `BroadCategorySpec` is the
  dialog-to-cook data contract. Raw-arg overloads couple callers to
  family-specific signatures and let callers bypass the catalog seam —
  exactly what `runCleanCycle(agHuePattern, frozenSet)` does today.
- **Why `variationGoalId` rides inside the spec** — the spec is
  self-describing: one object carries both the user's selection and its
  parameters, so resolution needs no side channel. Same metadata-travels-
  with-data principle as the synthetic-name grammar (§6.1) and `CycleKind`.
- **Why `VariationCycleSpec` instead of `List<ArtisticGoalSpec>`** — the
  cycle kind is part of the contract, not derivable from the list. Carrying
  it on the object makes the contract declared by the cook rather than
  inferred by the driver.

### The seam already exists — and is bypassed today — [verified]

Current state for new readers: `FrozenShapesCategory.cook(BroadCategorySpec)`
**already implements** the designed dialog→cook boundary — it validates the
family, extracts the uniform bindings (`AGHUE_PATTERN` ← 555,
`FROZEN_SET`/`FROZEN_SHAPES` ← 031, `VALUE_RANGE` ← 255 with default), and
delegates to typed `cook(...)`. `BroadCategorySpec`'s own javadoc declares
the contract: *"the code-level realization of the user's variation goal —
the completed dialog state. User choices live uniformly inside member
StratgSpecs as bound params; open params are what the cook fills per
recipe-table row."*

But the runtime path bypasses it: `runCleanCycle`'s only overloads take raw
args and inline `new FrozenShapesCategory().cook(agHuePattern, frozenSet)` —
the spec-based cook is dead code on the production path today.

**What this means for the feature:**

- The boundary was **built ahead of its use** — the spec/extraction
  machinery was designed for exactly this feature. The work is
  *reconnecting* the entry path, not inventing a boundary.
- The seam exists at **family-cook** granularity; what's genuinely new is
  the **selection layer above it** — the catalog replacing the hardcoded
  `new FrozenShapesCategory()` with `variationGoalId → cook` resolution.
- **What stays:** the per-family extraction contract becomes the
  family-base-class template (§7.1); the family-type check stays — a cook
  rejecting the wrong family's spec is the last line of defense if catalog
  wiring misfires.

### CycleKind — [settled for the two known families]

| Kind | Contract | Family |
|---|---|---|
| `BOOTSTRAP_THEN_FREEZE` | row 0 executes without a base and omits `FREEZE_SHAPES`; rows 1+ execute against row 0's result and include it | FrozenShapes |
| `INDEPENDENT` | no shared base; each row executes standalone | AGPattern |

The current driver infers this contract by sniffing `FREEZE_SHAPES` in the
specs; under `CycleKind` the contract is *declared* by the cook and
*verified* by the driver. **Rationale:** content-sniffing makes the driver
derive execution semantics from spec contents it doesn't own — it couples
the driver to recipe internals, and a recipe that violates the inferred
rules fails silently (wrong output, no error). Declaration + verification
separates what the cook promises from what the driver assumes: a mislabeled
or malformed cycle fails loudly at dispatch. It also scales — each new
family adds a `CycleKind` case, not a new inference heuristic.

---

## 4. The execution contract — [settled, verified in code]

The fundamental flow is **anchorPattern → hueNum → ostDot**, realized as
three channel writes against `RunState`:

| Stratg | Phase | Channel | Role (verified) |
|---|---|---|---|
| **921** `ASSIGN_AGS` | AG | `AG` | Per-shape AG assignment by pref level (`CONTROL_LEVEL` 1–4 → default/midMax/midMin/min preferred AG). PureCore; `apply(proposal, allShapes, {AG}, REQUIRE_FULL)`. |
| **920** `ALTERNATE_AG_POOLS` | AG | `AG` | Runs 921 twice via nested runner (two immutable `Proposal` pools), writes pool 1 to odd shapes, pool 2 to even. |
| **555** `ASSIGN_ANCHOR_HUES` | HUE | `HUE` | Resolves `AGHUE_PATTERN` (NAMED_KEY) → `AnchorHueSet`; for each shape with a *decided* AG writes `hue = anchorHueForAG(ag)`; skips `UNDECIDED`. Materializes hues **after** placement; does not place. |
| **255** `ASSIGN_OST_DOTS` | COLOR | `COLOR` | Ostwald-dot assignment from decided hues (`CONTROL_LEVEL`, `VALUE_RANGE`). |
| **031** `FREEZE_SHAPES` | OVERRIDE | — | Freezes a drawObj set (`FROZEN_SET` table key **or** `FROZEN_SHAPES` explicit set — exactly one bound). |

**921/920 "put the anchorPattern into place"**: assigning AGs to drawObjs is
what distributes the pattern's four anchors spatially. **555 is
post-placement materialization.** `controlLevel` on 555 is vestigial
(bound for provenance, inert).

`PartialGoalType` slots are phase containers (`PartialGoalSpec.addStratgSpec`
enforces phase confinement — a spec can only live in a matching-phase
partial):

- **PG2 = AG** (9xx), **PG3 = HUE** (555), **PG4 = COLOR** (255),
  **PG1A = OVERRIDE** (031 — the freeze container, *not* a params bucket).

---

## 5. The spec/param mechanism — [settled, verified]

### 5.1 Where params live

`StratgParam` is the named-parameter vocabulary; each constant carries a
`ParamKind`: `CONTROL_LEVEL`, `FIRST_PREF_LEVEL`, `SECOND_PREF_LEVEL`,
`AGHUE_PATTERN`(NAMED_KEY), `FROZEN_SET`(TABLE_KEY), `FROZEN_SHAPES`(SHAPE_SET),
`VALUE_RANGE`(DOUBLE). Kinds: `INT`, `DOUBLE`, `TABLE_KEY` (int index into a
fixed table), `NAMED_KEY` (String canonical name into a named catalog),
`SHAPE_SET`.

**Params bind on `StratgSpec`s, not on partials.** `PartialGoalSpec` holds
an ordered `StratgSpec` list only. `StratgSpec.bind(param, value)` →
`checkDeclared()` **fails fast on any param not in the type's declared set**
(required ∪ optional). `isFullySpecified()` = required ⊆ bound. Typed
getters: `getIntParam`, `getDoubleParam`, `getStringParam`, `getIntSetParam`.

### 5.2 The input spec is a sparse template

A `BroadCategorySpec`'s partials contain only the **param-bearing
`StratgSpec`s the dialog fills in**. Input partials ≠ output partials:

- **Input = vocabulary** — the user's answers, sparse, cook-consumed.
- **Output rows = composition** — complete, executable, cook-generated.

### 5.3 Slot affinity — [settled rule]

An input param rides the `StratgSpec` of the stratg **domain whose work it
parameterizes**:

| Param | Domain | Slot | Partial |
|---|---|---|---|
| pattern determination/placement | AG phase | 9xx/930 | PG2 |
| frozen shapes | OVERRIDE | 031 | PG1A |
| value range | COLOR | 255 | PG4 |
| `AGHUE_PATTERN` | HUE | 555 | PG3 — **output-side runtime binding**, consumed by `AssignAnchorHuesStratg.execute`; not the carrier for pattern-determining vocabulary |

**Rationale for affinity over an arbitrary carrier slot:** (a) the dialog
stays mechanical — it fills the slots of the family's known stratg types
without recipe knowledge; (b) input mirrors output structure — the same
slot types that carry params in the template consume the corresponding
bindings in cooked rows (cf. `AGHUE_PATTERN` on 555); (c) declared-only
binding forces each vocabulary param to be declared on the type whose
domain owns it, keeping `StratgType` schemas self-documenting.

### 5.4 Extraction — [settled, uniform across families]

`FrozenShapesCategory.cook(BroadCategorySpec)` (the template every family
follows): iterate partials → stratgSpecs → dispatch on `getStratgType()` →
read bound params via `isBound`/typed getters → validate → delegate to the
typed `cook(...)`. Fail-fast examples: missing `AGHUE_PATTERN`, the
`FROZEN_SET`/`FROZEN_SHAPES` XOR, and table-key validation
(`AGHuePatterns.get`, `FrozenSets.get`) at cook time.

### 5.5 Adding family vocabulary = new `StratgParam` constants

No spec-schema change: declare the new params on the carrier type's
`StratgType.required ∪ optional` set. (See §8 for the AGPattern carrier.)
**Rationale:** `StratgParam` constants are just vocabulary keys — the
bind/extract/validate machinery is key-agnostic, so adding vocabulary is
data, not schema change, and each new param inherits type-checked binding
and typed getters for free.

---

## 6. `AGAbstractPattern` and synthetic `AGHuePattern`s — [settled concept]

`AGAbstractPattern` is a **rotatable "abstract cookie-cutter"**: four ints,
code-facing hueNums 0–35, canonical "12 o'clock" orientation —
**`shape[0] == 0` is a class-level invariant** (the name grammar depends on
it). Not an abstract base class; not a modified `AGHuePattern`.

```
AGAbstractPattern + concrete AG1 hueNum
    → rotate mod 36 (hueNum wraps; 36 ≡ 0)
    → AnchorHueSet
    → synthetic AGHuePattern (named)
    → bound as AGHUE_PATTERN on a row's 555 spec
```

The combination reduces developer "mental arithmetic": the abstract shape
is the pattern in canonical orientation; the scalar rotation places AG1's
centralHue. Example: offsets `0,18,16,20` rotated so AG1 lands on hueNum 9
→ concrete hues `09,27,25,29`.

### 6.1 Synthetic-name grammar — [settled form]

```
09-27-25-29-abstractPattern-00-18-16-20-rotated-AG1-09
└─ concrete hues (canonical prefix) └─ construction recipe (suffix)
```

Properties: the prefix is the result in existing canonical grammar; the
suffix is a **complete construction recipe** (parseable — name = data =
provenance = potential resolution); deterministic; collision-free (equal
concrete hues from different constructions get distinct suffixes). The
suffix token (`abstractPattern-…`) is a **construction-kind discriminator**:
future synthesis kinds add their own suffix forms under the same grammar —
each kind must be parseable, so delimiter discipline (`-` separated,
fixed-width ints) belongs in the grammar spec, not ad hoc.

**Why synthetic sets bind as names rather than a literal-set param** —
settled decision, recorded: a synthesized `AnchorHueSet` materializes as a
first-class named `AGHuePattern` bound via the existing `AGHUE_PATTERN`
NAMED_KEY. The bound name is the data — cooked specs stay self-contained,
`AGHuePatterns.get()` remains the single resolution point, and neither the
stratg layer nor `StratgParam` needs a new value type or execution change.
This retired the earlier literal-`AnchorHueSet`-param alternative, which
would have added a parallel binding path for no benefit the name doesn't
already provide.

### 6.2 Resolution mechanism — [open]

Two candidates, both keep row-level `AGHUE_PATTERN` binding untouched:

- **Cook-time registration** — `AGHuePatterns` gains a synthetic/session
  source; `registerSynthetic()` per cooked name. Fits the existing
  merged-catalog structure; same inputs → same name → idempotent.
- **Self-resolving decode** — `AGHuePatterns.get(name)` parses the suffix
  and reconstructs deterministically. No registry mutation; serialized
  specs resolve in later sessions. Favored by volume: an AGPattern cook can
  emit **up to 12 distinct synthetic names per run**.

### 6.3 `ParamKind` for `ABSTRACT_PATTERN` — [open; recommendation]

Existing kinds don't express an `AGAbstractPattern`. Candidates:

- **[recommended] `NAMED_KEY` + an `AGAbstractPatterns` catalog** — bind a
  canonical name; spec stays string-serializable and self-describing;
  fail-fast lookup at cook time; mirrors `AGHuePatterns`.
- New `ParamKind` for typed object values — more direct, but opens the kind
  system to objects and complicates spec serialization.

---

## 7. Family/species model — [settled]

### 7.1 Interface shape

```java
interface VariationGoalCook { VariationCycleSpec cook(BroadCategorySpec spec); }
```

One abstract base **per family** owns param extraction/validation + shared
row builders; species subclasses supply the recipe table. **Rationale:**
the split mirrors the semantics — a family owns contract mechanics (all its
species extract and validate the same vocabulary identically), while what
differs between species is recipe direction, kept in the subclass. Species
authors write recipe tables, not plumbing.

**Synthesis mechanics** (rotate → `AnchorHueSet` → synthetic name) live in a
**cross-family helper**, not a family superclass — otherwise the two
families' shared mechanics would distort the mental-model taxonomy
(a FrozenShapes seed-and-derive species and an AGPattern species may share
synthesis code yet belong to different families).

### 7.2 Consumption rule — refined

"Uniform acceptance, species-defined consumption" — each species may use
inputs verbatim, as a seed for derivation, partially, or ignore them.
Refined: **consumption is defined per row within the recipe** (§7.3–7.4).

### 7.3 The AGPattern cook's job — [settled contract]

Using `AGPatternCookComplemVariety`:

- The `BroadCategorySpec`'s params resolve to **one input anchorPattern**
  (a synthetic named `AGHuePattern`).
- The cook emits 12 rows. **Each row's recipe specifies that row's
  *treatment* of the input pattern** — verbatim, modified, or other.
  Example (input `(0,18,15,21)`): row 1 → `(0,18,15,21)`; row 2 →
  `(0,18,17,19)`; row 3 → `(0,18,21,21)`; row 4 → `(0,18,15,15)`;
  row 5 → `(0,18,15,21)` again.
- The row's 555 spec binds **that row's resulting pattern** — not the
  input's. Assuming any row uses the input unchanged is wrong; assuming
  all rows share one pattern is wrong.

### 7.4 Recipe-row treatment expression — [open; recommendation]

- **[recommended] Explicit constructions** — each row carries its own
  `(AGAbstractPattern, AG1 hueNum)` tuple; every concrete set is
  expressible this way; the settled name grammar covers all rows; "verbatim"
  is just the row whose construction equals the input's. Recipe rows stay
  pure data — the first plausible candidate for data-driven recipes.
- **Operations-on-input** — identity/rotate/perturb op kinds; more compact
  if recipes are conceptually variations-of-the-input, but each op kind
  needs its own name-suffix kind.

### 7.5 Driver verification — [settled scope]

Keep, demoted and kind-scoped. The worst cook bug is *wrong colors that run
to completion* — verification is the only thing that catches malformed
specs at the seam. `BOOTSTRAP_THEN_FREEZE`: keep today's freeze-structure
checks (row 0 omits, rows 1+ include) as coherence verification.
`INDEPENDENT`: standard sanity only (non-empty, 12 rows).

---

## 8. The two families — vocabularies and species

### 8.1 FrozenShapes (`BOOTSTRAP_THEN_FREEZE`)

Input vocabulary: `AGHUE_PATTERN` (555 slot), `FROZEN_SET`/`FROZEN_SHAPES`
(031 slot), optional `VALUE_RANGE` (255 slot).

Species sketch:

- `FrozenShapesCookQuadraticVariety` — current behavior, renamed.
- `FrozenShapesCookComplemVariety` / `…Triadic…` / `…Analg…` —
  seed-and-derive: consume only AG1's input hue, synthesize patterns via
  `AGAbstractPattern`.
- Hypothetical `FrozenShapesCookFlipRelated` — accepts `AGHUE_PATTERN` but
  ignores it (uniform acceptance ≠ uniform consumption).
- Even the Quadratic species may apply the input pattern differently across
  its 12 rows.

### 8.2 AGPattern (`INDEPENDENT`)

Input vocabulary rides a **new 930 `StratgType`** (AG phase → PG2 partial),
declaring:

- `ABSTRACT_PATTERN` — the cookie-cutter (ParamKind: §6.3).
- `FIRST_ANCHOR_HUE` — `INT`, 0–35, AG1's placement.
- `ANCHOR_PATTERN_LEVEL` — `DOUBLE`, optional, 1.0–4.0 continuum
  (Analg≈1, Complem≈2, Triad≈3, Quad≈4); per-species semantics parked (§9).

Rows may carry any mix of 921/920 (placement), 555 (hue materialization
with *that row's* named pattern), and an ostDot stratg — varying per recipe.
Initial sketch: two species, e.g. `AGPatternCookAnalgVariety`,
`AGPatternCookQuadVariety` (Complem as the worked example).

**930's runtime role — [open].** Minimal: input-vocabulary carrier only
(params consumed by the cook). Fuller: a real pattern-aware AG-placement
stratg consuming the params at execute time — in which case the binding is
carrier *and* runtime param, consistent with `AGHUE_PATTERN` on 555 today.
Alternative considered: declare the params on existing 921/920 — rejected
as polluting runtime types' schemas with cook-only params.

---

## 9. `AnchorPatternLevel` — [parked]

Concept: a single-dimension Analg→Quad continuum. Has potential flaws; no
need to develop now. **Future implementation model:** each level value
(rounded to 0.1) maps to a representative set of `AGAbstractPattern`s —
e.g., 2.0 ("perfect" complem) → `0,18,0,18`; `0,0,18,18`; `0,18,18,0`;
`0,18,18,18`; `0,0,0,18`; `0,18,0,0`; `0,0,18,0` (different AG2/3/4
arrangements of the same distribution type). Non-perfect patterns get an
arbitrarily-limited representative sampling.

---

## 10. Catalog and `variationGoalId` — [settled]

**Why a single registry** — adding a goal is exactly one registration step:
the goal-picker lists from the catalog, the spec resolves through it, and
cook lookup funnels through it — one source of truth instead of three. It
directly mirrors the two precedents already in the codebase: `AGHuePatterns`
(name → pattern catalog) and `StratgResolver` (type → executable registry).

- **[settled] enum `variationGoalId`** — species are compile-time Java
  classes; an enum mirrors `StratgType`/`BroadCategoryType` precedent
  (external-id string for serialization), gives compile-time safety and
  exhaustiveness, and the catalog becomes `EnumMap<VariationGoal, Entry>` —
  literally `StratgResolver` one level up. A String key buys flexibility
  only for user-authored goals, which can't exist (goals are code); a
  string key could still be introduced alongside later.
- **[settled] entry fields (minimum):** `variationGoalId`, `displayName`
  (goal-picker text), `familyId` (`BroadCategoryType` — selects the
  family-specific params panel *and* lands in
  `BroadCategorySpec.categoryType`), `cook` (instance or factory).
- **[deferred]** param-usage flags (consumed/seed/ignored — for panel
  annotation), `describe()` long text, sort/grouping. Asymmetry argument:
  under-fixing is cheap (one record, add a field); over-fixing leaves dead
  fields. Each deferred field has a known trigger.

---

## 11. `runCleanCycle` transition — [settled]

New signature `runCleanCycle(BroadCategorySpec, RMatrixFacts)` →
`List<VariationResult>`. The raw-arg overloads are **deleted** and
callers/tests migrated (`StratgTest` etc.) — keeping them would re-create
the bypass seam around the catalog/cook boundary. The controller's
FrozenShapes-specific param collection moves behind the goal-picker dialog.

---

## 12. Open questions — consolidated

| # | Question | Status | Candidates / lean |
|---|---|---|---|
| 1 | Synthetic-name resolution | open | cook-time registration vs self-resolving decode — decode favored (12 names/run, serializable specs) |
| 2 | `ParamKind` for `ABSTRACT_PATTERN` | open | NAMED_KEY + `AGAbstractPatterns` catalog (lean) vs new kind |
| 3 | Row-treatment expression | open | explicit `(shape, rotation)` tuples (lean) vs ops-on-input |
| 4 | 930's runtime role | open | carrier-only vs real pattern-aware placement stratg |
| 5 | `AnchorPatternLevel` semantics | parked | level → representative `AGAbstractPattern` set (§9) |
| 6 | Goal-picker UI | open | flat vs family-grouped list; params panel per family |
| 7 | Spreads integration | future | forward-compat only (§13) |
| 8 | Test coverage | discretion | implementation-phase decision |

---

## 13. Forward-compat notes — [recorded, not designed]

- **Spreads / `spreadLocation`.** Each AG's centralHue may get a spread —
  a zone with CW and CCW limits (e.g. ±2 steps: centralHue 20 → spread
  18–22). `ShapeColorPrefs.spreadLocation ∈ [-1.0, +1.0]` positions a
  drawObj's hue inside its AG's spread: −1 = CCW limit, +1 = CW limit, 0 =
  centralHue (**today's behavior is effectively all-zeros**). Future
  550-range stratgs will consume spread vocabulary. The param mechanism
  already has headroom (new `StratgParam`s on the relevant carrier).
- **`HueNumGUI`** — warning-flag convention for code-facing vs user-facing
  hue ambiguity; searchable marker, not a design requirement.
- **Automated species assembly** — deferred; all species hand-built
  (<10 initially; FrozenShapes the biggest family). **Rationale:** each
  species is a design artifact — hand-built recipes are how the design
  space gets explored; automation is premature until recipe-row shapes
  stabilize and a data-driven shape proves out. AGPattern recipe rows as
  `(shape, rotation)` tuples are the first plausible candidate.

---

## 14. Agreed implementation sequencing

1. `VariationCycleSpec` + `CycleKind` + driver dispatch/verification.
2. `variationGoalId` (enum) + catalog; rename existing cook to
   `FrozenShapesCookQuadraticVariety`.
3. `runCleanCycle(BroadCategorySpec, RMatrixFacts)` wiring; delete
   raw-arg overloads; migrate callers/tests.
4. Goal-picker UI.
5. Complem species + `AGAbstractPattern` + synthetic naming.
6. AGPattern family (two species).

**Rationale for the order:** contract types first — everything downstream
depends on them; identity + catalog next — small, mechanical, unblocks the
wiring; wiring third — consumes both; the goal-picker once backend seams
are stable; a second FrozenShapes species (Complem) proves the
extensibility story and builds the `AGAbstractPattern`/synthetic-name
machinery before the AGPattern family — the richest consumer — arrives
last. Each step ships runnable code; none blocks on undecided questions.

---

## 15. Corrections captured during analysis

Recorded so later readers don't re-derive them:

1. Params bind on **`StratgSpec`s**, not on `PartialGoalSpec`s; extraction
   keys on stratg **type**, not on param key alone.
2. `PG1A` is the **OVERRIDE-phase partial** — the freeze container only.
3. `bind()` **fails fast on undeclared params** — new vocabulary must be
   *declared* on its carrier type.
4. **555 does not place the anchorPattern** — 921/920 write `Channel.AG`
   (placement); 555 reads decided AGs and writes `Channel.HUE`.
   Pattern-determining vocabulary rides a 9xx/930 slot.
5. The AGPattern cook binds a **possibly-different synthetic pattern per
   row** — the input anchorPattern is per-row *input*, not the row
   binding; "synthesize names per row" underdetermines this.
