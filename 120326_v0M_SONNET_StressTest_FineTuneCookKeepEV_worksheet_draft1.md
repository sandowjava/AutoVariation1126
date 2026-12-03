# Stress-test worksheet, draft 1: FineTuneCookKeepEV

**Purpose:** walk one outline species through the four moments against the
baseline (D1 to D5 plus the proposed classes) and list what it needs.
**Status:** DRAFT 1, written by the assistant for the user to correct.
**Sources:** the analysis document `113026_..._prelim1.md` Sections 10.1, 10.2,
10.6, 10.8, 17.8, and `ParamKind.java` (read in this session). Anything not in
those sources is marked **[unknown]** or **[inferred]**.

Marks: **OK** (baseline supports it), **ADD** (normal addition: cook, stratg,
dialog, param), **GAP** (would need a new shared class or a changed contract),
**?** (cannot judge until the user answers).

---

## Step 1: the species in plain words

- **Name / family:** `FineTuneCookKeepEV`. Not in the FrozenShapes or AGPattern
  family (10.1). It would be a third family, or a family of one. **[unknown]**
- **"EV":** equal value, specifically RGB luminance.
- **What the user chooses:** a saved Template (for the Template palette).
  Whether anything else is chosen (recipe strength, thresholds) is **[unknown]**.
- **The 12 rows:** each row's recipe, one drawObj at a time, relative to the
  Template palette: shift the hueNum a small step, change saturation, or both.
  The one example given: if saturation is below a threshold, shift the hueNum
  one step and keep the same fillOrderNumber; if above, keep the hueNum and pick
  a different ostDot in that hue with approximately the same luminance.
- **Frozen set:** none. **anchorPattern:** none. **Bootstrap base:** none.
- **Reads:** the Template palette, identical for all 12 rows (confirmed).
- **Unknown:** what distinguishes rows 1 to 12 from each other; whether any row
  returns the Template palette unchanged; the saturation threshold and its
  source; how luminance is computed and where that code is.

---

## Step 2: the four moments

### Dialog time

| Question | Draft answer | Mark |
|---|---|---|
| What does the user choose? | Species; a saved Template matching the SmartPic. Possibly recipe strength. | ? |
| New analysis classes? | None expected (no anchorPattern to find). | OK |
| What must `BroadCategorySpec` hold? | `variationGoalId`; the Template identity (so the driver can load the Template palette); possibly recipe parameters. | ? |
| Can each field be stored by the baseline? | `variationGoalId` yes. The Template identity: the 17.3(d) observation says the spec must identify the Template. Whether a spec field for it exists or is decided is **open**. | ? (known open item) |
| Species dialog | A new, small dialog (Template choice). | ADD |
| Family / `BroadCategoryType` | `BroadCategoryType` has one constant, `FROZEN_SHAPES`. This species needs a different category, or the species-level identity (`VariationGoal`) must replace it. The baseline says the latter, but the per-family base class for a new family has not been designed. | ? |

### Cook time

| Question | Draft answer | Mark |
|---|---|---|
| Rows | 12 `ArtisticGoalSpec`s, each: a HUE-phase stratg and a COLOR-phase stratg. No AG stratg, no 031. | OK |
| Which stratgs exist today | None of these. 555/594 need an anchorPattern. 255 is today's ostDot stratg, but its behavior for a per-drawObj, luminance-keeping choice is **[unknown]**. | ADD (new stratgs) |
| New stratgs (inferred) | A "5xx" hue-shift stratg and a "2xx" color stratg, as the analysis document says "probably ... and certainly". | ADD |
| Param kinds needed | A step size or threshold: `INT` or `DOUBLE` exist. A way to say **which input the stratg reads** (the Template palette): no `ParamKind` exists for a role name. | see G1 |
| `CycleKind` | `INDEPENDENT` (no bootstrap, no freeze). | OK |
| Needs beyond `BroadCategorySpec` at cook time | Probably nothing: the recipes depend on thresholds, not on palette contents. **[inferred]** | OK |
| Fail-fast checks at cook time | The Template identity and its shape count must match the SmartPic, but this can only be checked when the palette is loaded (driver time). | ? |

### Driver time

| Question | Draft answer | Mark |
|---|---|---|
| `Inputs` roles needed | Template palette (one). No bootstrap base. | OK (D2) |
| Does the `CycleKind` contract data describe this species? | `INDEPENDENT`: no bootstrap row, no freeze. Yes. | OK |
| Required roles declared anywhere? | D3 names the freeze role in 031. Nothing in the baseline says "this species requires a Template palette role", so a missing palette would fail only when a stratg reads it. | G2 |
| Row dependencies | None; rows independent. | OK |
| Where the Template palette comes from | The Template named in the `BroadCategorySpec`; the Template-palette adapter (D2). Whether the palette equals the SmartPic's current colors is not assumed. | OK (D2) |

### Row run time

| Step | Reads | Writes | Notes |
|---|---|---|---|
| HUE-phase stratg (5xx, new) | Template palette (hue, ostDot per drawObj) via `Inputs`; its params | HUE channel | Not `PureCore`-eligible (it needs the context), a known consequence of D2. |
| COLOR-phase stratg (2xx, new) | Decided HUE; Template palette (luminance); its params | OSTDOT channel | Needs luminance of a palette color **[unknown where this lives]**. |
| AG channel | not written | | The engine tolerates empty AG and HUE maps (analysis doc 9.6, doc claim not re-verified). |
| Freeze (031) | not present | | |

| Question | Draft answer | Mark |
|---|---|---|
| Any stratg needs frozen flags or the AG of a frozen drawObj? | No frozen set. | OK |
| What `VariationResult` records | effective colors; decided HUE and OSTDOT; empty AG; **"no anchorPattern in effect"** explicitly | ? (open item: whether `VariationResult` records the anchorPattern in effect) |
| Read-only reference interface gives what the stratgs need? | The interface is meant to expose `ostDot`, `ag`, `hue` by drawObj id (D2). The Template palette is described as drawObj id to ostDot. Whether `hue` can be derived from an ostDot **[unknown]**. | ? |

---

## Step 3: gaps found

| ID | Gap | Class | Proposed outcome |
|---|---|---|---|
| G1 | A stratg that reads a reference palette must name which role it reads. D3 solves this only for 031. FineTune's hue and color stratgs need the same thing. Options: a general `ParamKind` for "input role", or each stratg hard-wires its role. | changed contract (schema) | **Pass with a fix.** Probably generalize D3: one role-name param kind used by 031 and by palette-reading stratgs. Raises the 031 open item (name and kind) from a detail to a design choice. |
| G2 | No declaration of which `Inputs` roles a species or cycle requires. The driver cannot fail fast on a missing Template palette. | changed contract (`CycleKind` contract data or `VariationCycleSpec`) | **Pass with a fix, to decide.** Either `CycleKind` data lists required roles, or `VariationCycleSpec` carries a "required inputs" set. |
| G3 | A new family with no per-family base class, no `BroadCategoryType` constant. | normal addition if the catalog's `familyId` and the per-family base are designed for it; GAP if `BroadCategoryType` stays a single enum that must grow per family. | **?** Depends on the family decision (see Section 10.1: "not in the FrozenShapes or AGPattern family"). |
| G4 | Luminance (EV) computation: where it lives and whether stratgs and the palette interface can reach it. | possibly a new shared helper | **?** Needs a look at the existing color code. |
| G5 | `VariationResult` must record "no anchorPattern in effect". | existing open item | already on the open list. |

## Step 4: preliminary verdict

**Pass with two fixes (G1, G2), and three items that need your answers
(G3, G4, and the Template identity).** No new class is needed so far, but G1
and G2 each change an existing contract slightly, so by the test's own rule the
baseline needs those two additions before it can be called settled.

## Step 5: questions for you

1. What distinguishes rows 1 to 12 (a table of hue steps and saturation changes,
   or something else)? Does any row return the Template palette unchanged?
2. Does the user choose anything besides the Template? Where do the saturation
   threshold and step sizes come from?
3. Is `FineTuneCookKeepEV` a one-species family, or part of a larger "FineTune"
   family (with `FrozenShapesCookFineTuneKeepEV`)?
4. Where does RGB luminance code live today, and does 255 already use it?
5. For G1: would you prefer one general "input role" param kind, or stratgs
   with a fixed role?
6. For G2: should the required roles be declared on `CycleKind` or on
   `VariationCycleSpec`?
