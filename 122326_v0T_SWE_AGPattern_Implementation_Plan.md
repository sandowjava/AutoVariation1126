# 122326 v0T — SWE Implementation Plan: Spread, spreadLocation, and Synthetic AGHuePattern

**Status:** implementation plan. No code changed by this record.
**Depends on:**
- `121426_v0T_SWE_spreadLocation_Design_decisions.md` — **"the design document"** (Spread
  extents, `spreadLocation` semantics, forward/inverse mappings, editor/persistence analysis).
- `122226_v0T_SWE_AGPattern_Design_Analysis.md` — **"the analysis doc"** (anchorless `Spread`,
  `AnchoredSpread`, `AGHuePattern.synthetic`, Approach B via new `StratgType`, retention).

Terminology rules carry forward: **anchorPattern** (four hueNums, AG1..AG4 central hues) vs.
**hue pattern** (occupied hues); `AGHuePattern` = the code's anchorPattern instance; **drawObj**
for individual shapes; **RMatrixFacts** for the per-drawObj authored-data seam.

---

## 0. Pre-implementation decisions (resolved)

The three items the analysis doc flagged as gating the plan are decided:

### 0.1 O2 → `HueNumGUI.circularDifferenceTo` (resolved)

The signed circular offset needed by `contains`/`locationOf` lives on `HueNumGUI` —
**the project's "circular arithmetic lives in `HueNumGUI`" rule stays uniformly true**
(the `AGAbstractPattern` "does no modular arithmetic of its own" convention argues the same).
`HueNumGUI` is in-repo (`com.csurf.ostwald.domainmonotri.model`); the addition is
non-breaking.

```java
/**
 * Signed circular offset from this hue to {@code target}, in (-18, 18] hue steps.
 * Positive = CW. The antipodal hue returns +18.
 * Inverse of circularAddOrSubtract:
 *   this.circularAddOrSubtract(this.circularDifferenceTo(target)) == target
 */
public int circularDifferenceTo(HueNumGUI target) {
    int raw = Math.floorMod(
            target.getInternalCodeHueNum() - getInternalCodeHueNum(), 36);
    return raw <= 18 ? raw : raw - 36;
}
```

The **antipodal convention** (`k = +18`, i.e. `(-18, +18]`) is safe: the sum cap
`roundHalfAway(CW) + roundHalfAway(CCW) <= 35` guarantees at most one side's reach can contain
the opposite hue, so membership is unambiguous regardless — but the convention is recorded
here and asserted in tests.

### 0.2 O5 → synthetic name suffix `-syntNN` with row tag (resolved)

Synthetic names: `NN-NN-NN-NN-syntNN` — e.g. `13-10-06-08-synt03` — the row tag serving
debugging. No Spread-limit information in the name (impractical, unneeded); collisions not a
design consideration (per the analysis doc's assumptions).

**New finding shaping the mechanism:** `StratgContext` exposes only `facts()`, `runState()`,
`inputs()`, `nested()` — **no row index**, and the driver's row loop (`VariationDriver.run`,
`rows.get(i)`) does not pass it down. The row tag therefore arrives as a bound param:
`StratgParam.ROW_TAG` (INT, optional on the new type), bound by the spec factory, which knows
the row. Two factory forms:

- `AGHuePattern.synthetic(AnchorHueSet, Spread[])` → name `NN-NN-NN-NN-synt`
- `AGHuePattern.synthetic(AnchorHueSet, Spread[], int rowTag)` → name `NN-NN-NN-NN-syntNN`
  (row tag zero-padded to two digits)

### 0.3 `locationOf` class contract → strict (resolved)

**Contract:** `locationOf` **throws** when the hue is outside the placed Spread; `contains`
is public so callers check first (the design document's own proposal).

**Rationale (recorded in full):** this keeps the class strict and pushes the UI policy —
reject / clamp / enlarge — to where it belongs: the AG-APattern UI discussion, which involves
the user's goals and mental model (e.g., the scenario where the user's goal is to
"shrink-fit" the Spread's limits to enclose all member hues of an AG). Settling the class
contract now means it does not block `Spread`'s tests, and supports the development
sequence: model first, UI policy later. O1 (the UI-level policy) remains open and deferred
with the AG-APattern UI work.

---

## Phase 1 — `Spread` and `AnchoredSpread` (model core)

**Gate:** decisions §0.1–0.3. Tests first; all new code in
`com.csurf.variationmodule.varyengine.model` (the dependency-direction rule forbids
`variationmodule.model` for anything `AGHuePattern` holds).

### 1.1 `HueNumGUI` — add `circularDifferenceTo`

As specced in §0.1. `Math.floorMod` on code-facing hueNums; no other changes to the class.

### 1.2 `Spread` — new final, immutable class

```java
public final class Spread {
    public static final Spread ZERO = new Spread(0.0, 0.0);

    public Spread(double extentCCW, double extentCW);   // see validation below

    public double extentCCW();
    public double extentCW();
    public int ccwReach();                              // roundHalfAway(extentCCW)
    public int cwReach();                               // roundHalfAway(extentCW)

    public HueNumGUI hueNumAt(HueNumGUI anchor, double location);      // forward map
    public boolean contains(HueNumGUI anchor, HueNumGUI hue);          // membership
    public double locationOf(HueNumGUI anchor, HueNumGUI hue);         // strict inverse
    public Spread scaledBy(double factor);
    public AnchoredSpread atAnchor(HueNumGUI anchor);

    // equals/hashCode on the two extents; toString e.g. "Spread(ccw=2.5, cw=4.0)"
}
```

- **Validation (ctor):** extents finite and `>= 0`; `ccwReach() + cwReach() <= 35`
  (the sum cap on *rounded* extents — gives the unique-side property `locationOf` needs).
- **`hueNumAt`:** rejects `location` outside `[-1, 1]` — write `!(location >= -1 && location <= 1)`
  so NaN is rejected too (the editor's pre-existing NaN quirk must not propagate into the
  model). `k = roundHalfAway(location * e)` on the sign's side (positive → CW extent,
  negative → CCW extent, 0 → anchor); one `anchor.circularAddOrSubtract(k)` call.
- **`contains`:** `k = anchor.circularDifferenceTo(hue)`; `k = 0` → true; else `|k| <= reach`
  on `sign(k)`'s side.
- **`locationOf` (strict, §0.3):** `!contains` → `IllegalArgumentException` naming both hues.
  `k = 0` → `0.0`. Otherwise `clamp(k / e, -1, 1)` on `sign(k)`'s side — the clamp handles
  the `|k| <= reach` but `|k| > e` case from non-integer extents (e = 0.5 → reach 1 →
  `1 / 0.5` clamps to 1.0).
- **`roundHalfAway`:** private static helper — `sign * floor(|v| + 0.5)`, with the documented
  tolerance constant for floating-point noise at the half-integer boundary (the design
  document's scaling/rounding rationale; name the epsilon, e.g. `ROUND_TOLERANCE = 1e-9`).
- **`scaledBy`:** `new Spread(extentCCW * f, extentCW * f)`; validates `f` finite and `>= 0`;
  enlarging past the sum cap throws via the ctor (placeholder until the deferred stopping
  rule lands).
- **Effective zero needs no special-casing** — extents `< 0.5` round to reach 0 naturally.

### 1.3 `AnchoredSpread` — new final, immutable class

```java
public final class AnchoredSpread {
    AnchoredSpread(HueNumGUI anchorHue, Spread spread);  // made by Spread.atAnchor

    public HueNumGUI anchorHue();
    public Spread spread();
    public HueNumGUI hueNumAt(double location);   // delegates: spread.hueNumAt(anchorHue, location)
    public boolean contains(HueNumGUI hue);       // delegates
    public double locationOf(HueNumGUI hue);      // delegates (strict)
    // equals/hashCode on (anchorHue, spread)
}
```

Thin delegate — **no duplicated math**; `Spread` remains the sole implementation. The two
consumers (row-run forward map, finalization inverse map) both want the per-AG placed object.

### 1.4 Phase-1 tests

- `circularDifferenceTo`: both directions over all hue pairs; antipode → +18; inverse property
  `a.circularAddOrSubtract(a.circularDifferenceTo(b)) == b` for all pairs.
- Forward map: `location * e` rounding, half-away at exactly ±0.5 (with tolerance), wrap-around
  CW past 36 and CCW past 1.
- Round-trip: `hueNumAt(locationOf(h)) == h` for every member hue, over all 36 anchors and a
  spread of integer extents (plus spot non-integer extents).
- Non-integer extents: the clamp cases (`e = 0.5` and `e = 2.5`, where `reach > e`).
- Sum cap: `reach_CW + reach_CCW = 35` constructs; `36` throws. Negative/NaN/infinite extents
  throw. `scaledBy` factor validation; scale-past-cap throws.
- Zero extents: `hueNumAt(location) == anchor` for all locations (the compat identity);
  `contains` only the anchor; `locationOf(anchor) == 0`, `locationOf(other)` throws.
- Strict contract: `locationOf` throws outside; `contains` false outside — tested explicitly.
- `AnchoredSpread`: pure delegation — equals/hashCode, delegate equivalence with direct
  `Spread` calls.

**Gate:** phase-1 tests green alongside the existing 146-test suite.

---

## Phase 2 — `AGHuePattern` and `ShapeColorPrefs`

### 2.1 `AGHuePattern`

- **Internal full ctor** `AGHuePattern(String name, AnchorHueSet, Spread[])` — validates
  exactly four non-null `Spread`s (defensive copy; `Spread` itself is immutable).
- **Existing ctor delegates:** `AGHuePattern(String, AnchorHueSet)` →
  `this(name, anchorHueSet, {ZERO, ZERO, ZERO, ZERO})` — **the zero-extent compatibility
  path lands in this one place.** `AGHuePatterns`' catalog construction
  (`new AGHuePattern(name, h1..h4)`) is untouched and automatically yields zero spreads.
- **`synthetic` factories** per §0.2: name generated `NN-NN-NN-NN` + `-synt` / `-syntNN`.
  Name derivation = the existing prefix grammar from the four anchor hues.
- **Accessors:** `spreadForAG(int ag)` (1–4, mirrors `anchorHueForAG`),
  `anchoredSpreadForAG(int ag)` (returns `spread.atAnchor(anchorHueForAG(ag))`),
  convenience `hueNumAt(int ag, double location)` (keeps both join sites to one line).
- **Unchanged:** `anchorHueForAG`, `hueNumForAG`, `hueNums`, `getAnchorHueSet`, `name`,
  name-only `equals`/`hashCode`. Javadoc states the cataloged-vs-ephemeral rule: ephemeral
  instances never reach `AGHuePatterns.put`/`writeDoc`.

### 2.2 `ShapeColorPrefs`

- Add `private final double spreadLocation` + accessor `spreadLocation()`.
- New 4-arg ctor `(valueTarget, defaultAG, agPrefs, spreadLocation)` — validates
  `!(location >= -1 && location <= 1)` → throw (rejects NaN, unlike the existing
  range-check idiom — deliberate, documented).
- Existing 3-arg ctor delegates with `0.0` — **all existing call sites keep compiling with
  the compat value.**

### 2.3 Phase-2 tests

- `synthetic` name format (`-synt`, `-synt07`), validation (wrong count / null spreads).
- `spreadForAG`/`anchoredSpreadForAG`/`hueNumAt(ag, loc)` correctness and bounds.
- Cataloged pattern → four zero spreads → `hueNumAt` returns anchor hues for any location
  (the compat invariant at the pattern level).
- `ShapeColorPrefs`: 3-arg → `spreadLocation() == 0.0`; 4-arg validation incl. NaN.

---

## Phase 3 — `RMatrixFacts` seam, the 555 join, persistence

### 3.1 `RMatrixFacts` + `SmartPicRMatrixFacts`

```java
/** Per-drawObj normalized location within its AG's Spread; 0.0 = on the anchor hue. */
default double spreadLocation(int shape) { return 0.0; }
```

- `default` method (the `shapeName` precedent): `AuthoredRMatrixFactsTable` — the second
  implementer and slice-1 golden fixture — compiles untouched, and the default matches the
  file format's absent-field = 0.0 convention.
- `SmartPicRMatrixFacts` overrides, delegating to `ShapeColorPrefs.spreadLocation()`.

### 3.2 `AssignAnchorHuesStratg` (555) — the join

```java
AGHuePattern pattern = AGHuePatterns.get(params.getStringParam(StratgParam.AGHUE_PATTERN));
...
state.setHue(shape, pattern.anchoredSpreadForAG(ag.get())
        .hueNumAt(RMatrixFacts.spreadLocation(shape)));
```

Same loop, same undecided-AG skip, same frozen-drawObj writes — only the hue expression
changes. Under zero-extent catalog spreads the output is byte-identical; **the existing
suite is the regression gate.**

### 3.3 Persistence propagation (`spreadLocation` through the file path)

- `SmartPicFactory.ShapeRow`: `public double spreadLocation` — absent field → 0.0, old files
  load unchanged.
- `createSmartPicByPosition` **and** `createSmartPicByUuid`: pass `row.spreadLocation` to the
  4-arg `ShapeColorPrefs` ctor.
- `validate`: add the `[-1, 1]` range check (writes `!(v >= -1 && v <= 1)` — rejects NaN).
- `RelationMatrixDraft.DraftRow`: field + ctor copy + accessor/setter + `toDocument` copy.
- `RelationMatrix.toDocument`: `row.spreadLocation = prefs.spreadLocation()`.
- **Write policy:** always write the field (simple, uniform `ShapeRow` shape). Recorded
  caveat: Jackson's default `FAIL_ON_UNKNOWN_PROPERTIES` means builds without the field
  cannot read re-saved files — revisit to omit-at-0.0 only if old builds must read new
  files.

### 3.4 Phase-3 tests

- Round-trip: write → load preserves `spreadLocation`; old file (absent field) → 0.0.
- `DraftRow` copy in both directions; `RelationMatrix.toDocument` propagation.
- 555 regression: identical assigned hues under zero-extent spreads (existing suite green).

---

## Phase 4 — new `StratgType` + params + stratg class (Approach B)

The spread-varying path: per-row `Spread[]` + cycle-shared `AnchorHueSet`, via a **new**
type — 594's contract untouched (TuneUp keeps it).

### 4.1 `ParamKind` additions

```java
/** An immutable AnchorHueSet, bound by value (cycle-shared placed anchorPattern). */
ANCHOR_HUE_SET,
/** An immutable ordered List<Spread> (AG1..AG4), bound by value — the per-row spread geometry. */
SPREAD_SET
```

`List<Spread>` (not `Spread[]`) as the bound type: `List.copyOf` preserves the bound-value
immutability contract (the `Set.copyOf` precedent) — arrays are mutable.

### 4.2 `StratgParam` additions

```java
ANCHOR_HUE_SET("anchorHueSet", ParamKind.ANCHOR_HUE_SET),
SPREAD_SET("spreadSet", ParamKind.SPREAD_SET),
/** Row tag (1..12) for the synthetic AGHuePattern's -syntNN name; debugging aid. */
ROW_TAG("rowTag", ParamKind.INT)
```

### 4.3 `StratgSpec` additions

- `bind(StratgParam, AnchorHueSet)` + `getAnchorHueSetParam` — mirrors the
  `AGAbstractPattern` pair.
- `bind(StratgParam, List<Spread>)` (stores `List.copyOf`) + `getSpreadsParam`
  (returns `List<Spread>`). Kind check `SPREAD_SET`; validates the list is exactly 4
  non-null at bind time (fail fast beats row-run failure).
- `ROW_TAG` uses the existing `bind(param, int)` / `getIntParam`.

### 4.4 `StratgType` addition

```java
ASSIGN_ANCHORED_SPREAD_HUES(595, "595", Phase.HUE,
        EnumSet.of(StratgParam.ANCHOR_HUE_SET),
        EnumSet.of(StratgParam.SPREAD_SET, StratgParam.ROW_TAG)),
```

- **Id `595`** — adjacent to 594 in the HUE band; exact number is a picking detail (ids are
  the sequencing contract; one anchor-assign stratg per row, same as the 594/555 rule).
- **`SPREAD_SET` optional** — absent → four `Spread.ZERO`s: keeps bindings degenerate-valid
  until a species supplies real spreads (the absent-field convention, applied to params).
- **`ROW_TAG` optional** — absent → `-synt` name.

### 4.5 The stratg class — `AnchoredSpreadHueAssigner` (working name)

In `varyengine.model.stratgs`; registered in `StratgResolver`'s static map.
(`AnchoredSpreadHueAssigner` is the proposed name — the "594 class" naming-convention
question noted earlier is folded in here; alternates: `SpreadAnchorHueAssigner`,
`SyntheticSpreadAssigner`.)

```java
@Override
public void execute(StratgContext ctx, StratgSpec params) {
    StratgSupport.requireType(params, type());
    AnchorHueSet anchorHueSet = params.getAnchorHueSetParam(StratgParam.ANCHOR_HUE_SET);
    List<Spread> spreads = params.isBound(StratgParam.SPREAD_SET)
            ? params.getSpreadsParam(StratgParam.SPREAD_SET)
            : List.of(Spread.ZERO, Spread.ZERO, Spread.ZERO, Spread.ZERO);
    AGHuePattern pattern = params.isBound(StratgParam.ROW_TAG)
            ? AGHuePattern.synthetic(anchorHueSet, spreads.toArray(new Spread[0]),
                    params.getIntParam(StratgParam.ROW_TAG))
            : AGHuePattern.synthetic(anchorHueSet, spreads.toArray(new Spread[0]));
    RMatrixFacts rMatrixFacts = ctx.facts();
    RunState state = ctx.runState();

    for (int shape : state.shapeIds()) {
        Optional<Integer> ag = state.ag(shape);
        if (ag.isEmpty()) {
            continue;   // undecided AG → skip (594 parity)
        }
        state.setHue(shape, pattern.anchoredSpreadForAG(ag.get())
                .hueNumAt(rMatrixFacts.spreadLocation(shape)));
    }
}
```

### 4.6 Phase-4 tests

- Param machinery: bind/get both new kinds; undeclared-param binding fails; wrong-kind
  bind fails; `Spread` list wrong length / null element fails at bind.
- `execute`: undecided AG skipped; frozen drawObjs still written; per-row `Spread[]`
  produces different hues across two specs sharing the `AnchorHueSet`; absent `SPREAD_SET`
  → anchor hues (zero identity); generated name `-syntNN` carries the bound tag.
- `StratgResolver.resolve` returns the new executable.

---

## Phase 5 — retention into `VariationResult` (deferred mechanics, O4)

The two-halves use case — user selects a variation result, continues interactive work with
the `(AGHuePattern, RelationMatrix)` pair — needs the per-row pattern retained past
`execute()`. Decided direction (analysis doc §8): `VariationResult` is the carrier;
snapshots link ephemeral patterns **by value**. The channel is open (O4):

- **(a) recommended — `StratgContext` artifact slot:** an additive `recordArtifact(...)`
  (or produced-patterns map) on the ctx seam; the stratg already builds the instance and
  hands it up; `BasicStratgContext` gains the slot. No change to `Stratg.execute`'s
  signature.
- **(b) runner collection:** `ColorChangeEngine`/`VariationDriver` gathers the constructed
  pattern post-`execute` — needs the stratg to expose it, converging on (a).
- **(c) re-derivation fallback:** the pattern is a pure function of the bound params —
  retaining the spec retains the pattern; needs no new seam but adds a reconstruction path.

Timing: not needed for phases 1–4 to land; required before the first spread-varying species
ships with the linking use case. Decide (a) vs. (c) at species-enablement time.

---

## Deferred work (not in this plan)

- **Editor column** for `spreadLocation` — analyzed and verified in the design document
  (append after AG-pref columns; `cellEdited` explicit branch; `!(v >= -1 && v <= 1)`).
- **AG-APattern UI finalization** — the `contains`/`locationOf` consumer (O1 policy:
  reject/clamp/enlarge, including the "shrink-fit" user-goal scenario).
- **Snapshot payload** for the pattern half (O6) — embed `(name, anchorHues, extents)`.
- **`AGHuePatternDoc` spread persistence** — a format step beyond the reserved v2 `levels`.
- **Driver species** — which VariationGoal species exercises Phase 4 end-to-end first.

---

## Regression posture

The core invariant: **zero-extent `Spread`s + `spreadLocation = 0.0` are exactly the current
behavior** — `hueNumAt` degenerates to `anchorHueForAG`. Every phase is independently
verifiable against the existing suite; phases 1–3 introduce no behavior change by
construction, phase 4 adds capability behind a new `StratgType` nothing references yet.

Verification per phase: `mvn test` green (baseline 146 tests), plus the phase's own tests.
