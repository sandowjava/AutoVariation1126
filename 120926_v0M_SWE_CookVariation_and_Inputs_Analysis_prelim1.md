# Cook Variation and Inputs: Design Analysis, preliminary 1

**File:** `120926_v0M_SWE_CookVariation_and_Inputs_Analysis_prelim1.md`
**Date:** December 9, 2026
**Companion documents:**
- `120326_v0M_SONNET_VariationGoal_Design_v1baseline.md` (the design baseline;
  this document extends it — it does not supersede it)
- `120626_v0M_SWE_Reify_SmartPicContext_Analysis_prelim1.md` (the SmartPicContext
  reification; D-CTX-4 records SmartPicContext as materializer of cook inputs)

---

## 1. Purpose

Design plan for encapsulating **cook variation**: species variation is cook
variation, and input variation is a derivative aspect of it — each species cook
defines its own inputs. This document records the vocabulary, the channel
taxonomy, and the decisions reached on the `Cook` interface and the cook-input
mechanism. The load-bearing invariant (baseline D1, rules R8/C8): **the 12
recipes are always decided at cook time, before row run time; variations are
never created at driver time.**

---

## 2. Terminology (user-approved)

| Term | Meaning |
|---|---|
| **CookSpeciesInputs** | Role-keyed, read-only bag of **materialized dialog-time objects** consumed by the species cook at cook time. Preferred over `CookInputs` for clarity against row-run inputs. |
| **Row-run inputs** | The members of the `Inputs` bag (D2): named read-only reference objects a stratg reads at row run time, supplied by the driver. |
| **Input color-schematic** | Umbrella label for the heterogeneous member types a row-run input may be (palette, anchorPattern instance, RelationMatrix instance, bootstrap base). Accepted as best available compromise; per-member-type names deferred. |
| **Row recipe ingredient** | Umbrella term for everything a row consumes at row run time = bound `StratgSpec` params + row-run inputs + RMatrixFacts. |
| **Bound param** | A recipe value carried inside a `StratgSpec` — fixed at cook time, read by the stratg at row run time. |
| **RMatrixFacts** | The always-present per-drawObj facts channel (`defaultAG`, `agPref`, `valueTarget`...). The generic word "facts" is **prohibited** — always write `RMatrixFacts`/`rMatrixFacts`. |
| **"input role"** | **Rejected** — too generic; suggests nothing definite. Use "input color-schematic" (umbrella) or the concrete member name. |

**Key principle:** the CookSpeciesInputs vs row-run input distinction is about
**consumer and moment, not about the data**. The same source object (e.g. the
Template palette, an anchorPattern) can legitimately appear in either channel —
or both — depending on who reads it and when.

**Member-type vs channel axis:** the umbrella label names the *function* (what
rows treat the member as). Each declared member may also be role-typed —
`TEMPLATE_PALETTE` is palette-typed, an anchorPattern member is
schematic-typed — so concrete members get concrete names without overloading
the umbrella. (Per-member-type naming deferred.)

---

## 3. The input channel taxonomy

| Channel | Moment | Consumer | Mechanism |
|---|---|---|---|
| Recipe values (bound params) | dialog → cook → row run | stratgs | `ParamKind` bindings inside `StratgSpec` |
| **CookSpeciesInputs** | dialog → cook | the species cook | role-keyed bag of materialized objects (this design) |
| Row-run inputs | driver → row run | stratgs + freeze | role-keyed `Inputs` bag (D2), filled by driver |
| RMatrixFacts | row run | stratgs | `RMatrixFacts` adapter — always present |

A row-run input is **named by the spec** via a bound param whose value is a
name (D3 is the prototype: 031's spec names which Inputs member it reads). The
fetch at row run time: param holds name → `execute` looks up name in `Inputs` →
read-only object. Same indirection as `NAMED_KEY` params, different store:
catalog is static engine-side; `Inputs` is built per cycle by the driver.

**The desk/pantry analogy (accepted):** `CookSpeciesInputs` are ingredients on
the recipe-writer's desk — consumed while composing the 12 cards, never
entering the kitchen. Row-run inputs are the pantry — stocked by the driver
before row 1 (bootstrap base restocked after row 1). A desk object that rows
also need requires a **second delivery**: declared on the cycle and re-filled
into `Inputs` — two deliveries, not one object traveling.

**Does a CookSpeciesInputs palette always become a row-run input? No** — three
cases:
- **Desk-only:** cook reads it to derive recipe values (baked into bound params); never reaches rows.
- **Desk + pantry:** cook reads it *and* rows read it — declared on the cycle, filled at driver time.
- **Manufactured, then pantry:** cook *produces* palettes (e.g. from a RelationMatrix array); they travel to `Inputs` as produced role data inside `VariationCycleSpec`.

---

## 4. The Cook interface

```java
interface VariationGoalCook {
    VariationCycleSpec cook(BroadCategorySpec spec, CookSpeciesInputs inputs);
}
```

- **Uniform signature for all species** — species variation lives in declared
  roles, never in signatures; the catalog invokes identically for a
  facts-only species (empty bag) and a multi-palette Explore species.
- **Rejected:** `processInputs(Object…)`/`Map<String,Object>` (kitchen-sink,
  no declared vocabulary, no boundary check); per-species generics
  `VariationGoalCook<I>` (catalog cannot honor the type parameter).
- **A cook loads nothing** — cooks receive materialized objects; no IO inside
  a cook. Sibling rule to "a cook runs nothing"; keeps `cook(spec, inputs)` a
  pure function, testable with hand-built bags.
- **`VariationCycleSpec` shape:** `{CycleKind kind, List<ArtisticGoalSpec> rows,
  Set<InputRole> requiredInputs, Map<InputRole, ReferenceColoring>
  producedColorings}` — required row-run inputs declared by the cook (answers
  baseline Q6: declared on `VariationCycleSpec`, not `CycleKind`, because role
  needs are species-defined while kind is species-agnostic); produced
  colorings bound by value.

**C16 extended upward:** "consumption stays species-defined and per row"
becomes "**acceptance is species-defined and per cook, declared as the role
set; consumption stays species-defined and per cook and per row,
encapsulated.**" The declared role set is where acceptance lives —
machine-checkable data, not folklore.

---

## 5. BroadCategorySpec = identities/values only; CookSpeciesInputs = objects

The criterion: *"can this be written down as pure data and re-materialized
deterministically?"*

- **Spec (data):** small immutable values (frozen drawObj ids, color-direction
  choice, `AGAbstractPattern`, AG1 hueNum) and serializable identities
  (Template file name, palette source names, AGprefs file names, catalog keys).
- **Bag (resources):** loaded Templates/palettes, `RelationMatrix` façades,
  object-heavy dialog-time artifacts.

Consequences: `copyForCooking()` stays trivial; spec is serializable,
inspectable, testable; driver re-materializes identities fresh (authoritative
file load — stale-safety); boundary coherence check possible (loaded object ↔
named file). Double materialization (dialog for cook, driver for rows) is a
correctness feature, not just a cost.

**Data-shaped results ride the spec:** the analyzer's best-fit AGHuePattern is
a name + four hueNums → bound spec values (partially answers baseline Q2).

---

## 6. Decisions

- **D-COOK-1 (accepted, Dec 8 2026):** `CookSpeciesInputs` is a role-keyed,
  read-only bag of materialized dialog-time objects; name preferred over
  `CookInputs`. Consumed only by the cook; never reaches the engine.
- **D-COOK-2 (accepted, Dec 9 2026):** Cook signature is
  `cook(BroadCategorySpec, CookSpeciesInputs)`.
- **D-COOK-3 (accepted, Dec 9 2026):** `BroadCategorySpec` carries
  identities/values only; `CookSpeciesInputs` carries materialized objects
  (spec purity).
- **D-COOK-4 (accepted, Dec 9 2026):** One shared role vocabulary for
  `CookSpeciesInputs` members and `Inputs` members — the same source can
  legitimately play both roles.
- **D-COOK-5 (accepted, Dec 9 2026):** The species' declared cook-input role
  set (required ∪ optional) lives on the **`VariationGoal` enum constant** —
  mirrors `StratgType` (enum constants carry declared param sets) and
  `BroadCategoryType` (enum carrying a small payload); compile-time contract
  completeness; reachable from `variationGoalId` alone by dialog, boundary
  checker, and goal-picker. Verified: `variationGoalId` is a decided enum
  (baseline §6.5/C5), not yet coded — contract fields shape the enum from day
  one.
- **D-COOK-6 (accepted, Dec 8 2026):** Terminology per §2 — `CookSpeciesInputs`,
  "row-run inputs", "input color-schematic" umbrella, "row recipe ingredient"
  umbrella, "input role" rejected, "facts" prohibited in favor of
  `RMatrixFacts`.
- **D-CTX-4 (cross-ref):** `SmartPicContext` is the materializer/supplier of
  cook inputs — recorded in the SmartPicContext analysis doc.

## 7. Consequences for the baseline

- **Q1 (dialog input representation):** substantially answered —
  `BroadCategorySpec` stores identities + values; objects ride
  `CookSpeciesInputs`.
- **Q2 (cook-time object mechanism):** partially answered — data-shaped
  results ride the spec as bound values; resource-like objects ride the bag.
- **Q6 (required Inputs roles):** answered — declared by the cook on
  `VariationCycleSpec`; driver verifies at dispatch (same declare-then-verify
  as `CycleKind`).
- **Q19 (uneven species definitions):** largely answered — species definitions
  declare their input contract via the enum's role set.
- **Implementation sequencing:** `CookSpeciesInputs` + role vocabulary is a
  sibling to the planned `Inputs` generalization (baseline §13.3) — same
  pattern, one moment earlier.

## 8. Open questions

- **O1:** `VariationCycleSpec.producedColorings` final shape (role-keyed map
  of reference colorings bound by value — recommended; confirm).
- **O2:** Driver fill sources: spec identities + fresh load (recommended) vs
  carried-forward bag objects. Fill sources are: file identity → fresh load;
  produced colorings → cycle spec; bootstrap base → row-1 result.
- **O3:** Palette array representation for Explore (ordered member names vs
  list-typed member).
- **O4:** Param kind for naming Inputs members on `StratgSpec`s (Q4
  generalized — name/typing details).
- **O5:** Q2 residual — analyzer result binding form (name vs decomposed pair).
- **O6:** Whether `RelationMatrix` is a required cook-input role for TuneUp
  (depends on whether the analyzer reads it — open in the species sketch).
- **O7:** Where the cook-input role enum type lives and its name
  (`CookInputRole`? shared `InputRole`?).
