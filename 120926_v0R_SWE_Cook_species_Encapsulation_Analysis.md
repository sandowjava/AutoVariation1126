# Cook Species Encapsulation: Analysis

**File:** `120926_v0R_SWE_Cook_species_Encapsulation_Analysis.md`
**Date:** December 9, 2026
**Status:** Analysis record of the Dec 8–9 design discussion; decisions
confirmed by the user.
**Companion documents:**
- `120926_v0R_SWE_Cook_species_Implementation_Plan.md` (the plan this analysis
  grounds)
- `120326_v0M_SONNET_VariationGoal_Design_v1baseline.md` (the design baseline)
- `120626_v0M_SWE_Reify_SmartPicContext_Analysis_prelim1.md` (SmartPicContext;
  D-CTX-4 = materializer of cook inputs)
- `120926_v0M_SWE_CookVariation_and_Inputs_Analysis_prelim1.md` (earlier
  compact record of the same decisions)

---

## 1. The problem and the invariant

Design task: encapsulate **cook variation**. Species variation *is* cook
variation; input variation is a derivative aspect of it — each species cook
defines its own inputs. The range of inputs different cooks may use includes
the Template instance and `RelationMatrix` instance (always, in the broader
input range), arrays of palettes and arrays of `RelationMatrix` instances
(Explore species especially; FrozenShapes species possibly), and
anchorPattern-related values.

The load-bearing invariant (baseline D1, rules R8/C8): **the 12 recipes are
always decided at cook time, before row run time; variations are never created
at driver time.** The driver sequences and supplies; the cook is the only
creative moment.

The design question: what is the dialog→cook data contract when different
species need wildly different input vocabularies — and can a generic mechanism
(`processInputs`, generics) express it cleanly?

## 2. Vocabulary (user-approved, binding)

| Term | Meaning |
|---|---|
| **CookSpeciesInputs** | Role-keyed, read-only bag of **materialized dialog-time objects** consumed by the species cook at cook time. Preferred over `CookInputs` for clarity against row-run inputs. |
| **Row-run inputs** | Members of the `Inputs` bag (D2): named read-only reference objects a stratg reads at row run time, supplied by the driver. |
| **Input color-schematic** | Umbrella label for the heterogeneous member types a row-run input may be (palette, anchorPattern, `RelationMatrix`, bootstrap base). Compromise label; per-member-type names deferred. |
| **Row recipe ingredient** | Umbrella for everything a row consumes at row run time = bound `StratgSpec` params + row-run inputs + `RMatrixFacts`. |
| **Bound param** | Recipe value inside a `StratgSpec` — fixed at cook time, read at row run time. |
| **RMatrixFacts** | The always-present per-drawObj facts channel. The bare word "facts" is **prohibited**. |
| **"input role"** | **Rejected** — too generic. |
| **Desk / pantry** | Accepted analogy: `CookSpeciesInputs` = ingredients on the recipe-writer's desk (consumed while composing the 12 cards, never entering the kitchen); row-run inputs = the pantry (stocked by the driver before row 1; bootstrap base restocked after row 1). |

**Key principle (user-affirmed):** the CookSpeciesInputs vs row-run input
distinction is about **consumer and moment, not about the data**. The same
source object can appear in either channel — or both. A desk object that rows
also need requires a **second delivery**: declared on the cycle spec and
re-filled into `Inputs`.

## 3. The channel taxonomy

| Channel | Moment | Consumer | Mechanism |
|---|---|---|---|
| Recipe values (bound params) | dialog → cook → row run | stratgs | `ParamKind` bindings inside `StratgSpec` |
| **CookSpeciesInputs** | dialog → cook | the species cook | role-keyed bag of materialized objects |
| Row-run inputs | driver → row run | stratgs + freeze | role-keyed `Inputs` (D2), filled by driver |
| RMatrixFacts | row run | stratgs | `RMatrixFacts` adapter — always present |

### "Named by the spec" — the three-site declaration chain

A row-run input member is **named by a bound param** on a `StratgSpec` (D3 is
the prototype: 031's spec names which member it reads — `BASE` for
QuadraticVariety, `TEMPLATE_PALETTE` for TuneUp). The chain:

1. **Per-row:** the param binding the name — written at cook time.
2. **Per-cycle:** `requiredInputs` on `VariationCycleSpec` — declared by the
   cook.
3. **Per-fill:** the `Inputs` bag — stocked by the driver; every declared
   member must be fillable, every param-named read must resolve.

Same indirection as `NAMED_KEY` params (`AGHUE_PATTERN` → `AGHuePatterns.get`)
— but the store differs: the catalog is static engine-side; `Inputs` is built
per cycle by the driver. **"Resolved at row run time" ≠ "row-run input"** —
`NAMED_KEY` resolution is param-bound, not a bag member. `RMatrixFacts` is a
separate always-on channel, not a bag member either.

### Does a CookSpeciesInputs palette always become a row-run input? No

- **Desk-only:** cook reads it to derive recipe values; never reaches rows.
- **Desk + pantry:** cook reads it *and* rows read it (declared, re-filled).
- **Manufactured, then pantry:** cook *produces* palettes (e.g. from a
  `RelationMatrix` array); they ride `VariationCycleSpec.producedColorings`.

## 4. The Cook interface — alternatives considered

```java
interface VariationGoalCook {
    VariationCycleSpec cook(BroadCategorySpec spec, CookSpeciesInputs inputs);
}
```

- **`processInputs(Object…)` / `Map<String,Object>` — rejected.** Untyped
  kitchen-sink; no declared vocabulary; no boundary check; errors surface
  inside cook bodies; creates a second orchestrated moment with no owner
  (extraction already lives inside `cook`).
- **Per-species generics `VariationGoalCook<I>` — rejected.** The catalog
  invokes every cook through one signature; heterogeneous `I` forces raw
  types/casts — typing the call site cannot honor.
- **Role-keyed read-only `CookSpeciesInputs` — accepted.** Lifts D2's
  mechanics one moment earlier; per-species required ∪ optional role sets
  mirror `StratgType`'s param declarations; fail-fast at the boundary before
  the cook runs.

**Sibling rule:** a cook loads nothing — cooks receive materialized objects,
no IO. `cook(spec, inputs)` is a pure function, testable with hand-built bags.

## 5. Spec purity: identities vs objects

Criterion: *"can this be written down as pure data and re-materialized
deterministically?"*

- **Spec (data):** immutable values (frozen drawObj ids, color-direction
  choice, `AGAbstractPattern`, AG1 hueNum) + serializable identities (Template
  file name, palette source names, AGprefs file names, catalog keys).
- **Bag (resources):** loaded Templates/palettes, `RelationMatrix` façades,
  object-heavy dialog-time artifacts.

Consequences: `copyForCooking()` stays trivial; spec serializable/inspectable;
driver re-materializes identities fresh (authoritative load, stale-safety);
boundary coherence check possible. Double materialization is a correctness
feature. **Data-shaped results ride the spec** — the analyzer's best-fit
AGHuePattern (name + four hueNums) is spec data, partially answering Q2.

## 6. Where the declared cook-input role set lives — options A/B/C

The cook-input role set is **static** (what the species accepts, fixed across
runs); the row-run set is **dynamic** (per cooked cycle — emitted on
`VariationCycleSpec`).

| Option | Pros | Cons |
|---|---|---|
| **A — cook class constant** | Co-located with consumer; self-describing cook (StratgType-like) | Static constants can't be enforced through an interface — needs an instance accessor anyway; consumers need the cook instance/class; dialog needs the contract *before* the cook exists |
| **B — catalog entry field** | Same lookup yields cook + contract; natural browsing (goal-picker); validation at the owning seam | Declaration lives away from consumer → drift risk (entry updated, cook not); heavier entries vs C6's minimal-entry decision; cook self-check requires reaching back into catalog |
| **C — `VariationGoal` enum constant** | Closest mirror of `StratgType` (enum constants carry declared sets) and `BroadCategoryType` (enum with payload); **compile-time completeness** — a species cannot exist without a declared contract; reachable from `variationGoalId` alone (dialog, checker, picker); single source the cook can read via its own id | Enum becomes a contract registry (constants grow fields); requires the role vocabulary to live where the enum can import it (fine — vocabulary layer); assumes enum identity (verified); fixed species set (low risk — species are compile-time classes by C5) |

**Decision: Option C.** Verified: `variationGoalId` is a decided enum
(baseline §6.5, decision C5), not yet coded — contract fields shape the enum
from day one.

## 7. `VariationCycleSpec` shape and the driver fill rules

```java
VariationCycleSpec {
    CycleKind kind;                                       // declared, driver verifies
    List<ArtisticGoalSpec> rows;                          // exactly 12
    Set<InputRole> requiredInputs;                        // pantry manifest (Q6)
    Map<InputRole, ReferenceColoring> producedColorings;  // manufactured inputs, by value
}
```

- `requiredInputs` answers **Q6**: declared on `VariationCycleSpec` (not
  `CycleKind` — role needs are species-defined; kind is species-agnostic;
  baseline 6.7 already separates the axes). Driver verifies fillability before
  row 1 — same declare-then-verify as `CycleKind` (C8).
- `producedColorings` carries the manufactured-then-pantry case, bound by
  value.

**Three fill sources, three rules (confirmed):**

| Source | Rule | Example |
|---|---|---|
| Spec identity | Fresh file load at driver time | `TEMPLATE_PALETTE` |
| `producedColorings` | Fold from cycle spec | cook-manufactured palettes |
| In-cycle result | Restock after row 1 | bootstrap base (`BASE`) |

Fresh load over carrying bag objects forward: stale-safety (file is
authoritative at driver time), boundary integrity (the bag has exactly one
consumer — the cook), one materialization mechanism (identity → object).

## 8. The cook-boundary coherence check — real, not convention

**Verifies, before `cook()` runs:** every required role present in the bag;
spec identity ↔ bag object coherence where checkable; spec is for this
species/family (baseline §6.6 check 1 hoisted to the boundary).

**Owner:** the **cook dispatcher** — the layer between dialog and cook that
resolves `variationGoalId` → cook. Not the cook (too late), not the dialog
(self-grading). Generic, species-agnostic, fail-loudly — closes the only
unchecked boundary in the declare-then-verify chain.

## 9. TuneUp walkthrough (validation of the machinery)

`FrozenShapesCookTuneUp` end-to-end:

- **Dialog:** species chooser → enum's declared role set drives what to gather;
  answers recorded in spec as identities/values (Template file name, frozen
  ids, color direction, best-fit AGHuePattern as data); `SmartPicContext`
  materializes objects into `CookSpeciesInputs` (loaded Template/palette,
  current `RelationMatrix`, analyzer outputs); boundary check before cook.
- **Cook:** extracts + validates; builds 12 rows — row 1 congruity row, rows
  2–12 apply the best-fit AGHuePattern to unfrozen drawObjs; 031 specs name
  `TEMPLATE_PALETTE`. Emits `{INDEPENDENT_FREEZE, 12 rows,
  {TEMPLATE_PALETTE}, {}}`.
- **Driver:** verifies kind; fresh-loads Template palette; runs rows.
- **Row run:** bound params + `TEMPLATE_PALETTE` member + `RMatrixFacts`.

Result: machinery holds end-to-end; residuals are species-level (O5 — O6
resolved below). `producedColorings` and palette arrays unexercised by TuneUp —
deferred to an Explore example.

## 10. Consequences for the baseline

- **Q1:** substantially answered — spec stores identities/values; objects ride
  `CookSpeciesInputs`.
- **Q2:** partially answered — data-shaped results ride the spec; resource-like
  objects ride the bag.
- **Q6:** answered — `requiredInputs` on `VariationCycleSpec`, declared by the
  cook, verified by the driver.
- **Q19:** largely answered — species definitions declare input contracts via
  the enum's role set.
- **C16 extended upward:** "consumption is species-defined and per row" →
  "**acceptance is species-defined and per cook, declared as the role set;
  consumption stays species-defined and per cook and per row, encapsulated.**"
  Acceptance gains machinery (the declared set); consumption stays inside the
  cook's body and the row's recipe.
- **Implementation sequencing:** `CookSpeciesInputs` + role vocabulary is a
  sibling to the `Inputs` generalization (baseline §13.3) — same pattern, one
  moment earlier.

## 11. Decisions

- **D-COOK-1 (Dec 8):** `CookSpeciesInputs` — role-keyed, read-only bag of
  materialized dialog-time objects; cook-only consumer.
- **D-COOK-2 (Dec 9):** Cook signature `cook(BroadCategorySpec, CookSpeciesInputs)`.
- **D-COOK-3 (Dec 9):** Spec = identities/values only; bag = materialized objects.
- **D-COOK-4 (Dec 9):** One shared role vocabulary for both bags.
- **D-COOK-5 (Dec 9):** Declared cook-input role set on the `VariationGoal`
  enum constant (Option C).
- **D-COOK-6 (Dec 9):** `VariationCycleSpec` four members `{kind, rows,
  requiredInputs, producedColorings}`.
- **D-COOK-7 (Dec 9):** Driver fill = three rules (§7); fresh load over
  carried-forward objects.
- **D-COOK-8 (Dec 9):** Cook-boundary coherence check is a real check, owned by
  the cook dispatcher.
- **D-COOK-9 (Dec 8):** Terminology per §2 (`CookSpeciesInputs`, row-run
  inputs, input color-schematic, row recipe ingredient, "input role" rejected,
  "facts" prohibited).
- **D-COOK-10 (Dec 9):** `RELATION_MATRIX` is a **required** cook-input role
  for `FrozenShapesCookTuneUp`, supplied by `SmartPicContext`'s current
  `RelationMatrix`. The declared role set covers desk-side consumers in the
  **whole dialog→cook path** — including dialog-time producers such as the
  `HuepatternAnalyzer` (which takes a `RelationMatrix` input by design intent
  to guide best-fit AGHuePattern selection) — not only `cook()` reads.
  Materialization timing: the bag member must reflect the RelationMatrix in
  effect at **dialog end** (a tailored RelationMatrix may be generated
  mid-dialog), so the bag is filled at dialog completion / cook dispatch.
- **D-COOK-11 (Dec 9):** New `ParamKind` constant **`INPUTS_MEMBER`** —
  names a member of the per-cycle `Inputs` bag. Bound value = a
  role-vocabulary enum constant (not a free String): the same enum serves
  `requiredInputs`, `producedColorings` keys, `CookSpeciesInputs` keys, and
  the bound param value (D-COOK-4 payoff). One general kind for any stratg
  that reads a row-run input; scalar — multiple members = multiple params.
  Declared required on `FREEZE_SHAPES` (031); resolution checked by the
  driver at pantry-stock time (binding ∈ `requiredInputs` and stocked).
  Answers baseline Q4: general role-name kind accepted over fixed-per-stratg.
  The 031 param name is **`FREEZE_REFERENCE`** (accepted Dec 9).
- **D-COOK-12 (Dec 9):** Analyzer result binding form = **the pair**. The
  `HuepatternAnalyzer` delivers `(AGAbstractPattern, AG1 hueNum)`; the pair
  rides `BroadCategorySpec` (pure data); the cook derives the dialog
  AGHuePattern via the shared rotation helper and binds the same pair into
  every row's 594 `StratgSpec` (cycle-shared, unchanged). "Best-fit" and
  "dialog" AGHuePatterns are one derivation — equal by construction, not by
  comparison. Rejected: name/handle (revives retired registration machinery,
  not self-describing); `AGHuePattern` object in `CookSpeciesInputs`
  (redundant — the pair must reach the spec anyway). User note: a
  non-pair-expressible analyzer output is considered theoretically
  impossible; the object-channel niche is recorded but likely moot — left
  unresolved and out of scope.
- **D-COOK-13 (Dec 9):** Role vocabulary type = **`enum InputRole`**, in
  `com.csurf.variationmodule.varyengine.model` (beside `Inputs`,
  `ParamKind`, `StratgParam`, `VariationCycleSpec` — engine contract layer).
  Initial constants: `BASE`, `TEMPLATE_PALETTE`, `TEMPLATE_PALETTE_A`,
  `TEMPLATE_PALETTE_B`, `RELATION_MATRIX`, … (grows with species). Key type,
  not member-type umbrella — distinct from the rejected "input role" sense
  (the member-type umbrella remains "input color-schematic"). Optional
  `externalId` and member-kind metadata deferred.
- **D-COOK-14 (Dec 9):** `producedColorings` = **`Map<InputRole,
  ReferenceColoring>`** — role-keyed, by value, first-class. By value is
  forced, not preferred: manufactured colorings are the one fill source the
  driver cannot re-derive (no file to load, no in-cycle result). The map
  declares (keys ⊆ `requiredInputs` → coverage check) and carries (values
  folded into the pantry) — a manufactured member is indistinguishable from
  a loaded one at row-run time, which is what `INPUTS_MEMBER` bindings
  need. By-value placement is legitimate on `VariationCycleSpec` (runtime
  cook→driver handoff), not a spec-purity violation. Scalar-vs-list value
  shape deferred to O3.
- **D-COOK-15 (Dec 9):** Palette arrays ride as **one list-typed member** —
  a `PaletteArray` composite (ordered, read-only) implementing the umbrella
  member interface (the "input color-schematic" contract — NOT
  `ReferenceColoring`; an array isn't a coloring). The pantry stays
  `Map<InputRole, <member contract>>` — uniform typing preserved; one role
  (e.g. `PALETTE_ARRAY`, name TBD) in `requiredInputs`/`producedColorings`.
  Rationale: the array is conceptually one entity; its internal semantics
  are species-defined and the cook's job (Explore has no family contract).
  **Convention rule:** distinguished-purpose members → separate roles
  (e.g. `TEMPLATE_PALETTE_A`/`_B`); homogeneous ordered collection where
  position distinguishes elements → one list member. Accepted residual
  costs: weaker fail-fast granularity (length/element errors surface in the
  cook/stratg, not at stock-check) and element semantics invisible to the
  boundary check — inherent to Explore's no-contract stance.
- **D-CTX-4 (cross-ref):** `SmartPicContext` = materializer of cook inputs.

## 12. Open questions

- **O1 — RESOLVED (Dec 9):** `Map<InputRole, ReferenceColoring>` —
  role-keyed, by value, first-class (see D-COOK-14). Scalar-vs-list value
  shape is O3.
- **O3 — RESOLVED (Dec 9):** one list-typed member — `PaletteArray`
  composite implementing the umbrella member interface; convention rule
  roles-vs-list recorded (see D-COOK-15).
- **O4 — RESOLVED (Dec 9):** `INPUTS_MEMBER` param kind, bound value =
  role-vocabulary enum constant (see D-COOK-11).
- **O5 — RESOLVED (Dec 9):** pair rides the spec; cook derives the dialog
  AGHuePattern (see D-COOK-12).
- **O6 — RESOLVED (Dec 9):** `RelationMatrix` IS a required cook-input role
  for TuneUp (see D-COOK-10); the analyzer reads it by design intent.
- **O7 — RESOLVED (Dec 9):** `enum InputRole` in `varyengine.model` (see
  D-COOK-13).
