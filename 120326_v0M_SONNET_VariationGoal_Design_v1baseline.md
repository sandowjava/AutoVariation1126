# VariationGoal Feature: Design, v1 baseline

**File:** `120326_v0M_SONNET_VariationGoal_Design_v1baseline.md`
**Date:** December 3, 2026
**Supersedes:** `112926_v0M_SWE-2_VariationGoal_architecture_Design_prelim1.md`
(kept unchanged as a historical record; Appendix A maps every section of it to
what replaced it)
**Companion documents:**
- `112926_v0M_SWE-2_VariationGoal_feature_architecture_prelim1.md` (the user's
  goals; still the goals document)
- `113026_v0M_SONNET_Run-time_AnchorPattern_Analysis_prelim1.md` (the
  discussion record behind decisions D1 to D5)
- `120326_v0M_SONNET_VariationGoal_Spec_roles_and_flow.md` (a novice-level
  guide to the spec classes; this document does not repeat its explanations)

---

## Chapter 0. Front matter

### 0.1 What "v1 baseline" means

This document is the **reference description of the architecture as it is
understood on December 3, 2026**. It replaces the "prelim" label with
"baseline" for one reason: the central structure has been tested against the
code, by implementing stratg 594 and by working through the
`FrozenShapesCookTuneUp` sketch. It is **not** a claim that every question is
closed. Open questions are listed in Chapter 12, and each affects only the
places that cite it.

A baseline is a fixed starting point that later changes are measured against.
When a later discussion changes the design, this document gets a new version or
an addendum, and the change is recorded in the decision log (Chapter 11).

**Stress test pending.** The user intends to walk several outline species
through the four moments on paper to test this baseline. The test may change
parts of it. Its results are deliberately **not** included here; a section for
them (Appendix B) will be added after the walk-throughs. The appendix letters
therefore skip B.

### 0.2 Tags

Every table row, numbered decision and significant statement carries one of
four tags. When no tag is shown, the whole section carries the tag stated at
its head.

| Tag | Meaning |
|---|---|
| **[CODE]** | Exists in the source code and was read there. The evidence index (Appendix C) names where. |
| **[DECIDED]** | Agreed by the user; not necessarily coded yet. The decision log (Chapter 11) gives the date and the alternatives rejected. |
| **[PROPOSED]** | Suggested or sketched, not agreed. May be changed freely. |
| **[OPEN]** | A question that has no agreed answer. Each is in the register (Chapter 12). |

One more mark is used in a few places: **[inferred]** means the assistant's
own reasoning from other facts, not stated by the user or visible in code. An
inferred statement is always also tagged PROPOSED or OPEN.

### 0.3 Vocabulary used throughout

Chapter 2 defines the vocabulary. Three points matter from the start:

- **Four moments.** "When" always means dialog time, cook time, driver time or
  row run time. The unqualified phrases "run-time" and "spec-time" are not
  used.
- **hue numbers.** User-facing hueNums are 1 to 36. Code-facing hueNums are
  0 to 35. The same number can mean different hues in the two conventions
  (code-facing n is user-facing n + 1). Every statement about a hue number
  here says which convention it uses.
- **"Pattern" is never used alone.** It is always "hue pattern", "anchorPattern",
  "AGAbstractPattern", "AGHuePattern" or "design pattern".

### 0.4 Document map

| Chapter | Content |
|---|---|
| 1 | Feature goals |
| 2 | Vocabulary |
| 3 | Architecture overview: the four moments and the layers |
| 4 | Execution contract: engine, channels, phases, stratg order |
| 5 | Spec, param and schema mechanism |
| 6 | Species model: families, species, catalog, cook, `CycleKind` |
| 7 | Inputs and reference data |
| 8 | anchorPattern machinery |
| 9 | Driver and `runCleanCycle` |
| 10 | Species reference |
| 11 | Decision log |
| 12 | Open-questions register |
| 13 | Implementation sequencing and status |
| 14 | Forward compatibility |
| A | Supersession map of the 112926 design document |
| C | Evidence index |

### 0.5 What changed since 112926 (summary)

The details are in Appendix A and the decision log. In short:

1. **The anchorPattern now travels by value.** A row's `StratgSpec` carries an
   `(AGAbstractPattern, AG1 hueNum)` pair, and stratg 594 synthesizes the
   hues. The synthetic-name grammar, the name-resolution question and the
   930 carrier stratg are gone (D1, D4). [CODE for 594]
2. **A family is a grouping that follows the user's mental model, nothing
   more.** It no longer implies a `CycleKind`, an input vocabulary or the use of
   an anchorPattern. The `CycleKind` belongs to the **species** (D5).
3. **`CycleKind` has three kinds, not two,** and each constant carries its own
   contract data (D5).
4. **A third family, Explore, exists** (D6, decided December 3).
5. **The Template palette** reaches every row through a role-keyed read-only
   `Inputs` (D2), and the freeze step names which input it reads (D3).
6. **The feature's species list has grown** and is uneven in definition. A
   species taxonomy document is postponed.

---

## Chapter 1. Feature goals

*Tag: [DECIDED] unless stated. The user's own statement of the goals is in the
feature document; this chapter only restates what the architecture must
deliver.*

### 1.1 The feature in one paragraph

"Create 12 Variations" used to run one built-in recipe over a frozen drawObj
set. The feature makes the artistic goal **user-selectable** and
**extensible**. The user picks a variation goal (a **species**) from a catalog.
The dialog asks only the questions that species needs. The system produces
**12 variations** of the SmartPic's palette.

### 1.2 Requirements the architecture must meet

| # | Requirement | Tag |
|---|---|---|
| R1 | The user selects a species from a catalog; adding a species is **one registration step**. | [DECIDED] |
| R2 | The count is **always 12**: a named constant, `VariationConstants.STANDARD_VARIATION_COUNT`, never per-cycle data. Palette extraction and the 12-slot display grid assume it. | [DECIDED], [CODE] for the constant |
| R3 | A species is a **hand-built** cook. Automated species assembly is deferred (Chapter 14). | [DECIDED] |
| R4 | Different species have different execution shapes (bootstrap row, freeze on some or all rows, independent rows). The shape is **declared** by the cook and **verified** by the driver. | [DECIDED] |
| R5 | A species may need reference colorings besides the bootstrap result, such as one or two saved Template palettes. | [DECIDED] (D2) |
| R6 | Row recipes that use an anchorPattern must be able to express a **different anchorPattern in each row**, as pure data. | [DECIDED] (D1) |
| R7 | The new work must not require the engine to know which stratgs or species exist. Extension points are the schema, the resolver and the catalog. | [DECIDED] |
| R8 | A malformed recipe fails **loudly and early** (cook time or driver time), not as wrong colors in row 9. | [DECIDED] |

### 1.3 The user's families

The user thinks in **families**, defined by the **first decision** the user
makes:

- **FrozenShapes**: "freeze some drawObjs, then vary the coloring of the
  rest." A species that combines freezing with synthesized anchorPatterns
  still belongs here, because the freeze decision comes first. [DECIDED]
- **AGPattern**: "vary the placement of the four anchor hues (AG1 to AG4)
  across the variations." [DECIDED]
- **Explore**: a miscellaneous family for species that do not fit the other
  two and have little or nothing in common with one another. It will **never**
  have any family contract, not even the loose kind the other two have.
  [DECIDED, December 3, D6]

**Family assignment follows the user's mental model, not implementation
similarity.** Two species in different families may share identical internal
mechanics; what separates them is what the user decided first. [DECIDED]

---

## Chapter 2. Vocabulary

*Tag: [DECIDED]. This is a reference list. The guide document
`120326_..._Spec_roles_and_flow.md` explains the same terms for a reader new to
architectural design, and its glossary is the longer one.*

### 2.1 The four moments

| Moment | What happens | Main classes |
|---|---|---|
| **Dialog time** | The user's choices are recorded; any dialog-time analysis delivers its result. The `BroadCategorySpec` is the output. | `BroadCategorySpec`; proposed: species dialogs, `HuepatternAnalyzer` |
| **Cook time** | A species' cook turns the `BroadCategorySpec` into 12 row recipes. It runs nothing. | the cook (today `FrozenShapesCategory`) |
| **Driver time** | The driver sequences the 12 rows and supplies what must be handed from one row to the next. | `VariationDriver`, `Inputs` |
| **Row run time** | The engine executes one row's stratgs, in descending id order, producing one `VariationResult`. | `ColorChangeEngine`, `Stratg`, `RunState` |

### 2.2 Structural words

- **Spec**: a data object that describes work without doing it. Always name its
  class (`StratgSpec`, `BroadCategorySpec`, `ArtisticGoalSpec`,
  `PartialGoalSpec`, `VariationCycleSpec`).
- **Stratg**: an executable unit of color decisions identified by a numeric id
  (for example 555). Its **schema entry** is a `StratgType`.
- **Param**: a named, typed value a stratg needs, declared as a `StratgParam`
  with a `ParamKind`.
- **Bind**: connect a param name to a value (or key) inside a `StratgSpec`.
  **Bound** and **open** describe a param that has, or has not yet received, a
  value.
- **Cook**: the code that turns a `BroadCategorySpec` into 12
  `ArtisticGoalSpec`s. Also used for the class implementing a species.
- **Species**: one user-selectable variation goal (the proposed
  `VariationGoal`).
- **Family**: a grouping of species that follows the user's mental model. It is
  **not** a class hierarchy requirement, **not** an execution contract and **not**
  an input vocabulary (decision D5 and D6).
- **Recipe, recipe row**: the species' per-row direction; 12 rows per cook.
- **Bootstrap base**: the result of row 1, consumed by later rows, in species
  whose `CycleKind` has a bootstrap row.
- **Template palette**: the palette of the saved Template the user chose. It is
  **not assumed** to equal the SmartPic's current colors.
- **Congruity row**: a row whose recipe seeks maximal congruity with the
  Template palette. It is not a bootstrap base.

### 2.3 Color words

- **hue pattern**: the collection of hues **occupied** by a set of drawObjs.
  There is always an implicit hue pattern for any palette.
- **anchorPattern**: exactly four hueNums (duplicates allowed), the **central
  hues of AG1 to AG4**. A way of creating or analyzing a hue pattern. Never
  assume a hue pattern equals or is a subset of an anchorPattern.
- **AG**: one of the four groups numbered 1 to 4.
- **`AnchorHueSet`**: exactly four **user-facing** hueNums (1 to 36), one per
  AG. [CODE]
- **`AGHuePattern`**: a **named** `AnchorHueSet`; the name is its identity,
  looked up in `AGHuePatterns`. [CODE]
- **`AGAbstractPattern`**: four **code-facing** offsets (each 0 to 35, the first
  always 0), the "rotatable cookie-cutter". Rotated to an AG1 hue it produces an
  `AnchorHueSet`. [CODE]
- **dialog AGHuePattern**: the `AGHuePattern` a cook builds from the dialog's
  `(AGAbstractPattern, AG1 hueNum)` pair. **best-fit AGHuePattern**: the
  analyzer's dialog-time output (the user has not formally adopted this name).
  They must be equal. [PROPOSED]

### 2.4 Naming conventions

- **Facts** classes are named `RMatrixFacts`, `SmartPicRMatrixFacts`,
  `AuthoredRMatrixFactsTable` (a name-only rename). [CODE]
- Cook class names carry a **family prefix** (`FrozenShapesCook*`,
  `AGPatternCook*`). The words Quadratic, Triadic, Complem, Analg denote
  anchorPattern hue-distribution types (art-world standard), **not** recipe
  mechanics. [DECIDED] Whether Explore species follow a prefix is open
  (Chapter 12, Q8). The user's present names `FineTuneCookKeepEV` and
  `HopskotchPalettesCook` have no family prefix.
- "Species" is preferred over "variety" in design discussion. [DECIDED]

---

## Chapter 3. Architecture overview

### 3.1 The pipeline [DECIDED]

```
dialog -> BroadCategorySpec -> species cook -> VariationCycleSpec
       -> VariationDriver -> VariationResults -> palettes
```

| Step | What | Status |
|---|---|---|
| 1. Dialog | Produces a `BroadCategorySpec`: the family, the species (`variationGoalId`) and the species' inputs. `copyForCooking()` deep-copies it for the cook. | `BroadCategorySpec` [CODE]; `variationGoalId` [PROPOSED] (decided to exist, not coded) |
| 2. Catalog | Resolves `variationGoalId` to a cook. The single extension point. | [DECIDED], not coded |
| 3. Cook | Extracts and validates inputs, synthesizes derived values (such as the anchorPattern pair), emits a `VariationCycleSpec`. | [CODE] for today's FrozenShapes cook; the species layer is [DECIDED] |
| 4. `VariationCycleSpec{CycleKind kind, List<ArtisticGoalSpec> specs}` | The cook's **declared** execution contract. | [DECIDED], not coded |
| 5. `VariationDriver` | Dispatches on the kind, executes rows through `ColorChangeEngine`, verifies coherence. | [CODE] for today's behavior; kind-driven version [DECIDED] |
| 6. `VariationPaletteExtractor` | Projects `VariationResult`s to palettes; `runCleanCycle(BroadCategorySpec, RMatrixFacts)` is the one entry. | [CODE] for the extractor; the single entry [DECIDED] |

**Why a spec object instead of raw params.** `BroadCategorySpec` is the
dialog-to-cook data contract. Raw-argument overloads couple callers to
family-specific signatures and let callers bypass the catalog seam, exactly what
`runCleanCycle(agHuePattern, frozenSet)` does today. [DECIDED]

**Why `variationGoalId` rides inside the spec.** The spec is self-describing:
one object carries the user's selection and its parameters, so resolution needs
no side channel. [DECIDED]

**Why `VariationCycleSpec` instead of `List<ArtisticGoalSpec>`.** The cycle
kind is part of the contract and cannot be derived from the list. Carrying it
on the object makes the contract **declared by the cook** instead of inferred
by the driver. [DECIDED]

### 3.2 The seam exists today and is bypassed [CODE]

`FrozenShapesCategory.cook(BroadCategorySpec)` already implements the designed
dialog-to-cook boundary. It validates the family, extracts the bindings
(`AGHUE_PATTERN` from the 555 spec, `FROZEN_SET` or `FROZEN_SHAPES` from the
031 spec, `VALUE_RANGE` from the 255 spec with a default) and delegates to a
typed `cook(...)`. `BroadCategorySpec`'s own javadoc states the contract: the
completed dialog state, where user choices live uniformly inside member
`StratgSpec`s as bound params and the open params are what the cook fills per
recipe row.

But the runtime path bypasses it: `runCleanCycle` takes raw arguments and calls
`new FrozenShapesCategory().cook(agHuePattern, frozenSet)` inline, so the
spec-based cook is not on the production path. The work is therefore
**reconnecting** an entry path built ahead of its use, not inventing a
boundary. What is new is the **selection layer above it** (the catalog). Two
facts about today's cook matter for later chapters: it **throws unless the spec
binds an `AGHUE_PATTERN`**, and `BroadCategoryType` has a single constant,
`FROZEN_SHAPES`.

### 3.3 The layers [CODE unless noted]

Specs nest like boxes. From the outside in:

```
BroadCategorySpec          the user's dialog choices (sparse)
  PartialGoalSpec          one slice of a goal, tied to a phase
    StratgSpec             one stratg plus its bound params

ArtisticGoalSpec           one finished row recipe
  PartialGoalSpec
    StratgSpec

VariationCycleSpec         the cook's output: 12 rows + a CycleKind [PROPOSED]
```

Records of what happened sit beside the specs: `RunState` (the decisions being
made inside a row), `Proposal` (the decisions an inner stratg wrote) and
`VariationResult` (the finished row, which keeps its `ArtisticGoalSpec`, so a
row is reproducible from its spec).

| Role | Classes |
|---|---|
| Spec | `BroadCategorySpec`, `ArtisticGoalSpec`, `PartialGoalSpec`, `StratgSpec` |
| Schema | `StratgType`, `StratgParam`, `ParamKind`, `PartialGoalType`, `Phase`, `Channel` |
| Behavior | `Stratg` and its executables, `StratgResolver` |
| Context | `StratgContext`, `Inputs`, `NestedRunner`, `RMatrixFacts` |
| Record | `RunState`, `VariationRunState`, `RecordingRunState`, `Proposal`, `VariationResult` |
| Referenced values | `AGHuePattern`, `AGHuePatterns`, `AnchorHueSet`, `AGAbstractPattern`, `FrozenSets` |
| Proposed | `VariationCycleSpec`, `CycleKind`, `VariationGoal`, the catalog, `VariationGoalCook`, role-keyed `Inputs`, a reference-coloring interface |

### 3.4 Seven architectural rules [DECIDED]

1. **A spec describes work; it does not do it.** Specs are data and can be
   built, copied, inspected and tested before any color is computed.
2. **The engine knows nothing about species.** It runs the stratgs of a row in
   descending id order. All species-specific knowledge lives in the cook.
3. **The contract is declared, then verified.** The cook declares a
   `CycleKind`; the driver checks the rows against it.
4. **Values bound into specs are immutable.** Copying a spec is then safe.
5. **Mistakes fail fast,** at bind time, cook time or driver time, never later.
6. **Extension is by schema, resolver and catalog.** A new param is a new
   `StratgParam` on a declared `StratgType`; a new stratg is a new
   `StratgType` plus a registered executable; a new species is a new cook plus
   one catalog entry.
7. **Family membership predicts nothing technical.** It does not predict an
   anchorPattern, a bootstrap row or an input vocabulary.

---

## Chapter 4. Execution contract

*Tag: [CODE] unless stated. Stratg 594 was added after 112926 and is read from
the source and its test.*

### 4.1 The stratgs [CODE]

| Id | `StratgType` | Phase / partial | Channel written | Role |
|---|---|---|---|---|
| **921** | `ASSIGN_AGS` | AG / PG2 | AG | Per-drawObj AG assignment by pref level (`CONTROL_LEVEL` 1 to 4 selects the default, midMax, midMin or min preferred AG). Pure core; applies its proposal with `REQUIRE_FULL`. |
| **920** | `ALTERNATE_AG_POOLS` | AG / PG2 | AG | Runs 921 twice through the nested runner (two immutable `Proposal` pools); writes pool 1 to odd drawObjs and pool 2 to even. |
| **594** | `ASSIGN_SYNTHETIC_AG_HUES` | HUE / PG3 | HUE | Rotates the bound `AGAbstractPattern` to the bound AG1 hue and writes each decided-AG drawObj's hue. Skips undecided AGs. Both params required. |
| **555** | `ASSIGN_ANCHOR_HUES` | HUE / PG3 | HUE | Resolves a named `AGHuePattern` (`AGHUE_PATTERN`) to an `AnchorHueSet` and writes each decided-AG drawObj's hue. Skips undecided AGs. `CONTROL_LEVEL` on 555 is vestigial (bound for provenance, inert). |
| **255** | `ASSIGN_OST_DOTS` | COLOR / PG4 | OSTDOT | Ostwald-dot assignment from decided hues (`CONTROL_LEVEL`, `VALUE_RANGE`). |
| **031** | `FREEZE_SHAPES` | OVERRIDE / PG1A | none (sets flags) | Freezes a drawObj set: `FROZEN_SET` (a table key) **or** `FROZEN_SHAPES` (an explicit set); exactly one is bound. |

`PartialGoalType` slots are **phase containers**: `PartialGoalSpec.addStratgSpec`
rejects a stratg whose phase does not match the partial. PG2 is AG, PG3 is HUE,
PG4 is COLOR and PG1A is OVERRIDE. **PG1A is the freeze container only**, not a
params bucket.

### 4.2 Order of execution [CODE]

`ColorChangeEngine` runs a row's stratgs in **descending id order**:
921/920 (AGs), then 594 or 555 (hues), then 255 (ostDots), then 031 (freeze)
last. A row binds **594 or 555, never both**; this is a convention and is not
enforced in code. The order of the stratgs inside a `PartialGoalSpec` is not the
order of execution.

Two consequences:

- **The AG and hue stratgs cannot see the frozen flags of the row,** because 031
  sets them last. [CODE] This is the root of open question Q3 (Chapter 12).
- The freeze acts as an **override at materialization:** frozen drawObjs take
  their reference color regardless of what the earlier stratgs decided.
  `materialize` throws if a frozen drawObj's reference has no ostDot, which is a
  useful check for a missing reference palette. [CODE]

### 4.3 The anchorPattern flow and what it is not

The flow **anchorPattern -> hueNum -> ostDot** is realized as three channel
writes against `RunState` (AG, HUE, OSTDOT). **921/920 put the anchorPattern
into place** by assigning AGs, which distributes the four anchors spatially.
**555 and 594 are post-placement materialization:** they read the decided AGs and
write hues. [CODE]

The chain is **not universal.** A species that works one drawObj at a time from
a Template palette (such as `FineTuneCookKeepEV`) writes neither the AG nor the
anchorPattern-based hue channel, and the engine tolerates this: the AG and hue
maps of its `VariationResult` simply stay empty, which is the "no anchorPattern
in effect" case. [CODE, from the analysis document's reading of the engine; not
re-verified in this session]

### 4.4 Stratg 594 in detail [CODE]

- `StratgType.ASSIGN_SYNTHETIC_AG_HUES`: id 594, external id "594", phase HUE,
  both params required, no `CONTROL_LEVEL`.
- Params: `ABSTRACT_PATTERN` (kind `AG_ABSTRACT_PATTERN`, bound **by value**)
  and `FIRST_ANCHOR_HUE` (kind `INT`, **user-facing 1 to 36**, decision D4).
- `SyntheticAGHuePatternAssigner` (package `varyengine.model.stratgs`),
  registered in `StratgResolver`. Its `execute` range-checks `firstAnchorHue`,
  rotates the pattern through `HueNumGUI.getHueNumGUIInstance` and
  `AGAbstractPattern.rotateTo`, then sets each decided-AG drawObj's hue with
  `RunState.setHue`. Undecided AGs are skipped. Frozen drawObjs are written too;
  031 overrides them at materialization.
- `StratgSpec.bind(StratgParam, AGAbstractPattern)` and `getAbstractPatternParam`
  carry the by-value binding.
- `bind(INT)` does **not** range-check; the 1 to 36 check is in the executable
  (the factory in `HueNumGUI` would otherwise throw an
  `ArrayIndexOutOfBoundsException` for 0 or 37).
- Test: `SyntheticAGHuePatternAssignerTest` covers the spec params, the hue
  mapping, wraparound, equivalence with 555 for a named set, the 1 to 36 range
  check and a wrong spec type.

### 4.5 Nested runs and pure cores [CODE]

A stratg may run another through `ctx.nested()`. The nested run returns only
what the inner stratg wrote, as a `Proposal`. 920 does this with 921. The freeze
cannot be nested, because flags are not harvestable. A stratg whose computation
needs only the facts and its params can be a **pure core**: `PureCore.compute`
receives no run state, no base, no flags and no runner. A stratg that reads
`Inputs` (for example one that reads a Template palette) is **not** pure-core
eligible; this is a known consequence of D2.

---

## Chapter 5. Spec, param and schema mechanism

### 5.1 Where params live [CODE]

`StratgParam` is the named-parameter vocabulary, and each constant carries a
`ParamKind`.

| `StratgParam` | `ParamKind` | Declared on |
|---|---|---|
| `CONTROL_LEVEL`, `FIRST_PREF_LEVEL`, `SECOND_PREF_LEVEL` | `INT` | as declared by each `StratgType` (not itemized here; see Appendix C) |
| `AGHUE_PATTERN` | `NAMED_KEY` | 555 |
| `FROZEN_SET` | `TABLE_KEY` | 031 |
| `FROZEN_SHAPES` | `SHAPE_SET` | 031 |
| `VALUE_RANGE` | `DOUBLE` | 255 |
| `ABSTRACT_PATTERN` | `AG_ABSTRACT_PATTERN` | 594 |
| `FIRST_ANCHOR_HUE` | `INT` (user-facing 1 to 36) | 594 |

`ParamKind` has six values: `INT`, `DOUBLE`, `TABLE_KEY` (an int index into a
fixed table), `NAMED_KEY` (a canonical name in a named catalog), `SHAPE_SET` (an
immutable set of 1-based drawObj ids) and `AG_ABSTRACT_PATTERN` (an immutable
`AGAbstractPattern`, bound by value).

**Params bind on `StratgSpec`s, not on partials.** A `PartialGoalSpec` holds an
ordered `StratgSpec` list only. `StratgSpec.bind` calls `checkDeclared()`,
which **fails fast on any param not declared** by the stratg's type (required
or optional). `isFullySpecified()` means every required param is bound.

### 5.2 Three ways a value is bound [CODE]

| Style | Example | The spec holds | Resolved by |
|---|---|---|---|
| **By name** | `AGHUE_PATTERN` | a canonical name | `AGHuePatterns.get(name)` |
| **By table key** | `FROZEN_SET` | an int index | `FrozenSets.get(index)` |
| **By value** | `FROZEN_SHAPES`, `ABSTRACT_PATTERN` | the value itself | no resolution needed |

By-value binding is what decision D1 uses for the anchorPattern: the row's
spec carries the recipe, so no registry has to be mutated or decoded.

### 5.3 The input spec is a sparse template [DECIDED]

A `BroadCategorySpec`'s partials contain only the **param-bearing
`StratgSpec`s the dialog fills in**. Input partials differ from output
partials: **input is vocabulary** (the user's answers, sparse, consumed by the
cook) and **output rows are composition** (complete, executable, generated by
the cook). `copyForCooking()` copies the member goals and their `StratgSpec`s, so
the cook never alters the user's recorded choices.

### 5.4 Slot affinity [DECIDED, revised]

The old rule stands: an input param rides the `StratgSpec` of the stratg
**domain whose work it parameterizes**. **Rationale:** the dialog stays
mechanical (it fills the slots of the known stratg types without recipe
knowledge); input mirrors output structure; and declared-only binding forces
each param onto the type whose domain owns it, keeping `StratgType` schemas
self-documenting.

| Param | Domain | Slot | Partial |
|---|---|---|---|
| frozen shapes | OVERRIDE | 031 | PG1A |
| value range | COLOR | 255 | PG4 |
| `AGHUE_PATTERN` | HUE | 555 | PG3 (an output-side binding consumed by 555's `execute`) |
| `ABSTRACT_PATTERN`, `FIRST_ANCHOR_HUE` | HUE | 594 | PG3 (consumed by 594's `execute`) |

**Revised.** 112926 said pattern-determining vocabulary rides a 9xx/930 slot in
PG2. That rule is **superseded by D1**: the row recipe is carried by the 594
spec in PG3, and there is no 930 stratg. What the **input-side** (dialog)
vocabulary for the pattern looks like in a `BroadCategorySpec` is **[OPEN]**
(Q1): the pair may be bound directly onto a 594 spec in the template, or the
cook may receive it another way.

### 5.5 Extraction at cook time [DECIDED, CODE for FrozenShapes]

`FrozenShapesCategory.cook(BroadCategorySpec)` is the pattern every cook
follows: iterate the partials, then each `StratgSpec`, dispatch on
`getStratgType()`, read bound params with `isBound` and the typed getters,
validate, then delegate to a typed `cook(...)`. Fail-fast examples: a missing
`AGHUE_PATTERN`, the `FROZEN_SET`/`FROZEN_SHAPES` exclusive-or, and table-key
validation (`AGHuePatterns.get`, `FrozenSets.get`).

### 5.6 Adding vocabulary and adding a stratg [CODE, followed by 594]

The safe order is: a new `ParamKind` if needed; the `StratgParam` constants; the
declaration in `StratgType` (required and optional sets, phase, id); a typed
`bind`/getter pair on `StratgSpec` if the kind is new; the executable; the
registration in `StratgResolver`; and tests. The engine, driver, context and
spec classes need **no change** for a new stratg, which is the point of the
schema-driven design. (594 needed only a new `ParamKind` and the new typed
accessors.)

### 5.7 Corrections recorded during the analysis [DECIDED]

Kept so later readers do not re-derive them:

1. Params bind on `StratgSpec`s, not on `PartialGoalSpec`s; extraction keys on
   stratg **type**, not on the param key alone.
2. PG1A is the OVERRIDE-phase partial, the freeze container only.
3. `bind` fails fast on undeclared params, so new vocabulary must be declared
   on its carrier type.
4. 555 does not place the anchorPattern: 921/920 write the AG channel
   (placement) and 555 reads decided AGs and writes the HUE channel.
5. An AGPattern cook binds a possibly different anchorPattern **per row**; the
   input anchorPattern is the cook's per-row input, not the row's binding.
   (The 112926 wording about a "930 slot" for this is superseded by D1.)

---

## Chapter 6. Species model

### 6.1 Three levels [DECIDED]

| Level | What it is | Examples |
|---|---|---|
| **Family** | A grouping that follows the user's mental model. | FrozenShapes, AGPattern, Explore |
| **Species** | One user-selectable variation goal. Has one cook. | `FrozenShapesCookQuadraticVariety`, `FrozenShapesCookTuneUp`, `AGPatternCookComplemVariety`, `FineTuneCookKeepEV` |
| **Cook** | The class that turns a `BroadCategorySpec` into a `VariationCycleSpec` for one species. | `FrozenShapesCategory` today |

### 6.2 The families [DECIDED]

| | FrozenShapes | AGPattern | Explore |
|---|---|---|---|
| User's first decision | "freeze some drawObjs" | "vary the placement of AG1 to AG4" | none in common |
| What the family means | The species have a frozen set (031). Nothing more. | The species vary the AG-to-hue placement across the rows. | Nothing. A miscellaneous group for species that are not easily categorized. |
| Family contract (loose) | Weak. See 6.3. | Weak. See 6.3. | **None, ever** (D6). |
| Implies an anchorPattern? | **No.** Palette-based FrozenShapes species use none. | The family's intent concerns the anchorPattern, but no technical guarantee follows: the pattern is a per-row recipe. | No. |
| Implies a bootstrap row? | **No.** | No. | No. |
| Implies a `CycleKind`? | **No.** (D5) | **No.** (D5) | **No.** |
| Species named so far | `FrozenShapesCookQuadraticVariety`, `FrozenShapesCookTuneUp`, `FrozenShapesCookFineTuneKeepEV`, and the names-only proposals `FrozenShapesCookComplemVariety`, `...Triadic...`, `...Analg...` (seed-and-derive) | `AGPatternCookComplemVariety`, `AGPatternCookAnalgVariety`, `AGPatternCookQuadVariety` (Complem is the worked example) | `FineTuneCookKeepEV`, `HopskotchPalettesCook` |

Placement notes:

- `FrozenShapesCookFineTuneKeepEV` **stays in FrozenShapes** because the freeze
  decision comes first for the user. It is the palette-based FrozenShapes
  example. [DECIDED earlier; the D6 decision names only the two species above.
  Confirm if you read it differently.]
- The families are for the user (the species chooser and its grouping). The code
  does not depend on them except as `familyId` in the catalog.

### 6.3 What a family does and does not promise [DECIDED, revised]

The 112926 document defined a family as "a contract (`CycleKind`) + a uniform
input vocabulary". That definition is **withdrawn**:

- The **`CycleKind` belongs to the species** (D5). Two species of one family can
  have different kinds: `FrozenShapesCookQuadraticVariety` is bootstrap-then-freeze and
  `FrozenShapesCookTuneUp` is independent-freeze.
- A **uniform input vocabulary** is no longer a given. The input of
  `FrozenShapesCookQuadraticVariety` (an anchorPattern name and a frozen set)
  differs from the input of `FrozenShapesCookTuneUp` (a Template, a frozen set and a color
  direction). Whether FrozenShapes or AGPattern keep any loose shared vocabulary
  is **[OPEN]** (Q1 and Q7). Explore has none by decision.
- **Consumption stays species-defined, and per row:** a species may use an input
  verbatim, as a seed for derivation, partially or not at all. "Accepts the param"
  is not a family guarantee.

### 6.4 Cook class structure [PROPOSED]

The 112926 plan had one **abstract base per family**, owning extraction,
validation and shared row builders, with species subclasses supplying only the
recipe table. Under D5 and D6 this becomes:

- **FrozenShapes and AGPattern:** a thin abstract base **may** exist where
  extraction and validation are really shared. The base must stay thin, because
  the family contract is weak. Whether it is worth having is decided when the
  second species of a family is written.
- **Explore:** **no family base class.** Each Explore cook implements
  `VariationGoalCook` directly and owns its own extraction and validation.
  [inferred from D6; PROPOSED]
- **Cross-family helpers** (for example the rotate-an-`AGAbstractPattern`
  computation) are **not** family superclasses; otherwise two families' shared
  mechanics would distort the user's mental-model taxonomy. [DECIDED]

### 6.5 `VariationGoal` and the catalog [DECIDED, not coded]

- **`variationGoalId` is an enum**, `VariationGoal`. Species are compile-time
  Java classes, so an enum gives compile-time safety, mirrors `StratgType` and
  `BroadCategoryType` (with an external-id string for serialization) and lets
  the catalog be an `EnumMap<VariationGoal, Entry>`, which is `StratgResolver`
  one level up. A string key buys flexibility only for user-authored goals, and
  goals are code.
- **Minimum entry fields:** `variationGoalId`, `displayName` (the goal-picker
  text), `familyId` (the family; selects the family-specific panel and lands in
  `BroadCategorySpec.categoryType`) and `cook` (an instance or a factory).
- **Deferred fields:** param-usage flags, a long description, sort and grouping.
  Under-fixing is cheap (add a field to a record); over-fixing leaves dead
  fields.
- **Why a single registry.** Adding a goal is exactly one registration step.
  The picker lists from the catalog, the spec resolves through it, and cook
  lookup funnels through it. This mirrors two precedents: `AGHuePatterns`
  (name to pattern) and `StratgResolver` (type to executable).
- **`BroadCategoryType` is the family identifier** and has one constant today,
  `FROZEN_SHAPES`. A third family means an `EXPLORE` constant and an
  `AGPATTERN` constant. [PROPOSED consequence of D6; see Q7]

### 6.6 `VariationGoalCook` [DECIDED, not coded]

```java
interface VariationGoalCook { VariationCycleSpec cook(BroadCategorySpec spec); }
```

A cook: (1) checks that the spec is for its species and family (the last line
of defense if the catalog wiring misfires); (2) extracts and validates the
inputs; (3) builds the 12 `ArtisticGoalSpec`s; (4) declares the `CycleKind`; (5)
returns the `VariationCycleSpec`. A cook **runs nothing.**

### 6.7 `VariationCycleSpec` and `CycleKind` (D5) [DECIDED, not coded]

`VariationCycleSpec` carries the 12 `ArtisticGoalSpec`s and a `CycleKind`. There
is no count field: 12 is the named constant.

**Three kinds:**

| Kind | Bootstrap row | Freeze (031) on | Later rows receive the bootstrap base |
|---|---|---|---|
| `BOOTSTRAP_THEN_FREEZE` | yes (row 1) | rows 2 to 12 | yes |
| `INDEPENDENT` | no | no row | no |
| `INDEPENDENT_FREEZE` (name accepted by the user) | no | all 12 rows | no |

**The enum owns its contract data.** `CycleKind` is a standalone enum in
`varyengine.model`. Each constant carries its own rules (whether row 1 is a
bootstrap row, and how the freeze applies: none, all rows, or the rows after the
bootstrap). The driver reads that data instead of switching on the constant. This
is the design approach `StratgType` already uses for phase and param rules. The
field names are **[OPEN]** (Q10).

**Three jobs, separated:** the enum **defines** the kinds, the species' cook
**chooses** one, and `VariationDriver` **interprets and verifies** it.

**Why not another owner.** The family cannot own it (one family needs two
kinds, and the family is a mental-model grouping). The catalog entry cannot own
it (it would duplicate what the cook produces and could disagree with it; the
entry stays minimal). The driver cannot own it (the cook would depend on a
vocabulary owned by its consumer).

**Why declared and verified.** Today the driver infers the contract by sniffing
for `FREEZE_SHAPES` in the specs, which couples it to recipe internals and makes
a recipe that breaks the inferred rules fail silently with wrong output.
Declaration plus verification makes a mislabeled or malformed cycle fail loudly
at dispatch, and each new kind adds a constant, not a new inference heuristic.

`CycleKind` says how the rows run. It does **not** say which reference inputs a
row receives; these are separate axes (Chapter 7). A species can combine a
Template palette with a bootstrap base.

### 6.8 Recipes and rows [DECIDED]

- A recipe has 12 rows. Each row names its stratgs and bindings.
- **Row-treatment expression:** under D1 a row that uses an anchorPattern carries
  its own explicit `(AGAbstractPattern, AG1 hueNum)` pair on its 594 spec.
  Every concrete anchorPattern is expressible this way, the row is pure data, and
  "verbatim" is just the row whose construction equals the input's. The
  alternative (operations on the input: identity, rotate, perturb) was not chosen.
  The overall shape of a recipe row class (`RecipeRow`) for AGPattern species is
  **[OPEN]**.
- Even a species that uses one anchorPattern in all rows (the anchorPattern-based
  FrozenShapes species) binds it per row, so the rows stay reproducible from
  their specs.
- **Per-row anchorPattern rules by species type:**
  - anchorPattern-based FrozenShapes species: **one anchorPattern for all 12
    rows**; otherwise frozen and unfrozen drawObjs within a row would be
    inconsistent, which violates the user's mental model and adds complexity.
  - palette-based species: **no anchorPattern in any row.**
  - AGPattern species: a row anchorPattern that is a function of the input
    anchorPattern and the row's recipe approach. A row may alter the input or leave
    it unchanged; rows may repeat; duplicate hueNums within a row occur.
  - A single row that needs two different anchorPatterns at once is
    theoretically possible in far-future pipelines and is **excluded** from this
    design.

### 6.9 Adding a species: the checklist [PROPOSED]

1. Decide the family (the user's first decision).
2. Decide the species' **`CycleKind`**.
3. Decide which stratgs the rows use; add any new `StratgType` and `StratgParam`
   in the safe order of 5.6.
4. Decide what the dialog must bind and add the species dialog.
5. Write the cook: extract, validate, build 12 rows, declare the kind.
6. Add a `VariationGoal` constant and register the species in the catalog.
7. Add tests: the cook's rows, the stratgs involved, and the driver's
   verification for the kind.

---

## Chapter 7. Inputs and reference data

### 7.1 What exists today [CODE]

- `Inputs` exposes **only** `Optional<VariationResult> base()`, with the factories
  `noBase()` and `withBase(base)`. `ColorChangeEngine` has two `execute`
  overloads (one without a base, one with) and builds the `Inputs` from whichever
  one was called. `StratgContext` bundles the facts, the `RunState`, the `Inputs`
  and the `NestedRunner`. Its class comment warns that it must not become a
  "kitchen sink".
- `VariationRunState` has two constructors, `noBase(n)` and `withBase(n, base)`.
  A read of a frozen drawObj's effective value **throws under `noBase`**
  (it calls `requireBase`).
- `RMatrixFacts` is a read-only interface for the authored per-drawObj facts
  (`defaultAG`, `agPref`, `valueTarget`). Stratgs never mutate it. Its main
  implementation is `SmartPicRMatrixFacts`.
- Nested runs inherit the same `Inputs` (`DefaultNestedRunner` is bound to the
  facts, the state and the inputs).

Today there is exactly one kind of reference coloring, the bootstrap base, and
it is produced **during** the cycle. Every other reference input proposed below
exists **before** row 1.

### 7.2 Decision D2: a role-keyed, read-only `Inputs` [DECIDED, not coded]

Decided December 2. The Template palette is supplied to every row through a
role-keyed, read-only `Inputs`. In detail:

1. **Role-keyed, read-only references in `Inputs`.** The roles include the
   Template palette and, for species that have one, the bootstrap base. The
   driver (or its caller) fills `Inputs` before row 1.
2. **One engine entry point that takes an `Inputs` object,** replacing the two
   `ColorChangeEngine.execute` overloads.
3. **A small read-only interface for reference colorings.** `VariationResult`
   already has `ostDot`, `ag` and `hue` by drawObj id, so it fits. A
   Template-palette adapter would implement the same interface. Its name is
   **[OPEN]** (Q11).
4. **`VariationRunState` is constructed from "reference given", not "base
   given".** A frozen read in a row that has a Template palette then becomes
   legal even without a bootstrap base.
5. **The driver's validation becomes per cycle kind** (Chapter 6.7, Chapter 9).
6. **`FrozenShapesCategory.buildRow` changes for the species that need it**, for
   example a freeze in row 1 for an independent-freeze species.

**Rejected alternatives:**

| Alternative | Why rejected |
|---|---|
| (b) 031 carries the colors by value | Duplicates the colors in 12 specs and does not help any future stratg that reads the palette. |
| (c) The Template palette passed as `Inputs.base` | Overloads the meaning of `base` and blocks species that need both a Template palette and a bootstrap base. |
| (d) The Template palette in `RMatrixFacts` | Couples the facts to a user-selected Template whose relation to the SmartPic is not certain. (It would, however, have made a FineTune hue stratg pure-core eligible.) |

**Consequences:**

- Stratgs that read a reference palette are **not** pure-core eligible, because
  `PureCore` receives only facts and params.
- The generalization serves several species at once: a Template palette alone, a
  Template palette plus a bootstrap base, and two Template palettes
  (`HopskotchPalettesCook`).
- `materialize` throws if a frozen drawObj's reference has no ostDot, which
  catches a missing reference entry. [CODE]

### 7.3 Input combinations [DECIDED]

| Reference inputs | Origin | Example species |
|---|---|---|
| none | | AGPattern species that use only the facts |
| Template palette | saved, user-authored; cycle-wide; same in all 12 rows | `FineTuneCookKeepEV`, `FrozenShapesCookTuneUp` |
| bootstrap base | produced in the cycle (row 1); absent in row 1, present in rows 2 to 12 | `FrozenShapesCookQuadraticVariety` |
| Template palette **and** bootstrap base | one saved, one produced | possible; the user confirmed it is a "very good approach" for some palette variations |
| two Template palettes | both saved, user-authored; from the same Template | `HopskotchPalettesCook` |

`Inputs` differs from the facts in **lifetime:** the Template palette is
cycle-wide and read-only; the bootstrap base appears only after row 1.

### 7.4 Decision D3: the freeze reference role [DECIDED, details OPEN]

Decided December 2. Stratg 031's `StratgSpec` **names the role of the
reference that the freeze reads.** For `FrozenShapesCookTuneUp` that role is the
Template palette. For `FrozenShapesCookQuadraticVariety`, which today freezes
against the bootstrap base, the corresponding role would be the bootstrap base
(this follows from current behavior; no species has yet been specified against
the new param). "Frozen" therefore means "keep the reference color", where the
reference depends on the species.

Consequences:

- The row's spec records which reference its freeze uses, so the row stays
  reproducible from its `ArtisticGoalSpec`.
- The driver can check that the named role is supplied before the row runs.
- 031's `StratgType` must declare the new param, and existing cooks must bind it.
- The param's **name and kind are not yet defined** (Q4). Whether the same param
  kind should be used by any stratg that reads a reference palette is part of
  that question.

### 7.5 Naming and the Template palette [DECIDED]

- **Template palette** is the palette of the saved Template the user chose.
  It is the same for all 12 rows. It is **not** assumed to equal the SmartPic's
  current drawObj colors (often true, never assumed).
- **Bootstrap base** means narrowly a row-1 result consumed by later rows.
  The word "base" alone is avoided because it collides with the Template palette
  (the user sometimes says "base palette" for the Template palette).
- A **tailored RMatrix** (a RelationMatrix generated from a Template whose hue
  pattern has just four hues) can improve congruity potential. It is out of scope
  here. Some RelationMatrix is always in effect for a SmartPic.

### 7.6 Required inputs [OPEN]

Nothing in the baseline says that a **species requires** a given input role. A
missing Template palette would be detected only when a stratg or the freeze
reads it. Whether the requirement should be declared (on `CycleKind`'s contract
data or on `VariationCycleSpec`) so the driver can fail fast is Q6.

---

## Chapter 8. anchorPattern machinery

### 8.1 Concepts and hue numbering [DECIDED]

- A **hue pattern** is the collection of occupied hues. An **anchorPattern** is
  four central hues. **Never assume** the hue pattern equals or is a subset of
  the anchorPattern's hues. Today 555 sets each drawObj's hue to exactly its AG's
  central hue, so the hue pattern **is** a subset of the anchorPattern's hues,
  but that is a simplified implementation. A future **spread** mechanism lets a
  drawObj's hue lie near its AG's central hue. An anchorPattern therefore cannot
  be reliably recovered from per-drawObj hues; recovering one is an analysis
  problem.
- **Two conventions.** User-facing hueNums are 1 to 36, code-facing 0 to 35.
  `AnchorHueSet` accepts only 1 to 36 and rejects 0; `AGHuePatterns` validates
  "anchorHues entries must be 1..36"; `HueNumGUI.getHueNumGUIInstance` takes a
  user-facing number; `RunState` stores hues as `HueNumGUI`. [CODE]
  `HueNumGUI.circularAddOrSubtract` computes with code-facing values and
  returns a user-facing instance.

### 8.2 `AGAbstractPattern` [CODE]

`com.csurf.variationmodule.varyengine.model.AGAbstractPattern`, with the test
`pkgVariationModule.AGAbstractPatternTest`.

- Immutable. Four ints, each **0 to 35, code-facing.** This is a design decision
  (the class is not user-facing) and is noted in the class comment.
- The first int **must be 0**: the pattern is always held in "12 o'clock"
  orientation. The other three have only the 0 to 35 range check. Duplicates are
  allowed and `(0,0,0,0)` is legal.
- `rotateTo(HueNumGUI firstAnchorHue)` returns an `AnchorHueSet`; all circular
  arithmetic uses `HueNumGUI.circularAddOrSubtract`.
- `toString` uses two digits per entry, for example `00-02-04-06`.
- It is **not** an abstract base class and **not** a modified `AGHuePattern`: the
  word "abstract" means a cookie-cutter meant to be rotated.

Worked example (arithmetic only): offsets `(0, 18, 16, 20)` rotated so that AG1
lands on **user-facing** hue 10 give the `AnchorHueSet` `10, 28, 26, 30`. The
same shape rotated to code-facing hue 9 is `09, 27, 25, 29`: the same hues in the
other convention.

### 8.3 Decision D4: the AG1 hueNum param is user-facing 1 to 36 [DECIDED, CODE]

Decided December 2. `FIRST_ANCHOR_HUE` is an `INT` param holding a **user-facing**
1 to 36 hueNum. The stratg passes it straight to
`HueNumGUI.getHueNumGUIInstance(...)` and then calls
`AGAbstractPattern.rotateTo`; no manual +1 is needed. The same int means
different hues in the two conventions, so every test and example must say which
convention it uses. `StratgSpec.bind(INT)` does no range check; the executable
checks 1 to 36 with a clear failure. (An earlier line in the feature document
that listed it as "INT, code-facing 0-35" is corrected there.)

### 8.4 Decision D1: the row's spec carries the recipe [DECIDED, CODE for 594]

Decided December 1. The **row's `StratgSpec` is the carrier of the recipe**:
the pair `(AGAbstractPattern, AG1 hueNum)`. One new, full, executable, registered
stratg (594, Chapter 4.4) synthesizes the row's `AnchorHueSet` from the pair and
assigns the hues, using a shared pure rotation. No separate "930 producer"
stratg exists. The earlier statement that "the 930 stratg is a full stratg"
is withdrawn; "930" survives only as the discussion's working name for the role
that D1 fills.

**Premise.** Every species under consideration fixes the pair from the dialog
choices plus the cook's per-row recipe, **before any row runs.** What matters is
**when** the pair is fixed, not who produced it (a user choice or a dialog-time
analysis). A run-time carrier is therefore not needed.

**Alternatives considered** (all recorded in the analysis document, Section 8):

| Alt. | Idea | Outcome |
|---|---|---|
| A | A run-scoped slot on `RunState` | not needed |
| B | A keyed store on the context | not needed |
| C | A writable `Inputs` | not needed |
| D | Nested call and return | not needed |
| **E** | **A single stratg that creates and applies** | **chosen (D1)** |
| F, F2 | The cook pre-computes and binds (by name, F; by value, F2) | F2's by-value binding is what the row spec now does |
| G | Carry through the bootstrap base | not needed |
| H | A cycle-scoped value in a generalized `Inputs` | not needed for the anchorPattern; `Inputs` is generalized for other reasons (D2) |

The synthetic-name grammar of 112926 (a name carrying the concrete hues and the
construction recipe), the cook-time registration or self-resolving decode of such
names, and the `NAMED_KEY` plus `AGAbstractPatterns` catalog for the abstract
pattern are all **retired**, because the spec carries the recipe by value.

**Still open under D1:** whether and how the cook itself calls the rotation (to
validate or preview, or to build a dialog AGHuePattern). This is the "D1 cook"
decision, deferred until the sketch was complete (Q2).

### 8.5 Scopes of anchorPattern data [DECIDED]

| | Per drawObj | Row-scoped single object | Cycle-scoped single object |
|---|---|---|---|
| **External input, read-only** | the facts; a Template palette | none known | the dialog's `(AGAbstractPattern, AG1 hueNum)` pair |
| **Produced for or by a stratg** | AG, HUE, OSTDOT channels | the row's `AnchorHueSet` (inside 594's `execute`) | the shared anchorPattern of an anchorPattern-based FrozenShapes species |

Everything in the third column is carried as bound params in the specs; nothing
needs a run-time carrier.

### 8.6 The dialog-time analysis for `FrozenShapesCookTuneUp` [PROPOSED]

Three new classes belong to the sketch, in the order the user described them:

- `AnchorPatternLevel`: records the user's "color direction" choice (one question
  with mutually exclusive radio buttons: analogous, complementary or triadic hues
  for the **unfrozen** remainder). It probably knows `AGHuePattern` instances as
  archetypes for each level and is an input to the analyzer.
- `HuePattern`: represents the hue pattern of **any** set of drawObjs (probably
  three instances: the whole roster, the frozen set, the unfrozen remainder).
- `HuepatternAnalyzer`: probably a stateless service. It analyzes the
  relationships between the frozen set's hue pattern and the remainder's, using
  the `AnchorPatternLevel`, and delivers the **best-fit AGHuePattern** for the
  Template palette. The existing `AGHuePattern` class will probably also gain some
  domain intelligence.

Their inner workings are **out of scope.** Delivery of the best-fit AGHuePattern
**ends dialog time.** The relationship between that output and D1's pair:

- The analyzer delivers an `AGHuePattern`; D1 stores a pair. The pair can be
  recovered **by decomposing at key AG1.** The synthesis of a pattern from the
  pair requires one AG central hue designated the **key**, and by implementation
  convention it is always AG1. `AGHuePattern` has **no decompose method today**,
  but its four central hues allow the exact pair to be recovered. With another
  key (AG2 to AG4), three other decompositions exist. [Domain fact stated by the
  user; the decompose method is not coded.]
- The two names **best-fit AGHuePattern** (the analyzer's output) and **dialog
  AGHuePattern** (the cook's instance, created from the pair) must be equal. A
  round-trip test (`synthesize(decompose(p)) == p`) would check it. [PROPOSED]
- **Re-keying** does not exist. A treatment that re-keys (decompose at the
  current key, re-key at another AG, return a new `AGHuePattern`) might later
  be written, for example as a method `AGHuePatternMutateByKey`. It is **not**
  under development.

Open items: whether the analyzer returns an `AGHuePattern` or the pair (Q12); how
the RelationMatrix in effect may be used by the analyzer (AG numbers carry meaning
in the facts through `defaultAG` and `agPref`); whether the user sees or edits the
result (Q15).

### 8.7 Frozen drawObjs and the anchorPattern [OPEN]

The basic design direction for `FrozenShapesCookTuneUp` is that the best-fit
pattern is applied **only to the unfrozen drawObjs.** The established approach
assigns AGs to **all** drawObjs and lets the freeze override the frozen
drawObjs' colors at materialization. The two differ, and because 031 runs last
(Chapter 4.2) the AG and hue stratgs cannot see the frozen flags. Options:
(a) bind the frozen set into those stratgs at cook time; (b) keep today's
behavior, assign AGs to all drawObjs, and accept meaningless AG assignments for
the frozen ones, which would not be a new approach. The user assumes that the AG
of a frozen drawObj is **undefined** and that no stratg of the species reads the
hue or AG of a frozen drawObj; this assumption is not verified in code and
deserves a later, substantial discussion (Q3).

### 8.8 Recording the anchorPattern in effect [OPEN]

`VariationResult` should record **the anchorPattern in effect, or explicitly
record that none is in effect** (distinct from "not recorded"). "None in effect"
is a normal state for a whole species type (palette-based species). How the
record is made (a field on `VariationResult`, a value derived from the spec, or
something else) is open (Q5).

### 8.9 `AnchorPatternLevel` as a continuum [PROPOSED, parked]

112926 described a single-dimension Analg-to-Quad continuum (a `DOUBLE` level of
1.0 to 4.0, Analg about 1, Complem about 2, Triad about 3, Quad about 4) with
potential flaws; its future implementation maps each level (rounded to 0.1) to a
representative set of `AGAbstractPattern`s. For example, 2.0 ("perfect"
complementary) would map to arrangements such as `(0,18,0,18)`, `(0,0,18,18)`,
`(0,18,18,0)`, `(0,18,18,18)`, `(0,0,0,18)`, `(0,18,0,0)`, `(0,0,18,0)`; non-perfect
levels get an arbitrarily limited representative sampling. The class sketched for
`FrozenShapesCookTuneUp` (8.6) is a related but different use. The semantics
remain parked (Q9).

---

## Chapter 9. Driver and `runCleanCycle`

### 9.1 Today [CODE]

- `VariationDriver` **hard-codes** the bootstrap-then-freeze flow. Row 1 must
  carry no `FREEZE_SHAPES` and runs without a base; every later row must carry one
  and runs with row 1's `VariationResult` as its base. The driver infers the
  contract by looking for `FREEZE_SHAPES` in the specs.
- `VariationPaletteExtractor.runCleanCycle` has **raw-argument overloads**
  (a named anchorPattern and a frozen-set index, and a user-selected frozen set).
  Each calls `FrozenShapesCategory.cook` with raw arguments and then runs the
  driver. The spec-based cook is bypassed (Chapter 3.2).
- `FrozenShapesCategory.buildRow` gives row 1 no freeze and rows 2 to 12 a freeze
  (cited by the analysis as `FrozenShapesCategory.java:207-215`).

### 9.2 Target [DECIDED, not coded]

`runCleanCycle(BroadCategorySpec, RMatrixFacts)` returns
`List<VariationResult>` and is the **one path.** The raw-argument overloads are
**deleted** and callers and tests (for example `StratgTest`) are migrated;
keeping the overloads would re-create the bypass around the catalog and cook
boundary. The controller's FrozenShapes-specific param collection moves behind
the goal-picker dialog.

### 9.3 The driver's job [DECIDED, details PROPOSED]

1. Resolve the species through the catalog (`variationGoalId` to cook) and obtain
   the `VariationCycleSpec`.
2. **Verify** the rows against the declared `CycleKind` (below).
3. Build the `Inputs`: the Template palette (and any other role the species
   needs) before row 1, and the bootstrap base after row 1 where the kind has a
   bootstrap row.
4. Execute the 12 rows through `ColorChangeEngine`, using the single entry point
   that takes an `Inputs`.
5. Return the `VariationResult`s for palette extraction.

### 9.4 Verification [DECIDED scope]

Keep verification, **demoted and kind-scoped.** The worst cook bug is *wrong
colors that run to completion*; verification is the only thing that catches
malformed specs at the seam. The driver reads the contract data of the declared
`CycleKind` instead of sniffing:

| Kind | Checks |
|---|---|
| `BOOTSTRAP_THEN_FREEZE` | Row 1 omits the freeze; rows 2 to 12 include it (today's checks, kept as coherence verification). |
| `INDEPENDENT` | Standard sanity only: non-empty, 12 rows, no freeze in any row. [the last item is a consequence of the kind's definition; PROPOSED] |
| `INDEPENDENT_FREEZE` | Standard sanity, and a freeze in **all 12** rows. [PROPOSED] |

Whether verification also checks that the named freeze role (D3) and any
required input roles (Q6) are supplied is open.

### 9.5 Runnability of the new kinds [CODE, caution]

Declaring `INDEPENDENT_FREEZE` does **not** by itself make it runnable.
Today the driver's checks are hard-coded and a frozen read fails when no base
exists (the `ColorChangeEngine` comment says "Frozen-flag writes without a base
would fail at read time"). The D2 change (a run state built from "reference
given", a role-keyed `Inputs`) and the D5 driver change are both needed.

---

## Chapter 10. Species reference

*This chapter is a **reference list, not a taxonomy.** The species are
unevenly defined, and a species taxonomy document is deliberately postponed. The
kinds in the table are the orientation that follows from the descriptions so far.
Results of the planned paper walk-throughs (the stress test) are **not** included
and will go in Appendix B.*

### 10.1 The species table

| Species | Family | `CycleKind` | anchorPattern use | Reference inputs | Freeze | Definition status |
|---|---|---|---|---|---|---|
| `FrozenShapesCookQuadraticVariety` (today's cook, to be renamed) | FrozenShapes | `BOOTSTRAP_THEN_FREEZE` [DECIDED] | one named anchorPattern (`AGHUE_PATTERN`, stratg 555) shared by all 12 rows | bootstrap base | rows 2 to 12 | [CODE] as `FrozenShapesCategory` |
| `FrozenShapesCookTuneUp` | FrozenShapes | `INDEPENDENT_FREEZE` [DECIDED] | the dialog's pair, shared by all 12 rows, applied to the unfrozen drawObjs | Template palette | all 12 rows | sketched [PROPOSED] |
| `FrozenShapesCookFineTuneKeepEV` | FrozenShapes | `INDEPENDENT_FREEZE` [inferred, PROPOSED] | none | Template palette | all 12 rows | outline |
| `FrozenShapesCookComplemVariety`, `...Triadic...`, `...Analg...` | FrozenShapes | `BOOTSTRAP_THEN_FREEZE` [inferred, PROPOSED] | seed-and-derive: consume only AG1's hue and synthesize the pattern through `AGAbstractPattern` | bootstrap base | rows 2 to 12 | names only |
| `AGPatternCookComplemVariety` | AGPattern | `INDEPENDENT` [inferred, PROPOSED] | a per-row pair derived from the input anchorPattern | facts only [inferred] | none | partly illustrated |
| `AGPatternCookAnalgVariety`, `AGPatternCookQuadVariety` | AGPattern | `INDEPENDENT` [inferred, PROPOSED] | per-row pairs | facts only [inferred] | none | names only |
| `FineTuneCookKeepEV` | **Explore** [DECIDED, D6] | `INDEPENDENT` [inferred, PROPOSED] | none | Template palette | none | outline |
| `HopskotchPalettesCook` | **Explore** [DECIDED, D6] | **[OPEN]** | none | two Template palettes | none | outline |

A hypothetical `FrozenShapesCookFlipRelated` was used earlier only to show that
a species may **accept** a param and ignore it: uniform acceptance is not uniform
consumption. It is not in the table.

### 10.2 Notes per species

**`FrozenShapesCookQuadraticVariety` [CODE].** Today's cook. Row 1 is the
bootstrap row; rows 2 to 12 freeze the user's set against row 1's result. All 12
rows share one anchorPattern, because otherwise frozen and unfrozen drawObjs in a
row would be inconsistent. The cook throws unless the spec binds an
`AGHUE_PATTERN`. The 112926 wording that even this species "may apply the input
pattern differently across its 12 rows" is superseded by the user's later
clarification that every anchorPattern-based FrozenShapes species shares **one**
anchorPattern across the rows.

**`FrozenShapesCookTuneUp` [PROPOSED].** The most completely sketched species.

- *Before the species dialog:* the user has a SmartPic and uses an assumed new menu
  item in the "3)SmartPic" menu of `CreateSmartPicFrame`: "Choose VariationGoal for
  12 variations", which opens a new species chooser window. That menu item does not
  exist yet.
- *Dialog time:* the user chooses a saved Template that matches the SmartPic (same
  "type", same number of shapes; "type" is out of scope), which supplies the
  Template palette. The user then selects the FrozenSet and answers the "color
  direction" question. The analysis (8.6) delivers the best-fit AGHuePattern, which
  ends dialog time.
- *Cook time:* the cook uses the best-fit pattern in **all 12 rows, unchanged**
  (the pair is the same in every row). Frozen drawObjs keep the Template palette's
  color in **all** rows, including row 1, unconditionally. **Row 1 is the congruity
  row**: it tries to produce a very close, but not identical, approximation of the
  Template palette. Exact identity would need classes not yet implemented,
  starting with the spread mechanism. Rows 2 to 12 use a range of recipe
  approaches, still under development (for the first version possibly the range
  already implemented for FrozenShapes).
- *Driver time:* rows are independent; **no bootstrap base**; the Template palette
  is supplied through `Inputs` (D2).
- *Row run time:* completely settled: the pair is fixed before any row runs.
  Frozen drawObjs are read from the Template palette (D3).
- The recipes do **not** read the Template palette; only the freeze needs it.
  Future species will have rows that read it for color comparisons.
- Applied **only to the unfrozen drawObjs**: see 8.7 (Q3).

**`FrozenShapesCookFineTuneKeepEV` [PROPOSED].** The pipeline of `FineTuneCookKeepEV`
plus a set of frozen drawObjs handled by 031. No bootstrap base and no
anchorPattern. A frozen drawObj keeps exactly its Template palette color. All its
stratgs are in the 5xx band or lower. Its consequences: the override layer needs a
**configurable reference palette** (D3); there is **no bootstrap row** and all 12
rows are independent and every row carries a freeze; no anchorPattern is in
effect; and the cook differs from today's (which throws unless an `AGHUE_PATTERN`
is bound, and `BroadCategoryType` has a single constant).

**`AGPatternCookComplemVariety` [PROPOSED].** The cook receives an input anchorPattern
(from the dialog's pair) and creates 12 recipes. Every row receives the same input
but may consume it differently: each row's anchorPattern is a function of the input
and that row's recipe approach, and the cook binds it as the row's `(AGAbstractPattern,
AG1 hueNum)` pair on 594. The feature document's illustration, for an input
`AnchorHueSet` of `(1,19,16,22)`: row 1 `(1,19,16,22)` verbatim; row 2
`(1,19,16,19)`; row 3 `(1,19,22,22)`; row 4 `(1,19,16,16)`; row 5 `(1,19,16,22)`
again. So rows may repeat and duplicates occur within a row.

**`FineTuneCookKeepEV` [PROPOSED], Explore.** "EV" is equal value: specifically
RGB luminance. It works **one drawObj at a time**, referring directly to the Template
palette. For each of the 12 rows a recipe either shifts the hueNum a small step,
changes saturation, or both. The one example given: if saturation is below a
threshold, shift the hueNum by one step and keep the same `fillOrderNumber`; if
above, keep the hueNum and pick a different ostDot in that hue with approximately
the same luminance. No anchorPattern is ever used, so the stratgs are in the 5xx
band or lower: probably a 5xx stratg that sets hues and certainly a 2xx stratg that
sets colors. Its data is entirely per-drawObj (the Template palette's ostDot, the
new hueNum, the new ostDot), so the existing machinery fits. It writes neither the
AG channel nor an anchorPattern-based hue channel, which is the "none in effect"
case (4.3). The Template palette is cycle-scoped, read-only reference data
(Chapter 7).

**`HopskotchPalettesCook` [PROPOSED], Explore.** A species may use **two saved
Template palettes from the same Template** (confirmed by the user, and described as
a very good approach for certain kinds of palette variations). From the user's
perspective it is another form of hopskotch, very different from stratg 920's. A
selection per drawObj between the two palettes is the idea; one conceivable
mechanism converts each palette to a `Proposal` on the OSTDOT channel and selects
with two parity-scoped `apply` calls, as 920 does with AG pools. That mechanism is
the assistant's inference only; the conversion does not exist, and `Proposal`'s
documentation describes entries "an inner Stratg actually wrote", a small semantic
mismatch. Its `CycleKind` has not been decided.

### 10.3 What this chapter deliberately leaves out

- A systematic taxonomy of species (postponed).
- The detailed recipes of rows 1 to 12 of any species other than the illustration
  above.
- The species chooser window and the species dialogs.
- Results of the paper stress test (Appendix B, to be added).

---

## Chapter 11. Decision log

Every entry has an identifier, a date, the decision, the rationale, the
alternatives rejected, and where it lives. "Carried" decisions (C1 and later)
come from the 112926 design document and are restated here so this document stands
alone. "D" decisions were made after it.

### 11.1 Decisions made after 112926

| ID | Date | Decision | Rationale | Rejected | Status |
|---|---|---|---|---|---|
| **D1** | Dec 1 | A row's `StratgSpec` carries the recipe `(AGAbstractPattern, AG1 hueNum)`; one new full stratg (594) synthesizes the row's hues through a shared pure rotation. | The pair is fixed before any row runs, so no run-time carrier is needed; the recipe stays in the spec and the row stays reproducible. | A to D (run-time carriers); a separate 930 producer stratg; synthetic names; a `NAMED_KEY` catalog of abstract patterns. | [DECIDED], 594 [CODE] |
| **D2** | Dec 2 | The Template palette reaches every row through a role-keyed, read-only `Inputs`; one engine entry point takes an `Inputs`; a small read-only reference-coloring interface; the run state is built from "reference given". | Serves a Template palette alone, with a bootstrap base, and two palettes; the Template palette is cycle-wide. | 031 carries the colors by value; the Template palette as `Inputs.base`; the Template palette in `RMatrixFacts`. | [DECIDED], not coded |
| **D3** | Dec 2 | The freeze reference role is a param of stratg 031. | The row stays reproducible from its spec; the driver can check the role is supplied. | | [DECIDED]; name and kind [OPEN] (Q4) |
| **D4** | Dec 2 | The AG1 hueNum param (`FIRST_ANCHOR_HUE`) is **user-facing 1 to 36**; `AGAbstractPattern` offsets stay code-facing 0 to 35. | `AnchorHueSet`, `AGHuePatterns`, `HueNumGUI` and `RunState` all use the user-facing convention at their boundaries; no manual +1. | A code-facing param. | [DECIDED], [CODE] |
| **D5** | Dec 3 | `CycleKind` has three kinds (`BOOTSTRAP_THEN_FREEZE`, `INDEPENDENT`, `INDEPENDENT_FREEZE`); it is a standalone enum that owns its contract data; the species' cook chooses the kind; the driver verifies it. | One family needs more than one kind; the cook declares, the driver verifies. | The family as owner; the catalog entry as owner; the driver as owner. | [DECIDED], not coded; field names [OPEN] (Q10) |
| **D6** | Dec 3 | A third family, **Explore**, is a miscellaneous mental-model group with **no family contract at all** (not even a loose one). `FineTuneCookKeepEV` and `HopskotchPalettesCook` belong to it. | These species do not fit the other two families and have little or nothing in common with one another. | Leaving them in an unassigned group. | [DECIDED] |

### 11.2 Withdrawn or superseded statements

| Statement | Withdrawn by |
|---|---|
| "Stratg 930 is a full stratg" (a separate pattern producer). | D1 (withdrawn Dec 1) |
| The synthetic-name grammar, and its cook-time registration or decode. | D1 |
| A family is "a contract (`CycleKind`) + a uniform input vocabulary". | D5, D6 |
| `CycleKind` has two values and is tied to a family. | D5 |
| "Every FrozenShapes species uses an anchorPattern." | The user's clarification of November 30 (the family is defined only by having a frozen set). |
| "Every row uses the input anchorPattern unchanged." | The same clarification (true only for anchorPattern-based FrozenShapes species, and then as one shared anchorPattern). |
| `FIRST_ANCHOR_HUE` is code-facing 0 to 35. | D4 |

### 11.3 Decisions carried from 112926

| ID | Decision | Tag |
|---|---|---|
| C1 | The variation count is always 12, a named constant; no count field on `VariationCycleSpec`. | [DECIDED] |
| C2 | Family assignment follows the user's mental model, not implementation similarity. | [DECIDED] |
| C3 | The pipeline layering: dialog, `BroadCategorySpec`, cook, `VariationCycleSpec`, driver, results, palettes. | [DECIDED] |
| C4 | The catalog is the single extension point; adding a goal is one registration step. | [DECIDED] |
| C5 | `variationGoalId` is an enum (species are compile-time classes). | [DECIDED] |
| C6 | The minimum catalog entry is `{variationGoalId, displayName, familyId, cook}`; other fields deferred. | [DECIDED] |
| C7 | `runCleanCycle(BroadCategorySpec, RMatrixFacts)` is the one path; raw overloads deleted. | [DECIDED] |
| C8 | The cook **declares** the execution contract and the driver **verifies** it. | [DECIDED] |
| C9 | Slot affinity: an input param rides the stratg domain whose work it parameterizes. | [DECIDED], revised (5.4) |
| C10 | Extraction follows the `FrozenShapesCategory.cook(BroadCategorySpec)` template. | [DECIDED] |
| C11 | Species are hand-built; automated assembly is deferred. | [DECIDED] |
| C12 | Synthesis mechanics are cross-family helpers, not family superclass members. | [DECIDED] |
| C13 | `Facts` is renamed `RMatrixFacts` (name only). | [DECIDED], [CODE] |
| C14 | `AGAbstractPattern` is a rotatable cookie-cutter with `offsets[0] == 0`. | [DECIDED], [CODE] |
| C15 | AG1 is the key of the pair by implementation convention. | [DECIDED] |
| C16 | Consumption of inputs is species-defined and per row. | [DECIDED] |
| C17 | Freeze runs last and is an override at materialization. | [DECIDED], [CODE] |
| C18 | A row binds 594 or 555, never both. | convention, not enforced [CODE] |

---

## Chapter 12. Open-questions register

Every question below is **[OPEN]**. "Where" names the chapters that depend on the
answer. "Lean" is the assistant's inclination, not a decision; a blank means there
is no lean yet. Questions Q1 to Q5 are the five that most affect the architecture.
Q6 and Q7 came out of a first draft of a paper walk-through of
`FineTuneCookKeepEV` and from the Explore decision; they are **unconfirmed** until
the stress test is complete.

### 12.1 The five questions that most affect the architecture

| ID | Question | Why it matters | Where | Candidates and lean |
|---|---|---|---|---|
| **Q1** | **What does `BroadCategorySpec` store for each species?** The Template identity (so the driver can load the Template palette and validate its type and shape count); the frozen set (which is used twice, by the analyzer and by 031, and should have **one** source); the dialog's pair; whether the color direction (`AnchorPatternLevel`) is kept for provenance; how a stale result is invalidated when the user changes the Template, the frozen set or the color direction after the analysis. Also: what the **input-side** vocabulary for the anchorPattern pair looks like (a pair bound onto a 594 spec in the template, or another form), and whether FrozenShapes and AGPattern keep any loose shared vocabulary at all. | It is the dialog-to-cook interface and decides what the cook can validate. | 3, 5.4, 6.3, 8.6 | The pair bound directly on a 594 `StratgSpec` in the sparse template would follow slot affinity; no lean on the rest. |
| **Q2** | **The "D1 cook" decision and the cook-time object mechanism.** Whether and how the cook calls the rotation helper (to validate, preview or build the dialog AGHuePattern), and how a cook-time object (for example the analyzer's result) is passed from the dialog to the cook. | Decides whether the cook depends on the synthesis code and how the dialog hands over its result. | 6.6, 8.4 | Both deferred until after the TuneUp sketch, which is now complete. For TuneUp the pair is identical in all rows, so the cook calling the helper is optional. |
| **Q3** | **The AG of frozen drawObjs and "apply the pattern only to the unfrozen drawObjs".** 031 runs last, so the AG and hue stratgs cannot see the frozen flags. | Could change the contract of 921/920 and 594, or the cook's binding. | 4.2, 8.7 | Bind the frozen set into the AG and hue stratgs at cook time, or keep assigning AGs to all drawObjs and accept meaningless AGs for the frozen ones. The user's assumption that the AG of a frozen drawObj is undefined is unverified. |
| **Q4** | **The 031 freeze reference role param** (name and kind), and whether it should be a **general "input role" param kind** usable by any stratg that reads a reference palette. | D3 decided that the role is a param of 031. Other stratgs that read a Template palette must also name which input they read. | 5.1, 7.4 | One general role-name param kind (raised by the draft walk-through) versus a role fixed per stratg. |
| **Q5** | **Does `VariationResult` record the anchorPattern in effect, or an explicit "none in effect"?** And how. | A palette-based species has no anchorPattern; "none" must be distinguishable from "not recorded". | 8.8, 10 | A field on `VariationResult`; or derived from the spec. No lean. |

### 12.2 Other questions

| ID | Question | Where | Candidates and lean |
|---|---|---|---|
| **Q6** | **Where are the required `Inputs` roles declared?** Nothing says a species requires a Template palette, so a missing one fails only when read. | 7.6, 9.4 | On `CycleKind`'s contract data, or on `VariationCycleSpec`. (Raised by the draft walk-through; unconfirmed.) |
| **Q7** | **Consequences of the Explore family** (D6): the `BroadCategoryType` constants (`EXPLORE` and `AGPATTERN` beside `FROZEN_SHAPES`), whether `BroadCategoryType` or `VariationGoal`'s `familyId` is the family identifier, the shape of an Explore species' `BroadCategorySpec` (each species defines its own), how the goal-picker presents a miscellaneous group, and which checks a cook makes that the spec is its own. | 6.2, 6.4, 6.5 | No family base class for Explore (inferred from D6). |
| **Q8** | **Naming of Explore species.** The convention is a family prefix (`FrozenShapesCook*`, `AGPatternCook*`). The user's names `FineTuneCookKeepEV` and `HopskotchPalettesCook` have none. | 2.4 | Keep the user's names; or an `ExploreCook*` prefix. No lean. |
| **Q9** | **`AnchorPatternLevel` semantics.** The continuum in 112926 is parked; the TuneUp use (radio buttons: analogous, complementary or triadic) is a related but different use. | 8.9 | Level maps to a representative set of `AGAbstractPattern`s (parked). |
| **Q10** | **The field names of the `CycleKind` contract data.** | 6.7 | Illustrative only: bootstrap row, freeze applies (none, all, after bootstrap). |
| **Q11** | **The name of the read-only reference-coloring interface**, and what it must expose (an ostDot, an AG and a hue by drawObj id; whether a hue is derivable from a Template palette's ostDot). | 7.2 | `VariationResult` already fits; a Template-palette adapter would implement the same interface. |
| **Q12** | **Analyzer output form for TuneUp:** an `AGHuePattern` decomposed at key AG1 (no decompose method exists today) or the pair directly; formal adoption of the name "best-fit AGHuePattern"; a round-trip test. | 8.6 | Either; the user says every row anchorPattern in the sketch can be expressed as a pair. |
| **Q13** | **Where the FrozenSet is selected** (inside each species' dialog, or in a family-level step before the species is chosen). In TuneUp it is selected inside the species dialog, after the Template. | 10.2 | |
| **Q14** | **The recipes of rows 1 to 12** and the shape of a recipe row (`RecipeRow`), including the TuneUp congruity row (for example, whether it uses each drawObj's `defaultAG` from the facts with no variation). | 6.8, 10.2 | Per-row explicit pair (decided for the carrier); the rest open. |
| **Q15** | **Can the user see or edit the analyzer's result**, and how may the analyzer use the RelationMatrix in effect (AG numbers carry meaning through `defaultAG` and `agPref`)? | 8.6 | |
| **Q16** | **The goal-picker and species chooser.** Flat or family-grouped list; a params panel per family; the assumed new menu item in the "3)SmartPic" menu of `CreateSmartPicFrame`. | 6.5, 9.2 | |
| **Q17** | **Spread integration.** A zone around each AG's central hue; `spreadLocation` in `[-1, +1]`. | 14 | Forward compatibility only. |
| **Q18** | **Test coverage plan** for the proposed classes. | 13 | Decided at implementation. |
| **Q19** | **Species definitions are uneven;** the species taxonomy is postponed. Open in particular: the `CycleKind` of `HopskotchPalettesCook`, and the details of `FineTuneCookKeepEV`. | 10 | The stress test is intended to improve this. |
| **Q20** | **Where the equal-value (luminance) computation lives** and whether stratgs and the reference-coloring interface can reach it. | 10.2 | |
| **Q21** | **Enforcing "594 or 555, never both"** in a row. Today it is a convention. | 4.2 | Enforce in the driver verification, or leave as a convention. |

### 12.3 Questions closed since 112926

| Old question | Closed by |
|---|---|
| Synthetic-name resolution | D1 (names retired) |
| `ParamKind` for the abstract pattern | `AG_ABSTRACT_PATTERN`, bound by value [CODE] |
| 930's runtime role (carrier-only or real) | D1 (594 is a full stratg; no 930) |
| Who owns `CycleKind` | D5 |
| Where the Template palette lives | D2 |
| Hue numbering of the AG1 param | D4 |
| Where a family-less species goes | D6 |

---

## Chapter 13. Implementation sequencing and status

### 13.1 What is coded, what is not

| Item | Status |
|---|---|
| `BroadCategorySpec`, `PartialGoalSpec`, `ArtisticGoalSpec`, `StratgSpec` | [CODE] |
| `BroadCategoryType` (one constant), `PartialGoalType`, `Phase`, `Channel`, `StratgType`, `StratgParam`, `ParamKind` | [CODE] |
| `Stratg`, `StratgResolver`, stratgs 921, 920, 555, 255, 031 | [CODE] |
| Stratg 594, `AGAbstractPattern`, `AG_ABSTRACT_PATTERN`, `ABSTRACT_PATTERN`, `FIRST_ANCHOR_HUE`, and their tests | [CODE] |
| `FrozenShapesCategory` (the one cook), `VariationDriver`, `ColorChangeEngine`, `VariationPaletteExtractor.runCleanCycle` (raw overloads) | [CODE] |
| `StratgContext`, `Inputs` (base only), `NestedRunner`, `RMatrixFacts` | [CODE] |
| `RunState`, `VariationRunState`, `RecordingRunState`, `Proposal`, `VariationResult` | [CODE] |
| `VariationCycleSpec`, `CycleKind` (three kinds, contract data) | [DECIDED], not coded |
| `VariationGoal`, `variationGoalId`, the catalog, `VariationGoalCook` | [DECIDED], not coded |
| `runCleanCycle(BroadCategorySpec, RMatrixFacts)` as the one path | [DECIDED], not coded |
| Role-keyed read-only `Inputs`, the reference-coloring interface, the Template-palette adapter, the single engine entry point | [DECIDED] (D2), not coded |
| The 031 freeze reference role param | [DECIDED] (D3), name and kind [OPEN] |
| The Explore family and its `BroadCategoryType` constant | [DECIDED] (D6); the constant [PROPOSED] |
| `HuepatternAnalyzer`, `AnchorPatternLevel`, `HuePattern` | [PROPOSED] |
| A per-family cook base class (FrozenShapes, AGPattern) | [PROPOSED] |
| Species chooser window, species dialogs | outside this document |

### 13.2 The sequence agreed in 112926 [DECIDED]

1. `VariationCycleSpec` + `CycleKind` + driver dispatch and verification.
2. `variationGoalId` (enum) + the catalog; rename the existing cook to
   `FrozenShapesCookQuadraticVariety`.
3. `runCleanCycle(BroadCategorySpec, RMatrixFacts)` wiring; delete the raw
   overloads; migrate callers and tests.
4. The goal-picker UI.
5. A Complem species + `AGAbstractPattern` + synthetic naming.
6. The AGPattern family (two species).

**Rationale for the order:** contract types first, because everything downstream
depends on them; identity and the catalog next (small and mechanical, they unblock
the wiring); the wiring third, since it consumes both; the goal-picker once the
backend seams are stable; a second FrozenShapes species proves the extensibility
story before the AGPattern family, the richest consumer, arrives last. Each step
ships runnable code and none blocks on an undecided question.

### 13.3 Amendments proposed in this baseline [PROPOSED]

| Change | Reason |
|---|---|
| Step 1 now includes the third kind (`INDEPENDENT_FREEZE`) and the contract data of the enum. | D5. |
| Step 2 also adds the family constants (`EXPLORE`, `AGPATTERN`) to `BroadCategoryType`, or settles the family identifier. | D6 and Q7. |
| A new step between 2 and 3 (or alongside 3): generalize `Inputs`, build the run state from "reference given", give the engine one entry point, and add the 031 role param. | D2 and D3. A prerequisite for `FrozenShapesCookTuneUp` and for every Template-palette species. |
| Step 5 loses "synthetic naming". `AGAbstractPattern` and 594 are already coded. | D1. |
| A step for `FrozenShapesCookTuneUp` and its analysis classes after the generalization of `Inputs`. | The sketch is complete. |
| Species that are only outlined (including the Explore species) wait for their definitions. | Q19. |

---

## Chapter 14. Forward compatibility

*Tag: [PROPOSED] or noted, recorded but not designed.*

- **Spreads and `spreadLocation`.** Each AG's central hue may get a **spread**, a
  zone with clockwise and counter-clockwise limits (for example plus or minus 2
  steps: central hue 20 gives a spread of 18 to 22). `ShapeColorPrefs.spreadLocation`
  lies in `[-1.0, +1.0]` and positions a drawObj's hue inside its AG's spread:
  -1 is the counter-clockwise limit, +1 the clockwise limit and 0 the central hue.
  Today's behavior is effectively all zeros. Future 550-range stratgs will consume
  spread vocabulary. The param mechanism has headroom (new `StratgParam`s on the
  relevant carrier). Once spreads exist, a hue pattern and an anchorPattern differ
  in general, and an anchorPattern can no longer be read back from hues. Exact
  identity with a Template palette in the congruity row would also need spreads.
- **`HueNumGUI` and hue-number conventions.** The two conventions are managed by a
  warning-flag convention and by comments, tests and vocabulary. They are not
  captured by the type system.
- **Automated species assembly.** Deferred. All species are hand-built (fewer than
  ten initially, FrozenShapes the biggest family). **Rationale:** each species is a
  design artifact, and hand-built recipes are how the design space gets explored;
  automation is premature until recipe-row shapes stabilize. A per-row explicit
  `(AGAbstractPattern, AG1 hueNum)` pair is the first plausible candidate for a
  data-driven recipe.
- **Re-keying.** A treatment that re-keys an `AGHuePattern` at another AG might
  later be written; it is not under development (8.6).
- **A single row with two anchorPatterns at once.** Theoretically possible in
  far-future pipelines; excluded from this design.
- **User-authored goals.** Cannot exist (goals are code); a string key could be
  introduced alongside `variationGoalId` later.
- **Species taxonomy.** A systematic taxonomy document is postponed until the
  species are better defined.
- **Stress test.** Planned paper walk-throughs of the outline species through the
  four moments will be reported in Appendix B, which does not yet exist.

---

## Appendix A. Supersession map of the 112926 design document

The 112926 document is **unchanged** and remains the historical record. For each of
its sections this table gives what happened to it and where the current content is.

| 112926 section | Fate | Current location |
|---|---|---|
| 1. The feature and the user's goals | Carried, shortened; Explore added | Chapter 1 |
| 2. Terminology: Family | **Superseded** (a family is no longer a contract plus a uniform input vocabulary) | 2.2, 6.2, 6.3, D5, D6 |
| 2. Terminology: Species, Cook, Recipe | Carried | 2.2, 6.1 |
| 2. Terminology: Naming | Carried; Explore naming open | 2.4, Q8 |
| 2. Terminology: hueNum, Facts | Carried; hue-number conventions clarified (D4) | 2.3, 8.1, 8.3 |
| 3. Pipeline | Carried | 3.1 |
| 3. The seam exists and is bypassed | Carried; updated | 3.2, 9.1 |
| 3. `CycleKind` table (two kinds, family column) | **Superseded** by D5 | 6.7, 11.1 |
| 4. Execution contract | Carried; 594 added | Chapter 4 |
| 5.1 Where params live | Carried; the new kind and params added | 5.1 |
| 5.2 The input spec is a sparse template | Carried | 5.3 |
| 5.3 Slot affinity | Carried; **revised** (the 9xx/930 slot for pattern vocabulary is superseded by D1) | 5.4 |
| 5.4 Extraction | Carried | 5.5 |
| 5.5 Adding vocabulary | Carried; generalized to adding a stratg | 5.6 |
| 6. `AGAbstractPattern` and synthetic `AGHuePattern`s: the concept | Carried; **implemented** | 8.2 |
| 6.1 Synthetic-name grammar | **Superseded** by D1 (the spec carries the recipe by value) | 8.4, 11.2 |
| 6.2 Resolution mechanism (cook-time registration or decode) | **Closed by D1** (no names to resolve) | 8.4, 12.3 |
| 6.3 `ParamKind` for `ABSTRACT_PATTERN` | **Answered:** the new kind `AG_ABSTRACT_PATTERN`, by value [CODE] | 5.1, 12.3 |
| 7.1 Interface shape and the family base class | Carried; the family base is now thin and optional, absent for Explore | 6.4, 6.6 |
| 7.2 Consumption rule | Carried | 6.3 |
| 7.3 The AGPattern cook's job | Carried; each row's pair is bound on 594 | 6.8, 10.2 |
| 7.4 Recipe-row treatment expression | **Partly answered** (an explicit pair per row); the shape of a recipe row remains open | 6.8, Q14 |
| 7.5 Driver verification | Carried; **revised** to be driven by `CycleKind` contract data | 9.4 |
| 8.1 FrozenShapes (`BOOTSTRAP_THEN_FREEZE`) | **Revised:** a family is defined only by having a frozen set; the kind belongs to the species | 6.2, 10 |
| 8.2 AGPattern and the new 930 `StratgType` | **Superseded** by D1 and 594 | 8.4 |
| 9. `AnchorPatternLevel` (parked) | Carried as parked; a related dialog-time class is proposed for TuneUp | 8.6, 8.9 |
| 10. Catalog and `variationGoalId` | Carried; the family identifier extended for Explore | 6.5 |
| 11. `runCleanCycle` transition | Carried | 9.2 |
| 12. Open questions, item 1 (name resolution) | Closed by D1 | 12.3 |
| 12. item 2 (`ParamKind` for the abstract pattern) | Closed | 12.3 |
| 12. item 3 (row-treatment expression) | Partly answered; recipe row shape open | Q14 |
| 12. item 4 (930's runtime role) | Closed by D1 | 12.3 |
| 12. item 5 (`AnchorPatternLevel` semantics) | Open, parked | Q9 |
| 12. item 6 (goal-picker UI) | Open | Q16 |
| 12. item 7 (spreads integration) | Future | Q17, Chapter 14 |
| 12. item 8 (test coverage) | Open, discretionary | Q18 |
| 13. Forward-compatibility notes | Carried | Chapter 14 |
| 14. Agreed implementation sequencing | Carried; amendments proposed | 13.2, 13.3 |
| 15. Corrections captured during analysis | Carried; item 4's "930 slot" wording superseded by D1 | 5.7 |

---

## Appendix C. Evidence index

### C.1 Source files read for statements tagged [CODE]

Files were read during the sessions of December 1 to 3, 2026. Line numbers quoted
from the analysis document may have drifted.

| File (package `com.csurf.variationmodule.varyengine...`) | What it supports |
|---|---|
| `model/StratgType.java` | stratg ids, phases, required and optional params, 594's schema |
| `model/StratgParam.java`, `model/ParamKind.java` | the param vocabulary, the six kinds, `FIRST_ANCHOR_HUE` documented as user-facing 1 to 36 |
| `model/StratgSpec.java` | typed binding, `checkDeclared`, `isFullySpecified`, by-value `AGAbstractPattern` accessors |
| `model/BroadCategorySpec.java`, `model/BroadCategoryType.java` | the sparse template, `copyForCooking()`, the single `FROZEN_SHAPES` constant |
| `model/PartialGoalSpec.java`, `model/PartialGoalType.java`, `model/Phase.java` | phase confinement, PG2, PG3, PG4, PG1A |
| `model/ArtisticGoalSpec.java` | a row recipe; authoring order versus id order |
| `model/FrozenShapesCategory.java` | today's cook: extraction, the `AGHUE_PATTERN` requirement, the row recipe, the freeze structure |
| `model/ColorChangeEngine.java` | descending id order, the two `execute` overloads, materialization |
| `model/VariationDriver.java` | the hard-coded bootstrap-then-freeze flow |
| `model/Inputs.java`, `model/StratgContext.java`, `model/NestedRunner.java`, `model/RMatrixFacts.java` | the current inputs, the context, nested runs, the facts |
| `model/RunState.java`, `model/Channel.java` | channels AG, HUE, OSTDOT; `apply`; freeze flags are not a channel |
| `model/Proposal.java`, `model/VariationResult.java` | the records |
| `model/AGAbstractPattern.java` and `pkgVariationModule.AGAbstractPatternTest` | 8.2 |
| `model/stratgs/SyntheticAGHuePatternAssigner.java`, `model/stratgs/StratgResolver.java`, `pkgVariationModule.SyntheticAGHuePatternAssignerTest` | 4.4 |
| `model/stratgs/FreezeShapesStratg.java` | 031 behavior (exactly one of `FROZEN_SET` or `FROZEN_SHAPES`; not nestable) |
| `controller/VariationPaletteExtractor.java` | the raw-argument `runCleanCycle` overloads |
| `com.csurf.ostwald.domainmonotri.model.HueNumGUI` | the two hue conventions, `circularAddOrSubtract`, the lack of a range check in the factory |

### C.2 Documents

| Document | Used for |
|---|---|
| `112926_v0M_SWE-2_VariationGoal_architecture_Design_prelim1.md` | the superseded design; Appendix A |
| `112926_v0M_SWE-2_VariationGoal_feature_architecture_prelim1.md` | the user's goals and the AGPattern illustration |
| `113026_v0M_SONNET_Run-time_AnchorPattern_Analysis_prelim1.md` | decisions D1 to D5, the TuneUp sketch, the FineTune and Hopskotch descriptions, alternatives A to H |
| `120326_v0M_SONNET_VariationGoal_Spec_roles_and_flow.md` | the novice guide; its glossary is the longer vocabulary |

### C.3 Statements not re-verified against the code

These are tagged [CODE] above only because the cited source states them; they were
not read again in the session that wrote this document:

- The engine tolerates species that skip the AG and hue channels (the "none in
  effect" case); cited by the analysis document as Section 9.6.
- `PureCore.compute(facts, params)` receives no run state, base, flags or runner
  (`PureCore.java:9-13`).
- `FrozenShapesCategory` line numbers for the `AGHUE_PATTERN` requirement
  (107 to 112) and the freeze structure (207 to 215).
- `AGHuePatterns` validates "anchorHues entries must be 1..36" and `AnchorHueSet`
  rejects 0; `AGHuePatternDoc` documents its hues as 1..36.
- The per-stratg assignment of `CONTROL_LEVEL`, `FIRST_PREF_LEVEL` and
  `SECOND_PREF_LEVEL` (5.1).
- `DefaultNestedRunner` is bound to the same `Inputs` (7.1).

### C.4 Not included on purpose

Appendix B (the results of the species stress test) is **intentionally absent**.
It will be written after the planned paper walk-throughs.

*End of document.*
