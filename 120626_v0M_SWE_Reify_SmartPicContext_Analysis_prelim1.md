# Reifying the SmartPic Composition — SmartPicContext Analysis (prelim1)

**Date:** 120626 (Dec 6–7, 2026)
**Status:** preliminary analysis — DECISIONS recorded in §8; all else is analysis and open questions.
**Basis documents:** `112926_v0M_SWE-2_VariationGoal_feature_architecture_prelim1.md` and `120326_v0M_SONNET_VariationGoal_Design_v1baseline.md`. This document becomes the third basis document for continued discussion.
**Scope:** entirely inside the AutoVariation1126 project architecture.

---

## 1. Purpose

This document captures the SmartPic architecture discussion: what the current code actually does, the finding that the SmartPic composition exists only procedurally, the meaning of "reify," the design fork for integrating the composition, the user's mental model of the SmartPic ↔ currentTemplate relationship, and the accepted decision to introduce a `SmartPicContext` class as a sibling domain object owned by the SmartPic usage session.

---

## 2. Verified code facts (current architecture)

All of the following was verified against source on Dec 6–7, 2026.

### 2.1 `SmartPic` — an immutable snapshot, no Template reference

`com.csurf.variationmodule.model.SmartPic` holds exactly:

```java
private final String name;
private final Map<Integer, SmartDrawObj> smartDrawObjsByShapeNum;
```

- Constructor: `SmartPic(String name, Iterable<SmartDrawObj> smartDrawObjs)` — no Template argument, no Template field anywhere.
- The map is wrapped `Collections.unmodifiableMap`; the class is documented as a detached, immutable snapshot.
- `name` is intended to become a persisted identifier; `OPEN_SESSIONS` already keys SmartPic usage sessions by it.
- `SmartPic` deliberately has **no dependency on the variation engine or templatecore**.

### 2.2 `SmartDrawObj`

`com.csurf.variationmodule.model.SmartDrawObj` holds `shapeNum`, `name`, `drawObjUuid`, `ShapeColorPrefs colorPrefs`.

- `shapeNum` is the positional index into the Template draw-object list (code calls it "shape"; the agreed term is **drawObj id**).
- `drawObjUuid` is the *identity* of the source Template DrawObj — it identifies, it does not reference a Template object.

### 2.3 `SmartPicFactory`

`SmartPicFactory.createSmartPic(Template, File agPrefsFile, String name)`:

- Traverses the Template's drawObjs, loads/binds an AGprefs file (formatVersion 1 = positional binding; formatVersion 2 = UUID-keyed binding), throws `SmartPicFactoryException` on malformed data or UUID mismatch.
- Returns `new SmartPic(name, smartDrawObjs)` — the Template is used at creation time only and is **not** retained or attached.

### 2.4 `CreateSmartPicController` — factory of SmartPic usage sessions

- Holds creation-time state: `chosenTemplate`, `chosenTemplateFile`, `pendingSmartPicName`.
- On `createSmartPic()`: builds the SmartPic via the factory, then constructs

```java
SmartPicTopUIController session = new SmartPicTopUIController(
        created, chosenTemplate, chosenTemplateFile, mediator);
```

  passing SmartPic and Template as **separate** arguments.
- Documented as retaining no ongoing link to spawned SmartPic usage sessions; multiple sessions coexist independently.

### 2.5 `SmartPicTopUIController` — controller of one SmartPic usage session

Fields (`SmartPicTopUIController.java:94-108`):

```java
private final SmartPic smartPic;
private final Template chosenTemplate;
private final File chosenTemplateFile;
private String lastAgHuePattern;
private int lastFrozenSet;
private Set<Integer> userFrozenShapes;
```

- Class doc: one controller + one frame per SmartPic usage session; the chosen Template is **pinned** for that session's lifetime against later reselection in the creation window.
- `createVariations()` builds `new SmartPicRMatrixFacts(smartPic)` and calls `VariationPaletteExtractor.runCleanCycle(...)` — the Template does **not** feed the engine run.
- The Template is used for: display plating (`loadPaletteColoredTemplates` loads fresh file copies and writes row colors positionally), the frozen-selection scratch frame (a fresh copy in `TemplateWorkFrame` + `UserSelectFrozenFrame` → `setUserFrozenShapes` with SmartPic-relative drawObj ids), and the drawObj list frame.
- `RunParams` (private record) reifies the dialog's answer.

**Definition (user-approved term):** a **SmartPic usage session** = one SmartPic instance + its `SmartPicTopUIController` + its `SmartPicTopUIFrame`, holding that SmartPic's usage state. Always write the full term, never bare "session."

### 2.6 `RelationMatrix`

- Immutable façade **over** a SmartPic's ordered SmartDrawObjs / ShapeColorPrefs: row view (per-shape prefs) and column view (AG1–AG4 across the roster).
- Holds a `SmartPic` reference; the SmartPic does not hold a RelationMatrix. Not consumed by the variation engine at run time.

### 2.7 `RMatrixFacts` — the engine's narrow facts interface

```java
public interface RMatrixFacts {
    int numShapes();
    Set<Integer> shapeIds();
    int defaultAG(int shape);
    double agPref(int shape, int ag);
    double valueTarget(int shape);
    default String shapeName(int shape) { return "shape-" + shape; }
}
```

- `SmartPicRMatrixFacts` — adapter projecting a SmartPic through the interface. Its doc is explicit: *an adapter, not `SmartPic implements Facts`*. Dependency direction: engine depends on facts; domain does not depend on engine.
- `AuthoredRMatrixFactsTable` — hand-authored implementation used as a golden fixture.
- `VariationPaletteExtractor.runCleanCycle` accepts `RMatrixFacts` — interchangeability means *substitutable implementations of the same narrow interface*, never equivalence between a SmartPic and a facts table as domain concepts. (Earlier discussion called this interface a "port" in the ports-and-adapters sense; the user has rejected that vocabulary for this project — the interface is referred to simply as the facts interface or the engine seam.)

### 2.8 `MonotriBook`

Stratg 255 (`AssignOstDotsStratg`) imports `MonotriBook` and calls `getOstDotsByValueRange(hue, target, range)` — the color catalog is an engine-level global, not mediated by the SmartPic.

### 2.9 `Inputs`, `VariationResult`, cycle shape

- `Inputs` today: `Optional<VariationResult> base()` only (bootstrap vs processed). Baseline D2 generalizes it to a role-keyed, read-only bag including a Template-palette role.
- `VariationResult`: immutable row output (effective colors, decided AG/hue/ostDot maps, frozen shapes, ArtisticGoalSpec); no Template or SmartPic identity.
- `VariationConstants.STANDARD_VARIATION_COUNT = 12`; `PalettesThe12Variations` is the plated output.

---

## 3. The central finding: the composition exists procedurally, not reified

The user's framing — **SmartPic + SmartPic usage session as the composition of artistic intelligence** — maps well onto the code and reveals:

- The composition **already exists** — SmartPic + Template + RelationMatrix + frozen set + run state are assembled and work together in `SmartPicTopUIController` — but it exists **procedurally**: as a coincidence of controller fields plus the order in which its methods happen to run. There is no class one can point to and say *"this is the assembled artistic context of this SmartPic."*
- Everything **downstream of dialog time is already reified** into specs: `BroadCategorySpec` (what dialog time decided), `ArtisticGoalSpec` (one row's goal), `StratgSpec` (one stratg's bound recipe), `VariationResult` (one row's plated outcome). Everything **upstream** — the context those dialogs read from — is unformed.
- **The composition is the largest remaining un-reified concept** in this area of the codebase. This is the asymmetry: the pipeline produces well-formed objects while reading from an unformed bundle.

### 3.1 Is SmartPic "added but not deeply integrated"? — the honest split

**Functionally integrated (evidence it is real):**
- The whole variation flow re-centered: clean engine only runs in SmartPic context.
- The facts layer extracts from SmartPic at run time (no hand-authored tables in production paths).
- Serialization added for SmartPic/ShapeColorPrefs (AGprefs files).
- `SmartPicTopUIController` is a real working session controller with frozen set + display plating.
- `CreateSmartPicController` fully implemented.

**Shallowly integrated (evidence for the assertion):**
- Template ↔ SmartPic association exists only as pinned fields on a UI controller — the *relationship itself* is not a domain object.
- The engine only ever sees `RMatrixFacts`; the SmartPic could be replaced by a facts table without consequence — conceptually SmartPic is more, but the engine treats it as less.
- `RelationMatrix` is a façade, not a member; `MonotriBook` is engine-global; `Inputs` has no Template-palette role yet; goal machinery is document-only.
- Nothing enforces a SmartPic usage session as the unit of artistic work — it's a UI convention.

**Verdict (analysis):** the assertion is true — and mostly *deliberate and healthy* boundary hygiene. The separation (adapter + narrow facts interface) is what keeps the SmartPic trustworthy as a pure snapshot. The problem is not the seam; it is that **nothing above the seam owns the composition**.

---

## 4. "Reify" — the concept, at two levels

### 4.1 Novice-level explanation

To reify = *"to make into a thing"* (Latin *res* = thing): take a concept that exists only implicitly — scattered across variables, parameters, and call order — and give it a concrete existence as a named object.

**Everyday example.** A trip you are planning exists only as a pile of separate things: flight confirmation, hotel booking, car reservation. "The trip" is not a thing until an app creates a `Trip` object holding all three — then it can be named, cancelled as a unit, queried, shared.

**Programming example.** An address passed as three loose parameters to every function:

```java
void mailLetter(String street, String city, String zip) { ... }
void shipPackage(String street, String city, String zip) { ... }
```

"The address" is never a thing — three strings travel together by convention. Reifying gives `class Address { street, city, zip }`: it gets a name, a home, identity, validation (`isValid()` in one place), shrunken signatures (`mailLetter(Address a)`), and compiler protection.

**The test for "is X reified?"** — can you point at one class/object and say *this* is X? If X exists only because fields sit near each other and methods run in the right order, X is procedural, not reified.

**Applied:** the SmartPic usage session's artistic context — `smartPic`, `chosenTemplate`, `chosenTemplateFile`, `userFrozenShapes`, `lastAgHuePattern`, `lastFrozenSet` — is a pile of fields, not a thing. Reifying means a class (`SmartPicContext`) holding that bundle, so "swap a Template" becomes one method with validation and invalidation inside it, and "produce a BroadCategorySpec" has somewhere to live.

### 4.2 Experienced-level explanation

Reification = promotion of implicit structure to first-class representation. Three senses, all already exhibited in this codebase:

- **Data reification** — implicit coupling among fields/params → explicit aggregate. Example: the private `RunParams` record reifies the dialog's answer.
- **Behavior reification** — a call sequence → an object representing the operation. Example: the whole spec discipline — `BroadCategorySpec`, `ArtisticGoalSpec`, `StratgSpec` — none *do* anything; they *are* something.
- **Result reification** — an outcome → a value. Example: `VariationResult`, `PalettesThe12Variations`.

Also: `SmartPic` itself reifies "the roster + prefs" once scattered across a defaults file + Template traversal; `RelationMatrix` reifies the totality of prefs as a named façade; `SmartPicRMatrixFacts` reifies the engine's view of the SmartPic.

**Reification buys:** a name/vocabulary; a state owner for consequences (swap validation + invalidation become methods callers cannot forget); a single supplier for multiple consumers; testability without frames; a persistence path.

**Reification costs / cautions:** god-object risk (context accreting everything); anemic-vs-rich (a bag of getters buys little — it must own rules); over-reification (`RunParams` is correctly a dumb record; not every cluster deserves lifecycle).

---

## 5. The design fork — three directions for deepening

Evaluated earlier in this discussion (FrozenShapes-family VariationGoal species as the most important new functionality):

- **Upward deepening** — enrich the SmartPic usage session / a context-owning domain object with `currentTemplate`, frozen set, goal state, analysis results — while keeping the engine boundary. Keeps the adapter seam; gives swap + invalidation a real owner; aligns with how the SmartPic usage session already works.
- **Issued-from deepening** — SmartPic-associated context produces `BroadCategorySpec`s; "the SmartPic issues a goal." Species dialogs become views over that context. Important for the goal catalog UX.
- **Downward coupling** — the engine depends directly on `SmartPic`. Rejected/unnecessary: breaks the adapter seam, hurts fixtures/testing/portability, and no FrozenShapes requirement demonstrated a need for it. Nothing the engine needs at driver time or row run time requires seeing the composition — it receives `RMatrixFacts`, `Inputs` roles, and bound `StratgSpec` params, all of which the context can *supply*.

**Resolution (analysis, accepted direction):** upward deepening *first* — reify the composition — then implement issued-from as the layer that turns that context into `BroadCategorySpec`s. Upward and issued-from are not rivals: **issued-from is best implemented on top of upward.** "The SmartPic issues a goal" presumes an issuer; reifying the composition is what *creates* an entity capable of issuing (`context.chooseVariationGoal(id).toBroadCategorySpec()` becomes a statement about a real object). It is a dependency, not a sequencing preference.

---

## 6. The user's mental model

Stated by the user (Dec 7, 2026), as the ground truth the architecture must serve:

- **SmartPic = a more intelligent version of the currentTemplate.** The SmartPic is a version of the chosen Template instance offering intelligent functionality for palette variations, palette analysis, and palette synthesis.
- **The displayed Template is a visual representation of the SmartPic.** The user does *not* maintain a clear distinction between the Template he selects from and the SmartPic instance. Selecting frozen drawObjs in the `TemplateWorkFrame` (opened via "Select Frozen drawObjs" in the Aux-info Controls menu of `SmartPicTopUIFrame`) is, in his mental model, selecting frozen drawObjs *for the SmartPic* — the Template is just the SmartPic's face.

**The use-vs-swap tension** (key observation): the mental model *conflates* SmartPic and Template during use, but necessarily *distinguishes* them at swap time — "swap a Template into a SmartPic" presumes two things: a replaceable face and a persisting identity. A structure that merges them can express only the conflation. A pairing structure expresses both: one-for-use (consistency guaranteed by validation), two-for-swap (replaceable member).

**The frozen-selection flow is the precedent in code.** `showUserSelectFrozenFrame` loads a fresh copy of `chosenTemplate` into a scratch `TemplateWorkFrame` (`SmartPicTopUIController.java:230-246`); `UserSelectFrozenController` maps the Template-side selection into SmartPic-relative drawObj ids committed via `setUserFrozenShapes`. The flow *already* treats the Template as the SmartPic's visual representation with a mapping seam between face and roster. Under a context object, that seam gets an explicit owner — today it is implicit knowledge spread across the controllers.

---

## 7. Placement options and what each asserts

Where `currentTemplate` lives asserts a different relationship:

- **Field inside `SmartPic`** — asserts *containment* ("a Template is part of the SmartPic's being"). Costs: breaks documented immutability (or requires deliberate contract change), adds the first `templatecore` import to a deliberately dependency-free class. If ever chosen, the honest resolution is to *decide* `SmartPic` is the identity-bearing mutable entity and update its contract — not to quietly add a `final`-then-later-mutable field.
- **Field in the controller (status quo)** — asserts *coexistence*: the relationship is an accident of scope; nothing represents it.
- **Member of `SmartPicContext` (sibling)** — asserts *a first-class pairing*: "this SmartPic, currently grounded on this saved Template instance" is itself a named entity. The context doesn't add a reference to something — it *is* the relationship made concrete.
- **Hybrid — immutable Template *identity* inside `SmartPic`, loaded Template in the context.** `SmartPic` would carry e.g. `templateFileName` (an immutable, persistable *identifier*, not an object reference) while the loaded `Template` instance lives in `SmartPicContext`. Attractive because it preserves the snapshot contract while giving the SmartPic a durable "which Template am I for" datum. **Parked, not rejected** — may complement the sibling model later if SmartPic persistence lands; not part of D-CTX-2.

**Vocabulary mapping under the sibling model** (worth stating explicitly to prevent drift):

- Mental-model "SmartPic" (the intelligent entity the user works on) ≈ `SmartPicContext` **as a whole** — Template face + roster + prefs + frozen set + goal state.
- Code `SmartPic` ≈ **one immutable component** inside it — the roster+prefs snapshot.

Corroborating evidence: `OPEN_SESSIONS` keys SmartPic usage sessions by `smartPic.name()` — identity already lives at the composition level, not object identity. Under the sibling model, `SmartPicContext` *is* the entity the user means by "the SmartPic"; `model.SmartPic` is its (potentially replaceable) snapshot member.

---

## 8. DECISIONS

- **D-CTX-1 (accepted, Dec 7 2026):** The reified composition will be a class named **`SmartPicContext`**. User: "I think the name SmartPicContext is OK for this new class. We can record this as a design decision."
- **D-CTX-2 (accepted, Dec 7 2026):** `SmartPicContext` is a **sibling domain object owned by the SmartPic usage session** — `SmartPicTopUIController` holds one `SmartPicContext` instead of the loose fields. User: "I accept your recommendation for the sibling model."
- **D-CTX-3 (direction, recorded earlier):** Upward deepening first; issued-from deepening implemented on top of it; downward coupling rejected as unnecessary.
- **D-CTX-4 (accepted, Dec 8 2026):** `SmartPicContext` is the **materializer/supplier of cook inputs**. The species-dialog layer materializes species-declared cook inputs through the context — Templates → Template palettes, prefs sources → RelationMatrix instances — because the context owns Template loading and file identities. Consequence: IO lives above the cook boundary; cooks receive materialized objects and load nothing. (The accepted name for the role-keyed read-only bag these objects ride is **`CookSpeciesInputs`**, preferred over `CookInputs` for clarity against row-run inputs.)

**Alternatives considered for D-CTX-2 and why not chosen:**
- `currentTemplate` as a field inside `SmartPic` — **rejected**: violates the documented immutability contract; introduces the first `templatecore` import into a deliberately dependency-free class; cannot express re-grounding (§9.3) because a field-bearing object cannot be rebuilt around its own member without becoming a different object; and scales toward a god-object as more "current X" members appear.
- Status quo — `currentTemplate` remains loose controller fields — **rejected**: no owner for swap validation or staleness invalidation, no single supplier for Template consumers, no persistence path; the composition remains un-reified.
- Remain procedural / do not reify — **rejected**: it is precisely the condition diagnosed in §3; every consequence in §9 is foreclosed by it.
- Hybrid identity-reference inside `SmartPic` (§7) — **parked**, not rejected: may complement the sibling model later for persistence.

Not yet decided (all in §11 Open Questions): swap semantics, member granularity, authoritative Template source, `currentRelationMatrix` membership, construction site details, exact public API.

---

## 9. Consequences of the sibling model

### 9.1 A clean mutable/immutable split
`SmartPic` keeps its documented snapshot contract; "current" is inherently usage-scoped state and lives where usage state lives.

### 9.2 One supplier for every Template consumer
Display plating, the frozen-selection scratch frame, the drawObj list, species dialogs' Template selection (baseline Q1's `BroadCategorySpec` Template identity), and D2's Template-palette loading for `Inputs` all read `context.currentTemplate` — a swap updates them all at once.

### 9.3 A re-grounding path the field-inside-SmartPic model cannot express
If a swap means "same SmartPic, different basis," the context can rebuild the snapshot: keep `name` + prefs source, call `SmartPicFactory` against the new Template, repoint `context.smartPic`. The factory's own validation (UUID-keyed binding, `SmartPicFactoryException` on mismatch) becomes the swap-compatibility rule **for free**. Identity persists at the context/name level — exactly where `OPEN_SESSIONS` already puts it.

### 9.4 The derivation-recipe member model
`SmartPicFactory.createSmartPic(template, agPrefsFile, name)` — the context can hold exactly those sources (`name`, `currentTemplateFile`, prefs source), making the `SmartPic` member a *derived, rebuildable* value. Then "swap a Template" and "swap a prefs/RMatrix source" are the *same mechanism* — relevant because the tailored-RMatrix flow implies `currentRelationMatrix` is plausibly a second swappable member.

### 9.5 Scales to additional swappable members
Composition will grow: current RelationMatrix source, chosen VariationGoal, analysis results, run params. A context object grows without violating anything else's contract; a field inside `SmartPic` would scale to a god-object.

### 9.6 Invalidation gets an owner
Stale-pair / stale-analysis rules (baseline Q1) become context methods invoked by `setCurrentTemplate`, not conventions callers must remember.

### 9.7 A persistence path
A context can serialize `(smartPicName, templateFile, prefsSource, frozenShapes, analysis state)`; loose controller fields cannot. Aligns with "name is intended to become a persisted identifier."

### 9.8 The controller thins honestly
`SmartPicTopUIController` keeps one `context` plus view/orchestration; `SmartPicTopUIFrame` presents context state.

### 9.9 Package placement / dependency note
`SmartPicContext` belongs in `com.csurf.variationmodule.model` and *needs* `templatecore` — precisely the coupling `SmartPic` was kept free of. `SmartPicFactory` already imports `templatecore.model.Template`, so the package tolerates the dependency; the context *absorbs* the coupling the snapshot refuses.

---

## 10. Candidate member inventory (not decided — for discussion)

| Member | Source today | Notes |
|---|---|---|
| `SmartPic smartPic` | controller field | possibly rebuildable (re-grounding) |
| `Template currentTemplate` (+ `File currentTemplateFile`) | `chosenTemplate`/`chosenTemplateFile` | rename "chosen"→"current"; see pinned-vs-file question §11 |
| prefs/RMatrix source (e.g. `File agPrefsFile`) | factory arg, then lost | enables re-grounding + tailored-RMatrix swap |
| `Set<Integer> frozenShapes` | `userFrozenShapes` | SmartPic-relative drawObj ids |
| last run params (`lastAgHuePattern`, `lastFrozenSet`) | controller fields | may fold into a `RunParams`-like member |
| analysis results / chosen VariationGoal | none yet | future; issued-from layer reads these |

Rule of membership: the context holds exactly the *composition* — each member needs an owner-level reason to exist. Rich but narrow: it owns rules (swap validation, invalidation, spec production), not merely getters.

---

## 11. Open questions

1. **Swap semantics — re-face vs re-ground.**
   - *Re-face:* new saved Template instance, same geometry (compatible drawObj-uuid set) → update `currentTemplate`(+file) only; SmartPic unchanged; `frozenShapes` survive.
   - *Re-ground:* different Template → rebuild the SmartPic snapshot via `SmartPicFactory` (same `name`, same or new prefs source); repoint `context.smartPic`; `frozenShapes` and analysis invalidated or re-validated.
   - The context supports both; which are allowed, and under what validation, is undecided.
2. **Pinned object vs saved file as authoritative Template palette source.** The pinned `Template` can go stale if the file is edited/saved elsewhere; baseline vocabulary keys on "the saved Template instance" and all real work already loads fresh file copies. Likely rule for the context to own: `currentTemplate` = file identity; Template palette loaded fresh at dialog time / cycle start. Decide explicitly.
3. **Member granularity:** `currentTemplate` as two fields (`Template`, `File`) vs a small `TemplateRef` value type. The file is the reload identity — indispensable either way.
4. **Does `SmartPicContext` hold a `currentRelationMatrix`?** The RelationMatrix is a façade over the SmartPic snapshot; a *different* RMatrix is really a different prefs source → different snapshot. Model as prefs-source member + rebuild, or as a façade member? Tailored-RMatrix flow makes this concrete.
5. **Construction site.** Natural fit: `CreateSmartPicController` builds the context at spawn (it already holds exactly the inputs) and hands it to `SmartPicTopUIController` — minimal change from the current constructor call. Confirm.
6. **Which consumers migrate to `context.currentTemplate` and when:** display plating, frozen-selection scratch frame, drawObj list, species dialogs, D2 Inputs loading. Migration order undecided.
7. **API shape for the issued-from layer:** e.g., `context.chooseVariationGoal(id)` → dialog → `context.toBroadCategorySpec()`; where dialog-time analysis results are stored on the context; staleness flags.
8. **Naming discipline:** javadoc must teach "mental-model SmartPic ≈ SmartPicContext; code SmartPic ≈ snapshot member" to prevent the two senses drifting.
9. **Validation content for re-face swap:** exactly what must match — shape count only, or the full drawObj-uuid set, or Template "type"? (Baseline Q1 already flags same-type/same-count.)
10. **Frozen-set re-mapping on re-ground:** do frozen drawObj ids survive by uuid, by position, or not at all?

---

## 12. Fit with the VariationGoal baseline (120326 v1baseline)

- **D2 (Inputs, role-keyed):** `SmartPicContext` is the natural supplier of the TEMPLATE_PALETTE role — the context's `currentTemplate` identity is what the adapter loads.
- **Q1 (Template identity in `BroadCategorySpec`):** the context is the natural source of that identity at dialog time; species dialogs default to (or are pinned to) `context.currentTemplate`.
- **Stale-analysis invalidation (Q1's second half):** becomes a `SmartPicContext` method, not a caller convention.
- **Species dialogs:** become views over the context — read roster (frozen-selection UI), `currentTemplate` (Template palette), analysis state; write chosen goal, frozen set, results back. This is the issued-from layer concretely.
- **FrozenShapesCookTuneUp:** the analyzer's inputs (SmartPic roster + RelationMatrix-in-effect + Template palette + frozen set + color direction) are exactly context members — reinforcing that dialog-time analysis consumes the composition, not loose pieces.
- **Cycle-shared vs row-level Template palette:** unchanged — the Template palette remains cycle-wide, read-only, distinct from any bootstrap base; the context is its *supplier*, not its representation.

---

## 13. Cautions recorded

- **God-object risk** — if the context accretes every convenience field it becomes the thing it replaced.
- **Anemic-vs-rich** — a bag of getters buys little; the context earns existence by owning rules.
- **Over-reification** — not every implicit cluster deserves lifecycle (e.g., `RunParams` is correctly a dumb record).
- **Do not let the controller re-accumulate state** — after the context exists, new usage-scoped state belongs in it, not back in `SmartPicTopUIController` fields.
- **Do not reopen `SmartPic` immutability casually** — if it is ever reopened, it must be a deliberate contract decision, not a silent mutable field.

---

## 14. Terminology register (project conventions observed throughout)

- **SmartPic usage session** — always in full (see §2.5).
- **drawObj id** — the per-drawObj identifier (code says "shape").
- **Template palette** — the exact palette of the saved Template instance that is the basis for the 12 variations; ≠ SmartPic drawObjs' current colors (often equal, never assume).
- **bootstrap base** — narrow: a row-1 `VariationResult` *consumed* by later rows (`Inputs.base`). FrozenShapesCookTuneUp has none; its row 1 is the **congruity row**.
- **anchorPattern / hue pattern** — always qualified, never bare "pattern"; `AGHuePattern` refers to the code class instance.
- **Four-moment vocabulary** — dialog time → cook time → driver time → row run time.
- **Facts interface / engine seam** — replaces the earlier "port" vocabulary for `RMatrixFacts`.
- **SmartPicContext** — DECIDED name for the reified composition (§8).

---

## 15. Status

- Decided: `SmartPicContext` name; sibling placement; upward→issued-from ordering.
- Not started: any code.
- Next discussion entry points: §11 open questions, in order of urgency — Q2 (authoritative Template source) and Q1 (swap semantics) gate the `currentTemplate` API; Q4 gates the member inventory; Q7 shapes the species-dialog layer.
