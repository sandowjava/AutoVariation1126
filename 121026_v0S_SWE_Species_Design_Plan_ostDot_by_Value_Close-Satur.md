# Species Design/Implementation Plan — ostDot-by-Value, Close-Saturation (121026, v0S)

Implementation plan for the closeSatur species. Companion to the analysis doc
`121026_v0S_SWE_Species_Analysis_ostDot_by_Value_Close-Satur.md`, which records
all decisions and rationale. **Design is closed; nothing here reopens it.**

## 0. Decisions being implemented

| Decision | Value |
|---|---|
| StratgType | `ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR(256, "256", Phase.COLOR)` |
| Params | required `VALUE_RANGE` + `SATURATION_REFERENCE` (`INPUTS_MEMBER`); none optional; no `CONTROL_LEVEL` |
| Missing palette dot | loud `IllegalStateException` naming drawObj id + role |
| Stratg class | `AssignOstDotsByValueSaturStratg` |
| Cook seam | species-recipe descriptor `{pickPolicy, freezeReference, freezeCoverage}` in `FrozenShapesCategory` |
| Freeze semantics | `FREEZE_REFERENCE → TEMPLATE_PALETTE`, every row |
| CycleKind | `INDEPENDENT_FREEZE` — all 12 rows frozen, no base produced or consumed |
| Species naming | `FrozenShapesCookCloseSatur` / `VariationGoal.FROZEN_SHAPES_CLOSE_SATUR` (proposed; confirm display name) |

Already implemented: `MonotriBook.getOstDotByValueSaturTargets` (the selection
method — candidate query + nearest-saturation pick, first-in-fill-order ties,
loud on empty candidates).

## 1. Change list, file by file

### 1.1 `StratgParam` (varyengine.model) — add one constant

```java
SATURATION_REFERENCE("saturationReference", ParamKind.INPUTS_MEMBER),
```

Place adjacent to `FREEZE_REFERENCE` (the other `INPUTS_MEMBER` param) with a
javadoc line: names the `Inputs` member supplying each drawObj's saturation
target (an `InputRole`; bound to `TEMPLATE_PALETTE` by closeSatur).

### 1.2 `StratgType` (varyengine.model) — add one constant

```java
ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR(256, "256", Phase.COLOR,
        EnumSet.of(StratgParam.VALUE_RANGE, StratgParam.SATURATION_REFERENCE),
        EnumSet.noneOf(StratgParam.class)),
```

Deliberately **no `CONTROL_LEVEL`** — on 255 it is bound-but-inert. Note in the
comment that the name reserves the `ASSIGN_OST_DOTS_VALUE_*` family for future
saturation-flavor stratgs.

### 1.3 NEW `stratgs/AssignOstDotsByValueSaturStratg.java`

Mirror `AssignOstDotsStratg` (255) line for line where semantics match:

```
execute(ctx, spec):
    range = spec.getDoubleParam(VALUE_RANGE)
    role = spec.getInputRoleParam(SATURATION_REFERENCE)
    coloring = ctx.inputs().coloring(role)          // empty → IllegalStateException naming role
                                                   // (driver checks stock-time; still fail loud)
    for each drawObj id:
        hue = state.hue(id)                        // Optional — skip when UNDECIDED (255 parity)
        target = coloring.ostDot(id)               // Optional — empty → IllegalStateException
                                                   // naming drawObj id + role (analysis §6)
        saturTarget = target.getAbsColorSaturation()
        dot = MonotriBook.getInstance()
                .getOstDotByValueSaturTargets(hue, saturTarget,
                        ctx.facts().valueTarget(id), range)
        state.setOstDot(id, dot)
```

- No freeze-awareness, no base reads — identical layering to 255 (analysis §7).
- Writes ostDots for frozen drawObjs too; `effectiveOstDot` shadows them at
  materialization. Same as 255.
- Stateful-singleton safe (stateless), like all executables.

### 1.4 `StratgResolver` — register

```java
EXECUTABLES.put(StratgType.ASSIGN_OST_DOTS_VALUE_CLOSE_SATUR,
        new AssignOstDotsByValueSaturStratg());
```

### 1.5 `FrozenShapesCategory` — the descriptor seam (analysis §9)

Add a three-field species-recipe descriptor and thread it
`cook(...) → buildRow(...)`:

- **`OstDotPickPolicy`** enum: `FIRST_IN_SCAN`, `CLOSEST_SATURATION`. Each
  constant owns `stratgType()` (255 / 256) and
  `colorSpec(double valueRange)` → the finished PG4 `StratgSpec`.
  `FIRST_IN_SCAN` emits exactly today's literal — `255(CONTROL_LEVEL=1,
  VALUE_RANGE)` — so Quadratic's output stays bit-identical.
  `CLOSEST_SATURATION` emits `256(VALUE_RANGE).bind(SATURATION_REFERENCE,
  TEMPLATE_PALETTE)`.
- **`FreezeCoverage`** enum: `TABLE_DRIVEN`, `ALL_ROWS`.
- **Descriptor**: `{pickPolicy, freezeReference, freezeCoverage}` with two
  constants — `QUADRATIC = {FIRST_IN_SCAN, BASE, TABLE_DRIVEN}` and
  `CLOSE_SATUR = {CLOSEST_SATURATION, TEMPLATE_PALETTE, ALL_ROWS}`.

Placement recommendation: `OstDotPickPolicy`/`FreezeCoverage` as nested enums
inside `FrozenShapesCategory` and the descriptor as a public static nested
class (or a package-private top-level type) in `varyengine.model` — the cooks
package already depends on `FrozenShapesCategory`, so no new dependency edge.

`buildRow` changes (minimal):

```java
goals.add(new PartialGoalSpec(PartialGoalType.PG4).addStratgSpec(
        descriptor.pickPolicy().colorSpec(valueRange)));

boolean freeze = row.freeze || descriptor.freezeCoverage() == FreezeCoverage.ALL_ROWS;
if (freeze) {
    StratgSpec freeze = new StratgSpec(StratgType.FREEZE_SHAPES);
    freeze.bind(StratgParam.FREEZE_REFERENCE, descriptor.freezeReference());
    ...                                    // frozen-set/shapes binding unchanged
}
```

Cook signature: keep `cook(BroadCategorySpec)` delegating to
`cook(spec, Descriptor.QUADRATIC)`; the new overload does the work. All
extraction logic stays as-is with **one adjustment**: the `VALUE_RANGE`
extraction loop currently keys on `StratgType.ASSIGN_OST_DOTS` — it must match
the descriptor's pick type (`stratg.getStratgType() ==
descriptor.pickPolicy().stratgType()`), since closeSatur's dialog spec carries
a 256 spec, not a 255 spec.

`RECIPE` is untouched: the `freeze` flag stays Quadratic's recipe data, read
only when coverage is `TABLE_DRIVEN`.

### 1.6 NEW `cooks/FrozenShapesCookCloseSatur.java`

Mirror `FrozenShapesCookQuadraticVariety`:

```java
public VariationCycleSpec cook(BroadCategorySpec spec, CookSpeciesInputs cookSpeciesInputs) {
    List<ArtisticGoalSpec> rows = category.cook(spec, FrozenShapesCategory.Descriptor.CLOSE_SATUR);
    return new VariationCycleSpec(CycleKind.INDEPENDENT_FREEZE, rows,
            Set.of(InputRole.TEMPLATE_PALETTE), Map.of());
}
```

Dialog-spec factories (same two-variant shape as Quadratic/TuneUp):

```java
dialogSpec(String agHuePattern, int frozenSet, String templateName)
dialogSpec(String agHuePattern, Set<Integer> frozenShapes, String templateName)
```

Each builds `BroadCategorySpec(FROZEN_SHAPES)` +
`setVariationGoalId(FROZEN_SHAPES_CLOSE_SATUR)` +
`bindInputIdentity(TEMPLATE_PALETTE, templateName)` + 555 spec
(`AGHUE_PATTERN`) + 031 spec (frozen choice only — `FREEZE_REFERENCE` is a
cook-emission binding, not a dialog binding, same as Quadratic/TuneUp).
`VALUE_RANGE` may be bound into a 256 spec when the dialog exposes it;
otherwise extraction defaults to `VariationConstants.VALUE_RANGE`.

Required cook-input roles: **none** — `TEMPLATE_PALETTE` is a row-run
ingredient (analysis §10), consumed by the stratg via `ctx.inputs()`, stocked
by `BoundaryInputsLoader` from `inputIdentities`.

### 1.7 `VariationGoal` — add one constant

```java
FROZEN_SHAPES_CLOSE_SATUR("FrozenShapesCloseSatur",
        EnumSet.noneOf(InputRole.class),
        EnumSet.noneOf(InputRole.class)),
```

### 1.8 `CookSpeciesRegistry` — register

```java
catalog.register(new VariationGoalCatalog.Entry(
        VariationGoal.FROZEN_SHAPES_CLOSE_SATUR,
        "FrozenShapes — Close-Saturation Variety",
        "FrozenShapes",
        new FrozenShapesCookCloseSatur()));
```

### 1.9 No changes needed

- `BoundaryInputsLoader` — `TEMPLATE_PALETTE` already loads a fresh Template.
- `VariationDriver` — `INDEPENDENT_FREEZE` coherence (every row carries freeze)
  already enforced; pantry `{TEMPLATE_PALETTE}` every row falls out of
  `requiredInputs` + `inputIdentities`.
- `ColorChangeEngine`/`VariationRunState` — `FREEZE_REFERENCE` resolution and
  the effective-read freeze mechanism are already role-generic.
- `Inputs`/`ReferenceColoring`/`TemplateReferenceColoring` — consumed as-is.
- Menu/UI — the species-chooser window is separate Phase-6 work. When wired,
  `SmartPicTopUIController.dialogSpecFor` gains a closeSatur branch calling the
  new `dialogSpec(...)` factory (currently throws for non-Quadratic species).

## 2. Sequencing

1. `StratgParam.SATURATION_REFERENCE` + `StratgType` 256 + stratg class +
   `StratgResolver` registration — the executable layer, independently
   compilable.
2. `FrozenShapesCategory` descriptor seam — Quadratic path emits bit-identical
   rows (verify via existing tests before adding the species).
3. `FrozenShapesCookCloseSatur` + `VariationGoal` constant +
   `CookSpeciesRegistry` entry.
4. `CloseSaturCycleTest` (below).
5. Species-chooser wiring + `dialogSpecFor` branch — deferred to the Phase-6
   species-UI task, not part of this plan.

## 3. Test plan

New `CloseSaturCycleTest` (mirroring `TuneUpCycleTest`):

- Cycle shape: `INDEPENDENT_FREEZE`, 12 rows, `requiredInputs =
  {TEMPLATE_PALETTE}`.
- Every row's PG4 spec is 256 with `VALUE_RANGE` bound and
  `SATURATION_REFERENCE = TEMPLATE_PALETTE`; **no `CONTROL_LEVEL` bound**.
- Every row — **including row 1** — carries 031 with
  `FREEZE_REFERENCE = TEMPLATE_PALETTE` and the frozen choice.
- Run a full cycle against a test SmartPic + Template: pantry has
  `TEMPLATE_PALETTE` every row, no `BASE`; frozen drawObjs materialize the
  Template palette's colors; non-frozen drawObjs get a decided ostDot.
- Selection property: for a non-frozen drawObj, the chosen ostDot's
  `getAbsColorSaturation()` is the candidate minimum distance to the Template
  palette's saturation (assert against `getOstDotsByValueRange` results
  directly).
- Error paths: missing `TEMPLATE_PALETTE` coverage for a drawObj id → loud;
  empty candidate set → loud.

Regression: existing Quadratic tests must pass unchanged — the descriptor seam
emits bit-identical rows for `{FIRST_IN_SCAN, BASE, TABLE_DRIVEN}`.

## 5. Post-implementation notes — recipe for the next species

Implemented as planned; commit `dff2cea` (COMMIT_MESSAGE_0S, 121026) is the
final v0S commit — 148/148 tests green. The closeSatur work exercised every
seam a new species touches; the full checklist is:

1. **Executable layer (if the species needs a new stratg)** — add the
   `StratgParam`(s) with the right `ParamKind`, the `StratgType` constant
   (id = externalId, Phase, required/optional params), the `Stratg`
   executable class, and its `StratgResolver` registration.
2. **Recipe seam** — a new `FrozenShapesCategory.Descriptor` constant
   `{pickPolicy, freezeReference, freezeCoverage}`; add a new
   `OstDotPickPolicy`/`FreezeCoverage` enum value only when the species
   introduces a genuinely new dimension value.
3. **Species cook** — cycle kind (`BOOTSTRAP_THEN_FREEZE` /
   `INDEPENDENT_FREEZE`), `requiredInputs`/`producedColorings` (Roles, not
   keys), and the interim `dialogSpec` factories for the frozen choice.
4. **Registration** — a `VariationGoal` constant (declare only true
   cook-input Roles) + a `CookSpeciesRegistry` entry.
5. **UI seam** — a `dialogSpecFor` branch in `SmartPicTopUIController` and,
   per menu item, `createVariationsFor(goal)` which pins the species before
   running (each item must be deterministic).
6. **Cycle test** — mirror `CloseSaturCycleTest`/`TuneUpCycleTest`: real
   Template + SmartPic, `runCleanCycle`, structural + behavioral asserts.

Gotchas discovered during implementation:

- **255's `CONTROL_LEVEL` is required-but-inert** (the engine's run-state
  read was removed); do not copy it into new stratgs — 256 declares only
  genuinely-consulted params.
- **`VALUE_RANGE` extraction keys on `descriptor.pickPolicy().stratgType()`**
  — a new pick policy that needs the range binds it in `colorSpec`, no
  recipe change needed.
- **Row-1 freeze is the bootstrap flag** — RECIPE row 1 `freeze=false`
  encodes Quadratic's bootstrap semantics; a species freezing row 1 does it
  via `FreezeCoverage.ALL_ROWS`, never by editing the shared table.
- **`TEMPLATE_PALETTE` is a row-run Inputs member, not a cook input** — the
  species' `VariationGoal` declares no cook-input Roles; the boundary loads
  the named Template fresh per row via `inputIdentities`.
- **`RunParams` is currently two parameters** (anchorPattern + frozen
  choice) — a species needing more chooser input must extend it and
  `chooseRunParameters`.

## 4. Open mechanical details (non-design)

- `freezeCoverage` expressed as enum (`TABLE_DRIVEN`/`ALL_ROWS`) vs predicate —
  enum recommended (analysis §9).
- Descriptor type: nested in `FrozenShapesCategory` vs top-level —
  nested recommended (recipe machinery stays in one file).
- Display name / externalId wording for the species (`"FrozenShapesCloseSatur"`,
  `"FrozenShapes — Close-Saturation Variety"` proposed).
- Whether the closeSatur dialog exposes `valueRange` initially — defaults fine.

## 5. Verification

```sh
mvn -q compile                          # note: check exit status directly, not via tail
mvn test                                # full suite — expect prior green count + new tests
```

Then the commit-doc workflow (`COMMIT_MESSAGE_121026_v0S-...`) per convention,
once the user confirms the plan.
