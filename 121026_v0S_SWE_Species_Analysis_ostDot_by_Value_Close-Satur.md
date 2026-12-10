# Species Analysis — ostDot-by-Value, Close-Saturation (121026, v0S)

Analysis and design decisions for a new QuadVariety-family species that selects each
drawObj's ostDot by the candidate whose absolute saturation is closest to the
Template palette's saturation for that drawObj, inside the existing
value/luminance range window.

Status: **discussion complete; implementation not yet started.** The only code
artifact so far is the domain selection method `MonotriBook.getOstDotByValueSaturTargets`,
already added and compiled.

Terminology used throughout (per agreed vocabulary):
- "drawObj id" — the per-drawObj key (code identifier `shape`).
- "Template palette" — the exact palette of the saved Template instance the user
  chose when creating the SmartPic; the basis for the 12 variations.
- "bootstrap base" — code's `base`: the `VariationResult` of row 1, consumed by
  later rows. Distinct from the Template palette.
- "row recipe ingredient" — anything a row consumes at row run time: bound
  `StratgSpec` params, `Inputs`-bag members, `RMatrixFacts`.
- Four moments: dialog time, cook time, driver time, row run time.

---

## 1. Species intent

The user wants a second QuadVariety-lineage species alongside the existing
Quadratic species ("QuadVariety (legacy)"). Both share the FrozenShapes 12-row
recipe (AG-phase variety + anchorPattern hues + ostDot assignment + freeze).
They differ in three species-level choices:

1. **COLOR-phase pick policy** — how the per-drawObj ostDot is chosen from the
   value-range candidate collection.
2. **Freeze reference** — which pantry member supplies frozen drawObjs' colors.
3. **Freeze coverage / CycleKind** — Quadratic freezes rows 2–12
   (`BOOTSTRAP_THEN_FREEZE`); closeSatur freezes all 12 rows
   (`INDEPENDENT_FREEZE`, §8).

Existing species (Quadratic / StratgType 255): first candidate in fill-order
scan within `valueTarget ± valueRange`; freeze reference `BASE`; no freeze on
row 1 (the bootstrap row).

New species (closeSatur / StratgType 256): candidate whose absolute saturation
is closest to the **Template palette's** saturation for that drawObj, within the
same `valueTarget ± valueRange` window; freeze reference `TEMPLATE_PALETTE`;
freeze on every row including row 1.

The species' meaning: the Template palette is treated as the reference
color-schematic for saturation — each drawObj's variation keeps the Template's
saturation character while value and hue vary per the row recipe. The chosen
Template instance is therefore semantically important to this species in a way
it is not to Quadratic.

---

## 2. Domain method — already implemented

`MonotriBook.getOstDotByValueSaturTargets(HueNumGUI hueNum, double saturTarget,
double valTarget, double valueRange)` (added in this design thread):

1. Calls `getOstDotsByValueRange(hueNum, valTarget, valueRange)` — the unchanged
   first step, producing candidates in ascending fill order (fill orders 1–66),
   filtered by RGB luminance.
2. Scans the collection and returns the candidate minimizing
   `|candidate.getAbsColorSaturation() − saturTarget|`.
3. Strict `<` comparison → ties retain the first candidate in fill-order order
   (deterministic).
4. Empty candidate collection → `IllegalStateException` naming hue, valTarget,
   valueRange, saturTarget (parity with 255's empty-candidate error).

`ColorPtOstDot.getAbsColorSaturation()` already existed (0.0–1.0 scale); no new
saturation math was needed.

The method name encodes the two-step structure ("ByValue" = the range query;
"SaturTargets" = the second-step selection), matching the species' intent.

---

## 3. StratgType identity — DECIDED (Q1)

```
ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR(256, "256", Phase.COLOR,
        required {VALUE_RANGE, SATURATION_REFERENCE},
        optional {})
```

- id `256`, externalId `"256"`, `Phase.COLOR` (rides PG4 like 255).
- Name is family-style: `ASSIGN_OST_DOTS_VALUE_<saturation-flavor>` leaves room
  for future siblings (`..._LOW_SATUR`, `..._LEVEL_SATUR`, etc.) without
  colliding with 255's generic name.

## 4. Parameter schema — DECIDED (Q2)

| Param | Kind | Required | Source at row run time |
|---|---|---|---|
| `VALUE_RANGE` | DOUBLE (existing) | yes | bound by cook from the dialog value (same convention as 255) |
| `SATURATION_REFERENCE` | `INPUTS_MEMBER` (new `StratgParam`) | yes | bound by cook to `InputRole.TEMPLATE_PALETTE` |

- **No optional params.**
- **`CONTROL_LEVEL` dropped.** On 255 it is inert (`CONTROL_LEVEL=1` bound but
  never read); carrying it on 256 would be noise. If a future saturation-family
  stratg wants control semantics, a real param can be added then.

`SATURATION_REFERENCE` follows the D-COOK-11 `INPUTS_MEMBER` mechanism (same
pattern as `FREEZE_REFERENCE` on 031): the param names a pantry role; the
driver verifies at stock time that the bound role is stocked.

## 5. Executable stratg — DECIDED (Q4)

Class name: **`AssignOstDotsByValueSaturStratg`** — "ByValueSatur" advertises
the two-step process.

Shape: a thin per-drawObj wiring shell around
`MonotriBook.getOstDotByValueSaturTargets`:

```
for each drawObj:
    hue = state.hue(drawObj id)            → skip if UNDECIDED (255 parity)
    valTarget = rMatrixFacts.valueTarget(drawObj id)
    coloring = ctx.inputs().coloring(spec SATURATION_REFERENCE role)
    saturTarget = coloring.ostDot(drawObj id).getAbsColorSaturation()
    dot = MonotriBook.getOstDotByValueSaturTargets(hue, saturTarget, valTarget, range)
    state.setOstDot(drawObj id, dot)
```

The stratg contains no selection logic of its own; it resolves the three
per-drawObj ingredients (decided hue, RMatrixFacts valueTarget, Template palette
saturation) and delegates.

## 6. `ReferenceColoring.ostDot(shape)` being `Optional` — semantics (Q3-adjacent)

```java
public interface ReferenceColoring {
    Optional<Integer> ag(int shape);
    Optional<HueNumGUI> hue(int shape);
    Optional<ColorPtOstDot> ostDot(int shape);
}
```

`Optional` encodes **two distinct kinds of absence**, which the contract must
express because the interface has two very different implementors:

- **"Undefined by nature."** `TemplateReferenceColoring.ag()` / `.hue()` always
  return `Optional.empty()` — a saved Template palette has no AG assignment and
  no decided hues. Absence is a legitimate, expected answer.
- **"No such drawObj."** `TemplateReferenceColoring.ostDot(shape)` returns
  `Optional.of(colors.get(shape-1))` when `1 ≤ shape ≤ colors.size()`, else
  `Optional.empty()`. Its body is a bounds check; empty means the palette does
  not cover that drawObj id.

The other implementor, `VariationResult` (a row's produced coloring), has
channels that can be legitimately UNDECIDED (a stratg skipped the drawObj).

**Principle: absence is data; what absence *means* is caller policy.** `Optional`
forces each consumer to declare its rule rather than inherit a null convention:
- Freeze reads (`FREEZE_REFERENCE` member): absent ostDot on a frozen drawObj =
  broken reference → loud (surfaced via `requireBase`/completeness checks).
- Our saturation read: absent = palette doesn't cover a SmartPic drawObj id =
  corrupt/mismatched Template → loud.

### Adjacent pantry layer

`ctx.inputs().coloring(role)` is itself `Optional`: empty when the role is
unstocked, **loud when the stocked member is not a `ReferenceColoring`**
(wrong-typed-getter contract). So the stratg passes three gates:

1. Role unstocked — should be impossible: the driver verifies every row's bound
   `INPUTS_MEMBER` roles against the stocked pantry before the row runs; the
   stratg still fails loudly rather than silently skipping.
2. Wrong member type — `coloring()` throws `IllegalStateException` naming the
   role and actual class.
3. Missing per-drawObj dot — the stratg's own explicit error (§7).

### Missing-dot policy — DECIDED (Q3)

Empty `ostDot(drawObj id)` from the `TEMPLATE_PALETTE` member →
`IllegalStateException` naming **the drawObj id and the role**
(`TEMPLATE_PALETTE`), in parity with the empty-candidate error. Rationale: for
this species every SmartPic drawObj id must be covered by the chosen Template's
palette; absence always means a bad/mismatched Template or a pantry bug, never
a legitimate "undefined."

## 7. The "base" question — resolved analysis

**The new stratg never touches `base`.** Three things answer to "base":

- **`InputRole.BASE`** — pantry key for the bootstrap base (row 1's
  `VariationResult`), restocked by the driver after row 1; present only in
  rows 2–12.
- **The run-state `base` field** — set by `ColorChangeEngine.resolveState` to
  whatever member the row's `FREEZE_REFERENCE` names; `withBase` only when the
  row carries an 031 spec. Not hardwired to `InputRole.BASE`.
- **The freeze mechanism** — 031 sets freeze *flags* only; substitution happens
  in the effective-read layer: `effectiveOstDot(shape)` returns
  `requireBase(shape).ostDot(shape)` when `frozen(shape)`, else the decided
  value. `requireBase` throws on a frozen flag under `noBase()`.

Consumers of run-state `base`: `resolveState` (row start) and the
effective-read/`materialize` path. **No stratg reads `base` or
`inputs().base()`** — base is machinery state, not a stratg input.

Consequences for 256:

- Stratg inputs are `VALUE_RANGE`, `SATURATION_REFERENCE`→`TEMPLATE_PALETTE`,
  decided hue, and `RMatrixFacts.valueTarget` — uniform across all 12 rows; no
  row-1-vs-later branching.
- Like 255, it still computes/writes ostDots for frozen drawObjs on frozen
  rows; those writes are shadowed by `effectiveOstDot` at materialization.
  Harmless and correct layering — freeze semantics stay out of the color stratg.

## 8. Freeze reference — NEW REQUIREMENT (decided 121026)

**Requirement: frozen drawObjs keep the Template palette's colors** — i.e. the
species binds `FREEZE_REFERENCE → TEMPLATE_PALETTE`, matching the TuneUp rule
and the "frozen = preserved Template colors" mental model. The user's chosen
Template instance is semantically central to this species.

Contrast: the shared FrozenShapes recipe currently binds
`FREEZE_REFERENCE → InputRole.BASE` (`FrozenShapesCategory:209`), i.e. frozen
drawObjs keep **row 1's** colors. TuneUp binds `TEMPLATE_PALETTE`.

Consequences:

- The species differs from Quadratic in **two** row ingredients, not one: the
  PG4 spec and the freeze-reference role. The cook seam (§9) must carry both —
  a single `OstDotPickPolicy` scalar alone is insufficient; the policy object
  (or a second scalar alongside it) must also determine the freeze binding.
- **`CycleKind` — DECIDED (design requirement, 121026): `INDEPENDENT_FREEZE`.**
  With `FREEZE_REFERENCE → TEMPLATE_PALETTE`, nothing consumes row 1's result —
  the bootstrap base becomes unused. Per the user's decision: **every row
  including row 1 carries the freeze spec; rows are independent; no base is
  produced or consumed.** Row 1 honors the frozen set with Template colors,
  like every other row (TuneUp precedent — the same rule TuneUp adopted for
  its congruity row). The rejected alternative (`BOOTSTRAP_THEN_FREEZE`
  unchanged) would have left row 1's frozen drawObjs colored by the row recipe
  rather than the Template — inconsistent with the species rule — and would
  have restocked a `BASE` that nothing reads.
- `TEMPLATE_PALETTE` must be stocked in every row's pantry (declared in
  `VariationCycleSpec.requiredInputs`) — required anyway for the saturation
  read.

## 9. Cook-side seam — DECIDED (Q5): Alternative A, extended

### The code shape that determined the seam

`FrozenShapesCategory` owns the 12-row recipe:

- `RECIPE` — a `RecipeRow[12]` table carrying per-row fields: `agType` (921/920),
  `first`/`second` pref-level ints, `hueControl` (555's vestigial control), and
  the `freeze` flag. Table-driven *because rows differ* in those fields.
- `buildRow` emits PG2 (table-driven AG spec), PG3/555 (table-driven control +
  the cycle-shared `AGHUE_PATTERN`), PG1A/031 when `row.freeze` — and **PG4 as a
  single literal** (`255(CONTROL_LEVEL=1, VALUE_RANGE=valueRange)`), identical
  in all 12 rows precisely because it is constant.

So the species-vs-species difference is **one literal, not twelve table cells**.

### Alternatives considered

- **A — parametrize the emission point (scalar seam). ACCEPTED.** Thread one
  extra argument through `cook(...) → buildRow`: an `OstDotPickPolicy` value
  (e.g. `FIRST_IN_SCAN`, `CLOSEST_SATURATION`) whose members own their spec
  factory — `CLOSEST_SATURATION.colorSpec(valueRange)` emits
  `256(VALUE_RANGE).bind(SATURATION_REFERENCE, TEMPLATE_PALETTE)`. Quadratic
  passes `FIRST_IN_SCAN` and emits bit-identical output. Pros: one canonical
  recipe table; thin species cook; future saturation-family stratgs slot into
  the same enum. Cost: `FrozenShapesCategory` gains a policy parameter.
- **B — clone the recipe table (TuneUp precedent).** A self-contained
  `FrozenShapesCookCloseSatur` with its own `RECIPE` + `buildRow`. Pros: zero
  edits to existing classes. Cons: the 12-row recipe duplicated verbatim —
  maximal duplication-to-difference ratio; recipe retunes must be synced in two
  places. TuneUp cloned because its recipe differed *in kind*; closeSatur
  differs in two bindings.
- **C — share the table, own the emission.** Expose `RECIPE` and let the
  species' own `buildRow` emit its own PG4 — A's sharing expressed in class
  structure rather than a parameter. More machinery than needed.

### How the seam's shape depends on row-identicalness

Seam location follows where the difference lives:
- Difference is **cycle-uniform** (same spec/binding in all 12 rows) → a
  **scalar argument** suffices. Both closeSatur differences (PG4 policy,
  freeze role) are cycle-uniform.
- Difference is **per-row** (e.g. row 1 → 255, rows 2–12 → 256) → the scalar
  can't express it; the policy would have to become a `RecipeRow` **column**.
  Not needed today; designing for it would be speculative generality.

### Updated seam shape after the §8 requirement

Two cycle-uniform differences now ride the seam. Cleanest expression: the seam
argument becomes a small **species-recipe descriptor** carrying
`{ostDotPickPolicy, freezeReference}` (or equivalently two scalars). Both are
bound once in `buildRow`: the descriptor produces the PG4 spec and chooses the
`InputRole` bound into `FREEZE_REFERENCE` on frozen rows. Quadratic's
descriptor = `{FIRST_IN_SCAN, BASE}`; closeSatur's =
`{CLOSEST_SATURATION, TEMPLATE_PALETTE}`. This keeps one recipe table and one
extension point; adding a future species = adding one descriptor constant.

### Row-1 freeze against the shared `RECIPE` table

Under the decided `INDEPENDENT_FREEZE`, the `freeze` flag in `RECIPE` becomes
species-dependent — and this stressed the seam design, because row-1 freeze is
a **structural difference** (whether a goal is emitted at all), not a binding
difference like the other two.

Context: each `RecipeRow` carries a `freeze` boolean, and `buildRow` emits the
PG1A freeze goal only when it is true. Row 1's `freeze=false` is not an
arbitrary recipe value — it *is* the bootstrap mechanism. In Quadratic's
`BOOTSTRAP_THEN_FREEZE` cycle, row 1 must run unfrozen so it can produce the
base that rows 2–12's freeze goals reference; the flag encodes the CycleKind
contract. For closeSatur there is no bootstrap row, so the flag stops being
recipe data and becomes species data: every row including row 1 must carry the
031 spec bound to `TEMPLATE_PALETTE`, while the table says `false` exactly
once.

Why a scalar still suffices: the difference is *almost* per-row variation —
which per the row-identicalness principle would suggest a `RecipeRow` column —
but it varies in exactly one known position (row 1). The species either honors
the table's flags or forces freeze on every row, so no column is needed.
Cleanest expression: the descriptor's freeze side becomes a **coverage rule** —
`{pickPolicy, freezeReference, freezeCoverage}` — and `buildRow` computes
`freeze = (coverage == ALL_ROWS) || row.freeze`:

- Quadratic: `{FIRST_IN_SCAN, BASE, TABLE_DRIVEN}` — honors `row.freeze`;
  output bit-identical to today.
- closeSatur: `{CLOSEST_SATURATION, TEMPLATE_PALETTE, ALL_ROWS}` — freezes every
  row; the table's row-1 `false` is overridden.

Rejected alternatives with the same effect:

- **Predicate on the descriptor** (`descriptor.freezesRow(row.recipeRow)`) —
  more expressive, but no current species needs row-granular control beyond
  "all rows" vs "as the table says."
- **Cook post-processing** — the species cook adds a PG1A freeze goal to
  row 1's emitted `ArtisticGoalSpec` after the shared `cook()` returns. Works,
  but splits freeze emission across two places; the seam stops being
  single-point.

The *decision* is settled (row 1 freezes); only the mechanics remain — that is
why the descriptor is three fields, not two, and the field choice is an
implementation-plan detail.

## 10. Row-run ingredient flow

- **`TEMPLATE_PALETTE` is a row-run ingredient**, consumed by the stratg via
  `ctx.inputs()` — **not** a `CookSpeciesInputs` member (the cook needs nothing
  materialized; required cook-input roles stay empty, like Quadratic).
  Consumer + moment determines the bag: stratg at row run time → pantry.
- The species' `dialogSpec` factory binds
  `inputIdentities{TEMPLATE_PALETTE → currentTemplateIdentity}` (TuneUp
  precedent); `BoundaryInputsLoader` loads the fresh Template at the funnel;
  `VariationCycleSpec.requiredInputs` declares `TEMPLATE_PALETTE`; the driver's
  stock-time check plus the `INPUTS_MEMBER` binding check cover both consumers
  (the 256 spec's `SATURATION_REFERENCE` and the 031 spec's `FREEZE_REFERENCE`).
- Pantry per row: `{TEMPLATE_PALETTE}` in every row. `BASE` is never stocked
  for this species — `INDEPENDENT_FREEZE` produces and consumes no bootstrap
  base.

## 11. Summary of decisions

| # | Question | Decision |
|---|---|---|
| Q1 | StratgType identity | id 256, `ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR`, externalId `"256"`, `Phase.COLOR` |
| Q2 | Params | required `VALUE_RANGE` + `SATURATION_REFERENCE` (`INPUTS_MEMBER`); none optional; `CONTROL_LEVEL` dropped |
| Q3 | Missing palette dot | loud `IllegalStateException` naming drawObj id + role |
| Q4 | Stratg class | `AssignOstDotsByValueSaturStratg` — wiring shell around `getOstDotByValueSaturTargets` |
| Q5 | Cook seam | Alternative A — scalar policy seam in `FrozenShapesCategory.buildRow`, expressed as a three-field species-recipe descriptor `{pickPolicy, freezeReference, freezeCoverage}` (§9) |
| — | Freeze semantics | **Requirement:** frozen drawObjs keep Template palette colors → `FREEZE_REFERENCE → TEMPLATE_PALETTE` in all rows that carry freeze |
| — | CycleKind | **`INDEPENDENT_FREEZE` (design requirement)** — every row including row 1 carries freeze; rows independent; no base produced or consumed |

## 12. Open questions / deferred

1. How the descriptor's `freezeCoverage` field is expressed (small enum
   `TABLE_DRIVEN`/`ALL_ROWS` vs predicate) and where the descriptor type itself
   lives — mechanical details for the implementation plan (§9 rejects
   cook post-processing; the descriptor is three fields).
2. Other mental-model questions the user flagged as important but deferred.
3. Whether `SATURATION_REFERENCE` might later bind roles other than
   `TEMPLATE_PALETTE` (e.g. `BASE` for a "match row-1 saturation" species in a
   bootstrap cycle) — supported by the mechanism, not needed now; note `BASE`
   is absent from this species' pantry under `INDEPENDENT_FREEZE`.
4. Implementation-plan specifics: `StratgParam.SATURATION_REFERENCE`
   declaration, `StratgResolver` registration, species cook + catalog entry,
   dialog/menu surfacing, tests.

## Appendix — key file references

- `MonotriBook.getOstDotByValueSaturTargets` — implemented (selection step).
- `MonotriBook.getOstDotsByValueRange` — candidate query, fill order 1–66.
- `ColorPtOstDot.getAbsColorSaturation` — the saturation metric.
- `AssignOstDotsStratg` (255) — the wiring-shell template to mirror.
- `StratgType.ASSIGN_OST_DOTS` — the 255 constant to mirror (minus CONTROL_LEVEL).
- `StratgParam.FREEZE_REFERENCE` — the `INPUTS_MEMBER` precedent for
  `SATURATION_REFERENCE`.
- `FrozenShapesCategory` lines ~202–209 — the two emission literals the seam
  replaces (PG4 spec; `FREEZE_REFERENCE → BASE`).
- `ReferenceColoring` / `TemplateReferenceColoring` — the Optional contract.
- `Inputs.coloring(role)` — typed pantry read; loud on wrong member type.
- `ColorChangeEngine.resolveState` — how `FREEZE_REFERENCE` becomes run-state
  `base`.
- `VariationRunState.effectiveOstDot` / `requireBase` — the freeze-substitution
  mechanism.
- `FrozenShapesCookTuneUp` — the `FREEZE_REFERENCE → TEMPLATE_PALETTE` and
  `INDEPENDENT_FREEZE` precedent.
