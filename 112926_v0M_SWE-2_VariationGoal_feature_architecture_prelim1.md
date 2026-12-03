# VariationGoal Feature — Preliminary Architecture Notes (v0M, prelim 1)

**Status: preliminary.** This document captures the user goals for the new
selectable-variation-goal feature and the significant architectural aspects
as understood **today**. It is *not* a complete design analysis — a second
document will follow once the remaining open questions are worked out. Each
section distinguishes **[settled]** areas (agreed design) from **[open]**
areas (deferred or undecided).

---

## 1. The feature as the user sees it

Today, "Create 12 Variations" always runs one built-in recipe over a frozen
drawObj set. The new feature makes the artistic goal **selectable**:

- The user picks a **variation goal** from a catalog — e.g., "freeze some
  drawObjs, then vary the coloring of the unfrozen ones" or "vary the
  placement of the anchor pattern's central hues."
- The dialog asks only the questions that goal requires — its **input
  vocabulary**.
- The system produces **12 variations**. This count is fixed for every goal
  and every family — a single named constant
  (`VariationConstants.STANDARD_VARIATION_COUNT`).

The user's mental model defines the **families**:

- **FrozenShapes family** — the user's first thought is "freeze some
  drawObjs," then "how should coloring vary among the unfrozen ones." A
  species that combines freezing *with* synthesized anchor patterns still
  belongs to FrozenShapes, because the freeze decision comes first.
- **AGPattern family** — the user's first thought is "vary the placement of
  the four anchor hues (AG1–AG4) across the variations."

**Terminology** (agreed): a **family** is a contract + a uniform input
vocabulary. A **species** is one user-selectable goal within a family — same
inputs and contract, its own recipe direction. Consistent class-name
prefixes identify families (`FrozenShapesCook*`, `AGPatternCook*`); the rest
of a species name is largely user-facing. Tokens like *Quadratic, Triadic,
Complem, Analg* denote **anchorPattern hue-distribution types** (art-world
standard), *not* recipe mechanics.

---

## 2. The pipeline — [settled]

```
dialog → BroadCategorySpec → species cook → VariationCycleSpec → VariationDriver → results → palettes
```

- **`BroadCategorySpec`** — the completed dialog state: `categoryType`
  (family), `variationGoalId` (which species), and the family's input
  vocabulary bound as params. Deep-copiable for cooking.
- **Catalog (VariationGoal registry)** — the *single extension point* for
  adding goals. Resolves `variationGoalId → cook`. Analogous to
  `StratgResolver` (enum → registered executable) one level up.
- **`VariationGoalCook`** — interface: `VariationCycleSpec cook(BroadCategorySpec)`.
  One abstract base *per family* owns param extraction/validation and shared
  row builders; species are subclasses supplying the recipe table.
- **`VariationCycleSpec { CycleKind, List<ArtisticGoalSpec> }`** — the
  cook's declared execution contract, replacing the driver's current
  content-sniffing of stratg contents.
- **`VariationDriver`** — dispatches on `CycleKind` and *verifies* the
  declared contract (verification stays, demoted and kind-scoped).
- **`VariationPaletteExtractor.runCleanCycle(BroadCategorySpec, RMatrixFacts)`**
  — the raw-arg convenience overloads are deleted; callers/tests migrate to
  the spec-based signature so the cook seam is the only path.

### CycleKind — [settled for the two known families]

- `BOOTSTRAP_THEN_FREEZE` — row 0 runs without a base and omits
  `FREEZE_SHAPES`; rows 1+ run against row 0's result and include it.
  Today's driver checks become this case's *coherence verification*.
- `INDEPENDENT` — no shared base; every row executes standalone (AGPattern
  family). No structural checks beyond standard sanity (non-empty, 12 rows).

### Catalog entry — [settled minimum, rest deferred]

Fixed fields: `variationGoalId`, `displayName`, `familyId`
(`BroadCategoryType` — also what selects the dialog's params panel), `cook`.
Deferred until consumed: param-usage flags (consumed/seed-only/ignored),
`describe()` text, sort/grouping.

---

## 3. The execution contract — [settled]

The fundamental flow is **anchorPattern → hueNum → ostDot**, realized as
three channel writes:

- **Anchor pattern into place** — `Channel.AG` writes by the **9xx stratgs**
  (`ASSIGN_AGS` 921 per-shape AG by pref level; `ALTERNATE_AG_POOLS` 920
  alternates two 921 pools odd/even). They decide which of the four anchor
  "columns" each drawObj sits under.
- **hueNum** — `Channel.HUE` writes by **555** (`ASSIGN_ANCHOR_HUES`): reads
  each shape's *decided* AG, looks up that AG's centralHue in the resolved
  `AnchorHueSet`, sets the hue. It does *not* decide AGs or place the
  pattern — it materializes hues after placement.
- **ostDot** — `Channel.COLOR` writes by **255** (`ASSIGN_OST_DOTS`).
- **freeze** — `Channel`/OVERRIDE by **031** (`FREEZE_SHAPES`).

`PartialGoalType` slots are phase containers: **PG2 = AG** (9xx),
**PG3 = HUE** (555), **PG4 = COLOR** (255), **PG1A = OVERRIDE** (031).
`addStratgSpec` enforces phase confinement — a stratg spec can only live in
a partial of matching phase.

---

## 4. How a spec's params encode family vocabulary — [settled mechanism]

A `BroadCategorySpec` is a **sparse template**: `PartialGoalSpec`s containing
only the param-bearing `StratgSpec`s the dialog fills in. Params bind on
`StratgSpec`s (not on partials) via `StratgParam` keys.

**Slot affinity rule:** an input param rides the `StratgSpec` of the stratg
*domain* whose work it parameterizes — pattern determination/placement →
AG phase (9xx in PG2); frozen shapes → OVERRIDE (031 in PG1A); value range →
COLOR (255 in PG4). `AGHUE_PATTERN` on 555 is the *output-side* runtime
binding consumed by `AssignAnchorHuesStratg` — not the carrier for
pattern-determining vocabulary.

**Binding is declared-only:** `StratgSpec.bind()` → `checkDeclared()` fails
fast on any `StratgParam` not in the stratg type's declared set
(required ∪ optional). New vocabulary therefore means new `StratgParam`
constants *declared* on the carrier type — no spec-schema change.

**Extraction** is uniform across families: scan the spec's partials →
stratgSpecs → dispatch on `getStratgType()` → read bound params → validate →
delegate to typed cooking. (See `FrozenShapesCategory.cook(BroadCategorySpec)`.)

`ParamKind` values today: `INT`, `DOUBLE`, `TABLE_KEY` (int index into a
fixed table), `NAMED_KEY` (String canonical name into a named catalog —
self-describing, stable across sessions), `SHAPE_SET`.

---

## 5. `AGAbstractPattern` and synthetic `AGHuePattern`s — [settled concept]

`AGAbstractPattern` is a **rotatable "abstract cookie-cutter"** — four ints
in code-facing hueNums (0–35), canonical "12 o'clock" orientation with
`shape[0] == 0`. It is *not* an abstract base class and *not* a modified
`AGHuePattern`.

```
AGAbstractPattern + concrete AG1 hueNum
    → rotate mod 36 → AnchorHueSet
    → synthetic AGHuePattern (named)
    → bound as AGHUE_PATTERN on a row's 555 spec
```

This combination gives a defined `AnchorHueSet` and reduces developer
"mental arithmetic": the abstract shape is the pattern in canonical
orientation; the rotation places AG1's centralHue.

**Synthetic-name grammar — [settled form].** Canonical hue prefix +
construction suffix:

```
09-27-25-29-abstractPattern-00-18-16-20-rotated-AG1-09
```

The prefix is the concrete result (same grammar as authored patterns); the
suffix is a complete construction recipe — parseable, so a name is *both*
data and provenance. The suffix token (`abstractPattern-…`) acts as a
**construction-kind discriminator**: future synthesis kinds introduce their
own suffix forms under the same grammar.

---

## 6. The cook's job in the AGPattern family — [settled contract]

Using `AGPatternCookComplemVariety` as the example:

- The `BroadCategorySpec`'s params resolve to **one input anchorPattern**
  (an `AGHuePattern` — concrete set + synthetic name).
- The cook emits 12 rows. **Each row's recipe specifies that row's
  *treatment* of the input pattern** — verbatim, modified, or anything the
  row's approach calls for. Rows may repeat results (row 5 = row 1's set).
- The pattern bound on a row's 555 spec is **that row's resulting pattern**,
  not necessarily the input. The only safe assumption is per-row treatment.

Example (input `AnchorHueSet = (1,18,15,21)`): row 1 → `(1,18,15,21)`
verbatim; row 2 → `(1,18,17,19)`; row 3 → `(1,18,21,21)`;
row 4 → `(1,18,15,15)`; row 5 → `(1,18,15,21)` again.

**Consequence:** the AGPattern `RecipeRow` carries a **per-row pattern
treatment** plus the usual 9xx placement choice/levels and dot params —
the pattern varies per row like everything else. The "uniform input,
species-defined consumption" rule refines to *per-row consumption within
the recipe*.

---

## 7. The two families — [settled vocabulary and contract]

### FrozenShapes (CycleKind `BOOTSTRAP_THEN_FREEZE`)

Input vocabulary: `AGHUE_PATTERN` (555 slot), `FROZEN_SET`/`FROZEN_SHAPES`
(031 slot), optional `VALUE_RANGE` (255 slot). Species sketch:
`FrozenShapesCookQuadraticVariety` (current behavior, re-named),
`FrozenShapesCookComplemVariety`, `FrozenShapesCookTriadicVariety`,
`FrozenShapesCookAnalgVariety` (seed-and-derive: use AG1's hue as a seed and
synthesize patterns via `AGAbstractPattern`), hypothetical
`FrozenShapesCookFlipRelated` (accepts `AGHUE_PATTERN` but ignores it).

### AGPattern (CycleKind `INDEPENDENT`)

Input vocabulary rides a **new 930 `StratgType`** (AG phase, PG2) declaring:

- `ABSTRACT_PATTERN` — the cookie-cutter (ParamKind TBD — see open questions)
- `FIRST_ANCHOR_HUE` — `INT`, user-facing 1–36 (a `HueNumGUI` at the
  boundary; `AGAbstractPattern` itself stays code-facing 0–35), AG1's placement
- `ANCHOR_PATTERN_LEVEL` — `DOUBLE`, optional, 1.0–4.0 continuum
  (Analg≈1, Complem≈2, Triad≈3, Quad≈4); per-species semantics parked

Rows may carry any mix of 921/920 (placement), 555 (hue materialization
with the row's named pattern), and an ostDot stratg — varying per recipe.
Species sketch (two initially): `AGPatternCookAnalgVariety`,
`AGPatternCookQuadVariety` (or Complem as the worked example).

Synthesis mechanics (rotate → `AnchorHueSet` → synthetic name) live in a
**cross-family helper**, not a family superclass — both families' species
may use them without distorting the taxonomy.

---

## 8. Open questions — [open]

Deferred to the follow-on design-analysis document:

- **Synthetic-name resolution** — cook-time registration in `AGHuePatterns`
  vs **self-resolving decode** of the construction suffix. Up to 12 distinct
  synthetic names per AGPattern run favors decode; requires a stable,
  parseable grammar.
- **`ParamKind` for `ABSTRACT_PATTERN`** — recommendation: `NAMED_KEY` +
  an `AGAbstractPatterns` named catalog (spec stays string-serializable and
  self-describing); alternative: a new `ParamKind` for typed object values.
- **Row "treatment" expression** — recommendation: each row pattern is an
  explicit `(AGAbstractPattern, AG1 hueNum)` construction (uniform naming,
  recipe rows stay pure data); alternative: operations-on-input with their
  own suffix kinds.
- **930 type's runtime role** — input-vocabulary carrier only, vs a real
  pattern-aware AG-placement stratg that consumes the params at execute time.
- **`AnchorPatternLevel` semantics** — parked. Future model: each level
  value (rounded to 0.1) maps to a representative set of
  `AGAbstractPattern`s (e.g., 2.0 → the seven perfect-complem arrangements).
- **Goal-picker UI** — list vs grouped-by-family; params panel per family.
- **Spreads** — future feature; noted for forward-compat (§9).
- **Test coverage** — implementation discretion.

---

## 9. Forward-compat notes — [recorded, not designed]

- **Spreads / `spreadLocation`.** Each AG's centralHue may have a spread
  (CW/CCW limits, e.g. ±2 steps). `ShapeColorPrefs.spreadLocation ∈ [-1,+1]`
  positions a drawObj's hue inside its AG's spread (0 = centralHue — the
  current behavior). Future 550-range stratgs will consume this. Relevant to
  AGPattern vocabulary later; the param mechanism already has headroom.
- **`HueNumGUI` convention** — used as a warning flag where code-facing
  hueNums (0–35) vs user-facing hueNums could be confused; an
  implementation-phase aid inside `AGAbstractPattern`, not a design
  requirement.
- **Automated species assembly** — deferred; species are hand-built.
  AGPattern recipe rows as `(shape, rotation)` tuples are the first
  plausible data-driven candidate.

---

## 10. Agreed implementation sequencing

1. `VariationCycleSpec` + `CycleKind` + driver dispatch.
2. `variationGoalId` + catalog; rename existing cook to the Quadratic
   species.
3. `runCleanCycle(BroadCategorySpec, RMatrixFacts)` wiring; delete raw-arg
   overloads (migrate callers/tests).
4. Goal-picker UI.
5. Complem species + `AGAbstractPattern` + synthetic naming.
6. AGPattern family (two species).

---

## 11. Corrections captured during discussion

These superseded claims are recorded so later readers don't re-derive them:

- Params bind on **`StratgSpec`s**, not on `PartialGoalSpec`s; extraction
  keys on stratg **type**, not param key alone.
- `PG1A` is the **OVERRIDE-phase partial** — the freeze container only, not
  a params bucket.
- `bind()` **fails fast on undeclared params** — new vocabulary must be
  *declared* on its carrier type (`StratgType.required ∪ optional`).
- **555 does not place the anchorPattern** — 921/920 write `Channel.AG`
  (placement); 555 reads decided AGs and writes `Channel.HUE` per shape.
  Pattern-determining vocabulary therefore rides a 9xx/930 slot, not 555.
- The AGPattern cook binds a **possibly-different synthetic pattern per
  row** — the input anchorPattern is per-row *input*, not the row binding.
