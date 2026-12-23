# 122226 v0T — SWE Design Analysis: Synthetic AGHuePattern, Spread, and the spreadLocation Engine Seam

**Status:** analysis + decided items; open questions in §10. No code changed — design record only.
**Depends on:**
- `121426_v0T_SWE_spreadLocation_Design_decisions.md` — **"the design document"** throughout this record.
- `120926_v0R_SWE_Cook_species_Encapsulation_Analysis.md` — D-COOK-11/12 (param binding forms).
- `COMMIT_MESSAGE_121726_v0T-prelim2.md` — confirms the design document is design-only; no code changed there.

---

## 1. Purpose and scope

This record captures the design discussion for creating **synthetic (ephemeral) `AGHuePattern`
instances** — instances constructed at row run time inside a Stratg rather than loaded from the
`AGHuePatterns` catalog — together with the anchorless `Spread` and `AnchoredSpread` model they
require, the data flow that supplies their ingredients, the retention needed for the future
"selected variation → further interactive work" use case, and the finalization workflow (the
"AG-APattern UI" use case) where `spreadLocation` values are derived.

Out of scope (deferred, per the design document): the `spreadLocation` editor UI, `AGHuePatternDoc`
serialization beyond v1, enlarge/shrink stopping rules, and the VariationGoal species UI.

### Terminology (project rules, carried forward)

- **anchorPattern** — exactly four hueNums, AG1..AG4 central hues. `AGHuePattern` = the code's
  anchorPattern instance (cataloged or synthetic); `AnchorHueSet` = the four hues alone;
  `AGAbstractPattern` = the unplaced "cookie-cutter" rotated onto the circle.
- **hue pattern** — the collection of hues actually occupied by drawObjs' colors. Never assume the
  hue pattern equals or is a subset of the anchorPattern's hues; with the Spread mechanism it
  generally is not.
- **RMatrixFacts** — the engine's read-only per-drawObj authored-data seam (never "facts" alone).
- **drawObj** — an individual shape; "shape" is retained only in code identifiers.

---

## 2. Context and current code

### 2.1 The two anchor-hue consumers

Exactly two call sites consume an AG's anchor hue today:

- **Stratg 555, `AssignAnchorHuesStratg`** — resolves a named `AGHuePattern` from `AGHuePatterns`,
  then writes each decided AG's center hue: `state.setHue(shape, hueSet.anchorHueForAG(ag))`.
  Undecided AGs are skipped; assignments include frozen drawObjs (the run-state effective layer
  handles freeze semantics).
- **Stratg 594, `SyntheticAGHuePatternAssigner`** — synthesizes an `AnchorHueSet` directly via
  `AGAbstractPattern.rotateTo(firstAnchorHue)` from its `StratgSpec` params, then writes the same
  way. **No `AGHuePattern` instance exists on this path** — the rotate output is a bare
  `AnchorHueSet`.

Downstream consumers — stratgs 255 (`AssignOstDotsStratg`) and 256
(`AssignOstDotsByValueSaturStratg`) — read `state.hue(shape)` and are indifferent to how the hue
was produced.

### 2.2 The seam problem

The design document attaches Spreads to `AGHuePattern`. That covers the 555 path (catalog lookup
returns a spread-carrying pattern) but not 594, which never touches `AGHuePattern`. Making the two
paths symmetric — both end with an `AGHuePattern` in hand and call the same consumption code — is
the structural problem this record resolves.

### 2.3 Code-verified facts feeding this design

From the implementation-plan appraisal (prior review of the design document against the code):

- **Zero-extent identity is exact.** With extents 0, `hueNumAt(location)` = anchor for every
  location — bit-identical to `anchorHueForAG`. The existing suite is a valid regression gate.
- **`RMatrixFacts` is the established per-drawObj seam** (`valueTarget`, `defaultAG`, `agPref`,
  `shapeName`). Two implementers exist: `SmartPicRMatrixFacts` (delegates to `ShapeColorPrefs`)
  and `AuthoredRMatrixFactsTable` (the golden fixture).
- **Package direction rule:** dependencies flow varyengine → variationmodule.model
  (the SmartPicContext rule). Anything `AGHuePattern` holds must live in `varyengine.model` or
  deeper — never in `variationmodule.model`.
- **`HueNumGUI` offers only `circularAddOrSubtract(int)`** — the forward direction. The inverse
  map needs a signed circular difference, which no existing method provides (see O2).
- **`AGHuePattern` equality is name-only** (`equals`/`hashCode` on `name`); the catalog is
  name-keyed; `AGHuePatternDoc.name` is the canonical key and the `NN-NN-NN-NN` name prefix is
  integrity-checked against the stored hues.
- **`AGHuePatternDoc` v1 stores only `anchorHues` + `name` + provenance.** Its javadoc reserves
  `formatVersion 2` for a `levels` field — spread persistence is a further format step, not the
  reserved one.
- **`ShapeRow` is a primitive-double DTO** — an absent `spreadLocation` field deserializes to 0.0,
  so existing SmartPic files load unchanged. Jackson's default `FAIL_ON_UNKNOWN_PROPERTIES` means
  the reverse (old build reading new files) fails.
- **Editor verified traps** (for the deferred UI work): `cellEdited` dispatches on literal columns
  3/4/`column - 4`; the `NaN` acceptance quirk (`Double.parseDouble("NaN")` passes the existing
  `v < 0 || v > 1` checks — write `!(v >= -1 && v <= 1)`); appended columns must come after the
  four AG-pref columns.

---

## 3. `Spread` — anchorless (DECIDED)

**D-AGP-1: `Spread` carries no anchor hue.** The essence of a `Spread` instance is its two
real-valued extents, `{extentCCW, extentCW}` — an unplaced "reach shape." The `AnchorHueSet`
supplies the anchor hue for each AG; the `Spread` supplies only the two limits for that AG.

Rationale (why anchorless is better than the originally imagined anchored `Spread`):

- **No redundant anchors.** If `Spread` carried its own anchor, `AGHuePattern(AnchorHueSet,
  Spread[])` would admit disagreeing pairs and need a drift check. Anchorless removes the
  redundancy entirely: `AnchorHueSet` is the *only* anchor source, `Spread` the *only* extent
  source. The constructor needs only `spreads.length == 4`, all non-null.
- **The "anchor inside the limits" invariant evaporates** — trivially true once limits are
  relative to a supplied anchor. The remaining constructor invariant is only the sum cap:
  `roundHalfAway(CW) + roundHalfAway(CCW) <= 35`, purely about extents.
- **It completes the abstract/placed vocabulary.** `AGAbstractPattern` is the unplaced cutter of
  AG positions; `rotateTo` places it → `AnchorHueSet`. An anchorless `Spread` is the unplaced
  reach; `atAnchor` places it → `AnchoredSpread`. Same idiom, second member of the family.

**D-AGP-2: `Spread` owns all the offset math**, anchor-parameterized, as the single
implementation (tested once, reused everywhere):

- `hueNumAt(anchor, location)` — forward map: `k = roundHalfAway(location * e)` on the sign's
  side, then `anchor.circularAddOrSubtract(k)` — the single `HueNumGUI` circular call per the
  design document. Returns `HueNumGUI`, which drops straight into `state.setHue` (the
  name/return-type mismatch is accepted; see O7).
- `contains(anchor, hue)` — membership test against the placed window (reach = `roundHalfAway(e)`
  per side, signed circular `k` on the correct side).
- `locationOf(anchor, hue)` — inverse map: `clamp(k / e, -1, 1)`, `k = 0` → 0, zero-reach side
  handling per the design document.
- `scaledBy(factor)` — new `Spread`; factor validated (finite, ≥ 0). Enlarging past the sum cap
  throws in the constructor until the deferred stopping rule lands — acceptable placeholder.
- `atAnchor(anchor)` — produces the `AnchoredSpread` delegate (§4); mirrors
  `AGAbstractPattern.rotateTo`.

Also decided:

- **Package:** `com.csurf.variationmodule.varyengine.model` — beside `AGHuePattern`,
  `AnchorHueSet`, `AGAbstractPattern`. The earlier "probably variationmodule.model" remark in the
  design document's minimal plan is superseded: the dependency direction rule forbids it once
  `AGHuePattern` holds `Spread`s.
- **Validation:** extents finite, ≥ 0, plus the rounded sum cap.
- **Immutability; `equals`/`hashCode` on the two extents** — correct semantics for an anchorless
  value.

---

## 4. `AnchoredSpread` — the placed view (DECIDED)

**D-AGP-3: `AnchoredSpread` exists as a thin immutable value object** `{anchorHue, spread}`,
created by `spread.atAnchor(anchor)`. Each placed method delegates to the owning `Spread`'s
anchor-parameterized math — **no duplicated logic**: `Spread` remains the sole math owner;
`AnchoredSpread` is the ergonomic per-AG view.

This resolves the earlier "S1 vs. S2" question as *both, layered*:

- Without `AnchoredSpread` (S1 alone): every call passes the anchor —
  `spread.hueNumAt(anchor, location)` — workable but invites querying one `Spread` against
  different anchors, and gives no per-AG object for loops.
- With `AnchoredSpread`: `atAnchor` is the `rotateTo` of the Spread world; the placed object is
  what both consumers actually want.

**Two consumers justify the type:**

- **Row run (forward map):** the stratg loops AGs → `anchoredSpread.hueNumAt(location)` →
  `setHue`.
- **Finalization (inverse map, §9):** the AG-APattern UI loop builds one `AnchoredSpread` per AG,
  then evaluates each member drawObj's Template hue via `contains`/`locationOf`.

`AGHuePattern.anchoredSpreadForAG(int ag)` (1–4, mirroring `anchorHueForAG`) is the accessor
shape at the seam; a convenience `hueNumAt(ag, location)` on `AGHuePattern` is optional (O7).

---

## 5. Synthetic `AGHuePattern` creation (DECIDED)

### 5.1 The factory

**D-AGP-4: `AGHuePattern.synthetic(AnchorHueSet, Spread[])` — a static factory**, not a public
constructor (option C2). The call site reads honestly — `synthetic` names what it is — and name
generation lives in a named method. Validation: exactly four non-null `Spread`s.

### 5.2 Naming

**D-AGP-5: synthetic instances keep the `NN-NN-NN-NN-…` naming convention**, derived from the
four anchor hues — per existing grammar and these user-supplied assumptions:

- **No Spread-limit information is encoded in the name** — impractical and unneeded.
- **Name collisions are rare/nonexistent and not a design consideration.**
- An optional suffix token (e.g., `-syn`, possibly `-synNN` with a row tag for log readability) is
  allowed by the convention but carries no spread semantics. Choice of suffix is O5.

Because the name is generated and non-null, name-only `equals`/`hashCode` works unchanged and the
**null-name equality trap is avoided** (two nameless instances would all compare equal — a real
bug hazard had anonymity meant `name == null`). Accepted consequence: two synthetic patterns with
the same anchor hues but different spreads have the same name and compare equal — consistent with
name-only identity under the collision assumption.

### 5.3 Constructor plumbing

**D-AGP-6: one internal full form.** The private/internal constructor takes
`(name, anchorHueSet, spreads)`; all public entry points delegate:

- `AGHuePattern(String name, AnchorHueSet)` → `this(name, anchorHueSet, zeroSpreads(anchorHueSet))`
  — **the zero-extent compatibility path lands here, in one place** (design-document decision 5).
- `AGHuePattern.synthetic(AnchorHueSet, Spread[])` → `this(generatedName, anchorHueSet, spreads)`.
- A future public `(name, anchorHueSet, spreads)` form serves catalog v2 when spread persistence
  lands — not needed now.

### 5.4 Two instance kinds

**D-AGP-7: `AGHuePattern` becomes a two-kinds-of-instance class** — accepted structural
consequence:

- **Cataloged** — named, loaded/saved through `AGHuePatterns`/`AGHuePatternDoc`; currently always
  zero-extent spreads until spread persistence lands.
- **Ephemeral** — runtime, constructed in-row, uncataloged. **"Ephemeral" means uncataloged, not
  unretained** (§8).

Exclusion from the catalog is natural (put/writeDoc are name-keyed to the DTO's name), but
Javadoc should state the rule: ephemeral instances must never reach `AGHuePatterns.put`/`writeDoc`,
and anything that persists a pattern reference by name cannot store an ephemeral one (§8.3).

### 5.5 API growth (accepted)

- `spreadForAG(int ag)` / `anchoredSpreadForAG(int ag)` — 1–4, mirroring `anchorHueForAG`.
- Optional `hueNumAt(int ag, double location)` convenience (O7).
- Existing `anchorHueForAG`/`hueNumForAG`/`hueNums()`/`getAnchorHueSet` unchanged.

---

## 6. Data flow into the stratg (DECIDED)

### 6.1 The two approaches

**Approach A — the stratg assembles everything.** Params `(AGAbstractPattern, AG1 hueNum,
Spread[])` bound into each row's spec; the stratg does `rotateTo` + assembly in-row.

- Pros: smallest diff — preserves 594's existing pair params verbatim; only one new param kind;
  the analyzer's D-COOK-12 output flows straight through; the stratg stays the single composition
  point for all synthetic assembly.
- Cons: the "all 12 rows share one anchorPattern" invariant is **implicit** — enforced only by
  binding discipline. A binding bug giving row 7 a different AG1 hue would silently produce a
  different anchorPattern per row. `rotateTo` runs 12× (pure, trivial — not a real cost).

**Approach B — the cook places once.** `rotateTo` moves from the stratg to the spec-factory
(cook/dialog-spec time); each row's spec binds `(AnchorHueSet, Spread[])` — the same immutable
`AnchorHueSet` object in all 12 rows, a different `Spread[]` per row.

- Pros: the shared anchorPattern is **enforced, not conventional** — all 12 rows literally hold
  one immutable object. The species semantics — *one anchorPattern, twelve spread geometries* —
  is embodied in the spec shape; the param that varies per row is exactly the variation axis.
  `execute()` simplifies to `AGHuePattern.synthetic(anchorHueSet, spreads)` + the join.
- Cons: two new `ParamKind`s (`ANCHOR_HUE_SET` + `SPREAD_SET`, names TBD — O3) instead of one;
  and 594's param contract must change, which ripples to TuneUp — unless a new `StratgType` is
  used (below).

### 6.2 Decision

**D-AGP-8: Approach B, via a new `StratgType`** — not by changing 594's contract.

- 594 remains the "cutter + placement" stratg (params `ABSTRACT_PATTERN` + `FIRST_ANCHOR_HUE`);
  TuneUp's existing bindings are untouched.
- The new type's params: `ANCHOR_HUE_SET` (cycle-shared) + `SPREAD_SET` (per-row). Two jobs, two
  types — honest modeling: 594 *synthesizes* an anchorPattern; the new type *composes* a placed
  anchorPattern with per-row spreads.
- Whether the `SPREAD_SET` param is required or optional-with-zero-default is O3
  (optional-default mirrors the absent-field convention and keeps early bindings valid).

**Orthogonality:** this decision is independent of the `synthetic` factory — it works identically
under A (after in-row `rotateTo`) and B (directly). The creation method settles first; the param
schema is a separate question about which `StratgType` exists and what it requires.

### 6.3 Context: D-COOK-12

`120926_v0R_SWE_Cook_species_Encapsulation_Analysis.md`, lines 263–274: the `HuepatternAnalyzer`
delivers `(AGAbstractPattern, AG1 hueNum)`; the pair rides `BroadCategorySpec` (pure data); the
cook derives the dialog `AGHuePattern` via the shared rotation helper and binds the same pair into
every row's 594 `StratgSpec`. Two observations:

- D-COOK-12 constrains the **analyzer→spec** handoff (the pair on `BroadCategorySpec`), not the
  row-spec param shape — it says nothing about `Spread[]`, which is new ground.
- Rotation at cook/spec time **already has precedent**: the cook already calls the rotation
  helper once to derive the dialog `AGHuePattern`. Approach B reuses that derivation at
  spec-build time — one call instead of 12 per cycle — while the pair still rides
  `BroadCategorySpec` per D-COOK-12. Less of a departure than it appears.

### 6.4 Rejected alternative

**Cook binds a finished `AGHuePattern` by value** — technically legal (immutable object, the
`AG_ABSTRACT_PATTERN` precedent), but rejected: it hides composition inside the spec and removes
the stratg as the composition point. Params-as-ingredients keeps each row's recipe legible and
keeps `AGHuePattern` construction uniform inside the stratg band (row-by-row construction is the
fundamental assumption).

### 6.5 The resulting stratg shape

```java
AnchorHueSet anchorHueSet = params.getAnchorHueSetParam(StratgParam.ANCHOR_HUE_SET); // TBD name
Spread[] spreads        = params.getSpreadsParam(StratgParam.SPREAD_SET);           // TBD name
AGHuePattern pattern    = AGHuePattern.synthetic(anchorHueSet, spreads);

for (int shape : state.shapeIds()) {
    Optional<Integer> ag = state.ag(shape);
    if (ag.isEmpty()) {
        continue;  // undecided AG → skip (594 parity)
    }
    state.setHue(shape,
        pattern.anchoredSpreadForAG(ag.get())
               .hueNumAt(ctx.facts().spreadLocation(shape)));
}
```

555's join becomes the identical tail — `AGHuePatterns.get(name)` supplies the pattern; both
sites then consume `pattern.<spread access>.hueNumAt(facts.spreadLocation(shape))`.

---

## 7. The `RMatrixFacts` seam

**D-AGP-11:** `RMatrixFacts` gains `spreadLocation(int shape)` — the same seam `valueTarget`
already uses. `SmartPicRMatrixFacts` delegates to `ShapeColorPrefs.spreadLocation()`.

Recommended form: **a `default` method returning `0.0`** (precedent: `shapeName` has a default).
This keeps `AuthoredRMatrixFactsTable` — the second, undocumented-in-the-plan implementer and the
slice-1 golden fixture — compiling untouched, and matches the file format's absent-field = 0.0
convention. Adding a required method would force the fixture to grow a column.

`Spread`-related plumbing through `ShapeColorPrefs`/`ShapeRow`/`SmartPicFactory`/
`RelationMatrixDraft`/`RelationMatrix` and the editor column is specified in the design document
and verified during appraisal (§2.3); not restated here.

---

## 8. Retention — the two halves

### 8.1 The use case

Future development: the user inspects the 12 variation results in the UI, selects one Template
result, and continues interactive work with the color intelligence that produced it. That
requires retaining **two essential halves** (connected to serializable SmartPic "snapshots"):

- the **`AGHuePattern`** used to create that variation (per-row — 12 instances under Approach B,
  same anchors, different spread geometries), and
- the **`RelationMatrix`** used for it (cycle-shared — already materialized as the
  `RELATION_MATRIX` cook input / `SmartPicContext.relationMatrix()`).

Together they are the **complete reproduction basis**: the pattern supplies geometry, the matrix
supplies each drawObj's `spreadLocation` + AG + `valueTarget`; `hueNumAt` regenerates every hue.
This is also the "container class (RelationMatrix + anchor pattern)" candidate already noted in
the earlier decisions — the snapshot use case is that idea arriving.

### 8.2 Decision

**D-AGP-9: attach the `AGHuePattern` to the row's result — `VariationResult` is the carrier.**
Asymmetric retention: one `RelationMatrix`, twelve `AGHuePattern`s. `SmartPicContext.lastAgHuePattern`
is the existing precedent for retaining a pattern reference post-run, but "last" doesn't scale to
12 — retention must be per-variation.

### 8.3 Link by value, not by name

Consequence of ephemeral status: a snapshot referencing a synthetic pattern **by name** would
dangle — it isn't in the catalog. Snapshots must **embed** the pattern (`name` + `anchorHues` +
`extents`) — or uniformly embed all patterns for simplicity. The generated `NN-NN-NN-NN-syn…`
name still earns its keep as a display/log identity. `AGHuePatternDoc` v1 cannot serialize
spreads (its reserved v2 field is `levels`, not spreads — a further format step, O6).

### 8.4 Retention channel (open)

The stratg currently has no channel besides `RunState` writes. Two ways the pattern reaches
`VariationResult`:

- **(a) artifact/provenance seam** — `StratgContext` gains a record slot, or the runner collects
  the constructed instance.
- **(b) re-derivation** — the pattern is a pure function of the bound spec params
  (`AnchorHueSet` + `Spread[]`); retaining the spec retains the pattern.

Lean: **(a)-lite** — the stratg already builds the instance; handing it to a collector is cheaper
than reconstructing it, and the instance's own serialized form doubles as the snapshot payload
(so "retain instance" and "re-derive" converge at the file format). Mechanics left open (O4).

---

## 9. Finalization — the "AG-APattern UI" use case

### 9.1 Context

The finalization discussion applies specifically to the **"AG-APattern UI" use case** — the
scenario in which the user finalizes an anchorPattern and per-drawObj `spreadLocation` values are
derived. Quoted verbatim from the "Terms" section of the design document
(`121426_v0T_SWE_spreadLocation_Design_decisions.md`, items 9–10) for reader convenience:

> 9. Authoring time: spreadLocation is relative to the anchor pattern the user finalizes in the
>    "AG-APattern UI" use case. It is DERIVED at finalization from (Template hue, the drawObj's single
>    assigned AG, that AG's finalized Spread). This is the inverse mapping (hueNum -> location): let k be the
>    signed integer offset of the Template hue from the anchorHue (positive = CW, negative = CCW, circular
>    arithmetic) and e the real-valued extent on that side. Then `location = clamp(k / e, -1, 1)`, and k = 0 gives
>    location 0 (see decision 23). The Template hue must lie inside the Spread (decision 10). The opposite
>    direction (location -> hueNum) multiplies: `k = roundHalfAway(location * e)` (see "Location -> hueNum rule").
>    Example: CW extent 4, location 0.25 -> offset 1.0 -> k = 1; conversely k = 1 gives 1 / 4 = 0.25.
>
> 10. Finalization requires: every drawObj assigned to exactly one AG, four fully defined Spreads, and each
>     AG's Spread containing the hue of each of its members. Spreads of different AGs may overlap, and
>     anchors/Spreads may be identical. Overlap is allowed and expected.

### 9.2 Mechanics

Finalization is **not a stratg** — it is an authoring-time operation (model/controller layer)
consuming three inputs: the finalized `AGHuePattern`, each drawObj's assigned AG, and each
drawObj's Template hue; it produces `ShapeColorPrefs.spreadLocation` values (new immutable
instances). The natural per-AG loop is where `AnchoredSpread` earns its keep:

```java
for (int ag = 1; ag <= 4; ag++) {
    AnchoredSpread as = pattern.anchoredSpreadForAG(ag);
    for (each drawObj assigned to ag) {
        HueNumGUI templateHue = templateHueOf(drawObj);
        if (!as.contains(templateHue)) { /* edge-case policy — O1 */ }
        double location = as.locationOf(templateHue);
        // → write into the drawObj's new ShapeColorPrefs.spreadLocation
    }
}
```

Same per-AG structure as the row-run forward map — `AnchoredSpread` serves both workflows
(§4).

### 9.3 Edge case: a member hue outside its AG's Spread (O1)

Decision 10 states finalization *requires* each AG's Spread to contain every member's hue. But
`contains`/`locationOf` can only express `|k| <= roundHalfAway(e)` on the correct side; a drawObj
whose Template hue is outside has **no faithful `spreadLocation`**. The design document proposed
"`locationOf` throws, callers check `contains` first" — but the third branch (what to DO when
outside) is undecided:

- **Reject** — finalization is an invalid state; the UI blocks it and the user fixes the
  anchorPattern/assignments. Most honest, matches "requires" — but harsh if legacy data hits it.
- **Clamp** — land the drawObj at ±1. Lossy; the stored location no longer round-trips to the
  true hue.
- **Enlarge** — grow the Spread to reach the hue. Mutates the geometry the user just finalized —
  probably wrong at authoring time.

**The zero-extent interaction makes this non-optional to decide.** Under the compatibility path
(`Spread(0,0)`), `contains` is true only for the anchor hue itself — so *every* off-anchor hue in
a legacy SmartPic is "outside the Spread." If finalization ever runs on pre-Spread data:

- clamp → every such drawObj lands at ±1 — harmless in practice (`hueNumAt` ignores location
  under zero extents), silently lossy;
- reject → finalization of existing SmartPics breaks outright.

Whether legacy SmartPics ever run the finalization path is itself part of the question; if they
don't, the edge case only concerns future authored data and reject is viable. Recorded as open
question O1 — needs a decision before the AG-APattern UI lands, not before the model/engine work.

**Class-level contract — decided (Dec 23):** `locationOf` throws when outside; `contains` is
public so callers check first (the design document's own proposal). This keeps the class strict
and pushes the UI policy to where it belongs: the AG-APattern UI discussion, which involves the
user's goals and mental model (e.g., the "shrink-fit" scenario — the user's goal is to shrink
the Spread's limits to enclose all member hues of an AG). Settling the class contract now keeps
it from blocking `Spread`'s tests and supports the model-first development sequence. What
remains open (O1) is only the UI-level policy: reject / clamp / enlarge.

---

## 10. Open questions

- **O1 — outside-Spread finalization policy** (§9.3): reject / clamp / enlarge, and whether
  legacy (pre-Spread) SmartPics can hit the path — zero-extent `contains` covers only the anchor
  hue.
- **O2 — circular-difference home — RESOLVED (Dec 23):** `HueNumGUI.circularDifferenceTo`
  (instance method, mirrors `circularAddOrSubtract`), returning the signed offset in
  `(-18, +18]` — antipodal hue `+18`. Keeps the "circular arithmetic lives in `HueNumGUI`" rule
  uniformly true; `HueNumGUI` is in-repo and the addition is non-breaking. Implementation spec
  in `122326_v0T_SWE_AGPattern_Implementation_Plan.md` §0.1.
- **O3 — stratg param schema — RESOLVED (Dec 23, implementation plan §4):**
  `ASSIGN_ANCHORED_SPREAD_HUES` (id 595, `Phase.HUE`); `ParamKind`s `ANCHOR_HUE_SET` +
  `SPREAD_SET`; `StratgParam`s `anchorHueSet`/`spreadSet`/`rowTag`; bound `Spread` type is
  `List<Spread>` via `List.copyOf` (arrays are mutable — the immutability contract);
  `SPREAD_SET` optional (absent → four `Spread.ZERO`s); `ROW_TAG` optional INT (absent →
  `-synt` name). Class name proposal `AnchoredSpreadHueAssigner` — adjustable.
- **O4 — retention channel** (§8.4): `ctx` artifact seam vs. runner collection vs. spec-param
  re-derivation; where `VariationResult` picks up the pattern.
- **O5 — synthetic name suffix — RESOLVED (Dec 23):** `-syntNN` **with the row tag** (longer,
  but useful for debugging). Mechanism: `StratgContext` exposes no row index, so the tag
  arrives as the optional `ROW_TAG` INT param bound by the spec factory (which knows the row);
  `synthetic(set, spreads)` → `-synt`, `synthetic(set, spreads, rowTag)` → `-syntNN`
  (two-digit, zero-padded).
- **O6 — snapshot payload form** for the pattern half: embed `(name, anchorHues, extents)` as a
  snapshot-local record vs. an `AGHuePatternDoc` format bump (v2 is already reserved for
  `levels`; spreads would be a further step).
- **O7 — minor API shape:** `hueNumAt` returns `HueNumGUI` (name implies int — accepted);
  whether `AGHuePattern` adds the `hueNumAt(ag, location)` convenience or callers use
  `anchoredSpreadForAG`; whether `Spread`'s anchor-parameterized methods are also part of the
  public surface or only reached via `AnchoredSpread`.

---

## 11. Summary — settled vs. open

**Settled:**

- `Spread` is anchorless `{extentCCW, extentCW}`; owns all math anchor-parameterized; sum-cap
  invariant on rounded extents; `scaledBy`; lives in `varyengine.model`.
- `AnchoredSpread` — thin `{anchorHue, spread}` delegate via `atAnchor`; two consumers
  (row-run forward, finalization inverse).
- `AGHuePattern.synthetic(AnchorHueSet, Spread[])` static factory; generated `NN-NN-NN-NN-…`
  name with no spread info; internal `(name, anchorHueSet, spreads)` ctor; existing ctor
  delegates with zero extents (the compat path).
- Cataloged vs. ephemeral `AGHuePattern` instances accepted; ephemeral = uncataloged, not
  unretained.
- Data flow: Approach B — `(AnchorHueSet, Spread[])` params, new `StratgType`; orthogonal to the
  factory; cook-side rotation has D-COOK-12 precedent.
- `RMatrixFacts.spreadLocation` accessor, recommended `default` returning 0.0.
- `AGHuePattern` retained per-row on `VariationResult`; snapshots link ephemeral patterns by
  value; `(AGHuePattern, RelationMatrix)` = the two essential halves for future interactive work.

**Resolved since (Dec 23):** O2 → `HueNumGUI.circularDifferenceTo`; O5 → `-syntNN` via optional
`ROW_TAG` param; O3 → schema picked (implementation plan §4, names adjustable); the strict
`locationOf` class contract (§9.3). See `122326_v0T_SWE_AGPattern_Implementation_Plan.md`.

**Open:** O1 (UI-level finalization policy only — the class contract is settled), O4 (retention
channel), O6 (snapshot payload form), O7 residue (minor API-shape details).
