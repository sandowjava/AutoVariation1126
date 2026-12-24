# Retention Closure — Implementation Plan (v0U, 122426)

**Status:** planning — decisions settled with the user; no code yet.
**Scope token:** "retention closure" = carrying the selected variation's
anchorPattern-in-effect from `VariationResult` through to a saved
RelationMatrix document.

Related docs:

- `121426_v0T_SWE_spreadLocation_Design_decisions.md` — Spread /
  spreadLocation decisions; requires the saved RelationMatrix to record its
  reference anchorPattern.
- `120926_v0R_SWE_Cook_species_Implementation_Plan.md` — cook/species seam
  (InputRole, CookSpeciesInputs, SmartPicContext).
- `113026_v0M_SONNET_Run-time_AnchorPattern_Analysis_prelim1.md` — anchorPattern
  carriage analysis.

---

## 1. Purpose

Engine-side retention (v0T) is already in place: `StratgContext` /
`BasicStratgContext` hold the produced `AGHuePattern`; stratgs 555, 594, and
595 record it; `ColorChangeEngine` collects it; `VariationResult` exposes
`agHuePatternInEffect()` as `Optional<AGHuePattern>` — empty meaning
explicitly "no anchorPattern in effect".

The gap this plan closes: **the retained anchorPattern currently dies at
extraction.** `SmartPicTopUIController` converts `List<VariationResult>`
into 12 Templates and discards the results; nothing downstream can recover
which anchorPattern a chosen variation ran under. Therefore no RelationMatrix
document can record "the anchorPattern its prefs were authored/varied
against" — and `spreadLocation` rows are semantically incomplete without
exactly that reference.

v0U defines:

- where the retained anchorPattern lives after the run (candidate
  provenance),
- how it enters a saved `AgPrefsDocument` (a self-contained
  `referenceAnchorPattern` header field),
- the minimal end-to-end path that makes closure real before the full
  "SmartPic iteration" machinery lands.

## 2. Scope

**In scope (v0U):**

- `ReferenceAnchorPattern` model value type + doc DTO + boundary translator.
- `AgPrefsDocument` gains `referenceAnchorPattern`; `RelationMatrixDraft`
  round-trips it.
- Run aggregate + candidates holding `VariationResult` verbatim
  (controller-side, replacing the discard at extraction).
- `SmartPicContext` holder for a session reference anchorPattern.
- Explicit transfer mechanism (editor action) so the whole path is
  exercisable end-to-end.

**Out of scope (later versions, decided direction recorded):**

- Promotion UI (explicit "promote variation to SmartPic usage session"
  gesture) and `CreateSmartPicController` spawn path.
- `TemplateRef` value object (Option A) — the chosen interim is Option B
  (save-then-promote); see D-RC-3.
- Session-side "two halves" container class (`SmartPicIntelligence`) — D-RC-7.
- `AGHuePatternDoc` v2 `spreads` field (catalog persistence) — D-RC-8.
- Lineage chains (parent SmartPic links), persisted run records, per-candidate
  tailored matrices.

## 3. Terminology

- **anchorPattern** — exactly four hueNums (AG1..AG4 central hues), class
  `AGHuePattern`/`AnchorHueSet`. Never the bare word "pattern".
- **hue pattern** — the occupied hues of a palette; implicit, distinct from
  anchorPattern.
- **reference anchorPattern** — the anchorPattern a RelationMatrix's
  `spreadLocation`s are interpreted against; recorded by-value in the
  document.
- **anchorPattern in effect** — the anchorPattern a row's anchor-assign
  stratg operated on (`VariationResult.agHuePatternInEffect()`).
- **potential SmartPic / candidate** — a displayed variation viewed as a
  SmartPic the user may promote: `{variation Template, inherited prefs,
  provenance}`.
- **promotion** — explicit user action spawning a **new** SmartPic usage
  session whose pairing is the candidate's Template + the prefs in effect.
- **SmartPic iteration** — the future direction in which a promoted
  SmartPic is itself the base of further 12-variation cycles.
- **drawObj / drawObj id** — a Template DrawObj / its UUID; "shape" only as
  shorthand for DrawObjs/SmartDrawObjs.
- **RMatrixFacts** — the engine-facing adapter of matrix prefs
  (`SmartPicRMatrixFacts`); never bare "facts".
- **The "two halves"** — the SmartPic's graphic intelligence:
  (a) per-drawObj prefs (`ShapeColorPrefs`: valueTarget, defaultAG,
  agPrefs, spreadLocation) façaded by `RelationMatrix`;
  (b) the reference anchorPattern. They converge at cook time and in the
  `AgPrefsDocument`.

## 4. Decisions

- **D-RC-1 — Home of the retained anchorPattern = candidate provenance.**
  The run produces 12 candidates; each may carry a different anchorPattern
  in effect (594/595 species can vary per row). Session-level capture
  (`lastRunAnchorPattern` alone) would discard 11 artifacts and bind session
  state to a display frame's lifetime. The retained value therefore lives on
  a reified candidate object (D-RC-4), not directly on `SmartPicContext`.

- **D-RC-2 — Promotion spawns a new SmartPic usage session.** No in-place
  swap: `SmartPicContext`'s pairing stays immutable (`smartPic`,
  `currentTemplate` are `final`); `CreateSmartPicController` constructs a
  fresh context for the candidate, same factory pattern as "Create
  SmartPic". Opening a `TemplateWorkFrame` is **not** promotion — the work
  frame has immediate utility (coloring edits, color-relation inspection)
  independent of SmartPic work. In-place swap may be revisited later.

- **D-RC-3 — TemplateRef: interim = Option B (save-then-promote); Option A
  documented.** A promoted variation Template initially has no file, but
  `currentTemplateIdentity()` is filename-derived and `BoundaryInputsLoader`
  loads the Template palette *fresh from file* (`TEMPLATE_PALETTE` roles).
  Interim choice: promotion requires naming + saving the variation Template
  first, so the file exists and the whole pipeline works unchanged — zero
  refactor, and it composes with explicit promotion (name+save+spawn is one
  gesture). Rationale *for* B: smallest change, no new machinery, file
  proliferation accepted. Documented **Option A** for future reference:
  `TemplateRef{Template object, String identity, File backingFile|null}` in
  `variationmodule.model`; the boundary dispatches file→fresh-load /
  no-file→adapt the object's palette (the `ReferenceColoring` Template
  adapter from D2 already exists — for a promoted candidate the in-memory
  object *is* the authoritative palette, not a stale copy). A also serves a
  future in-place swap since the member type would not change again.

- **D-RC-4 — Provenance = verbatim `VariationResult` on the candidate.**
  `VariationResult` already *is* the provenance record: it carries the row's
  `ArtisticGoalSpec` (the recipe — re-executable via
  `engine.execute(spec, facts, inputs)`), `agHuePatternInEffect`,
  `decidedAG`/`decidedHue`/`decidedOstDot` maps (needed by future
  anchorPattern analysis / spreadLocation derivation — none of which the
  Template retains), `frozenShapes`, and `effectiveColors`. Copying selected
  fields would duplicate data and permanently drop re-execution and analysis
  inputs; holding the result verbatim makes provenance a *viewing* problem,
  not a *selection* problem. Candidate = `{slot, Template, VariationResult}`.
  Run-level facts (species id, source SmartPic name, matrix in effect) live
  on the run aggregate, once, not per candidate.

- **D-RC-5 — Persistence = self-contained `referenceAnchorPattern` doc
  field.** `AgPrefsDocument` gains an optional `referenceAnchorPattern`
  carrying **by value**: `name` (informational — may be a `-syntNN`
  ephemeral name that is not catalog-resolvable), `anchorHues[4]`
  (user-facing 1–36, AG order), `spreads[4]` (`{extentCCW, extentCW}` real
  hue steps). By-value is forced: ephemeral synthetics (594/595) have no
  catalog home; a name-only reference cannot reconstruct them.
  `formatVersion` stays **2**: the field is optional and additive — v2
  readers ignore/retain absent, v2 writers without the feature simply omit
  it; no migration.

- **D-RC-6 — Ternary semantics: absent vs present only.** Field absent =
  "not recorded" (older files, or no capture has flowed yet). Field present
  = recorded value (including ephemeral synthetics). An explicit
  "none-in-effect" marker is **deferred** — no consumer exists; it can be
  added later (e.g., a state token) without breaking the format.

- **D-RC-7 — The "two halves" container exists at persistence only.**
  `AgPrefsDocument` is already the persistent container of the pair
  `{prefs rows, referenceAnchorPattern}` — v0U completes it rather than
  adding a named class. A session-side container (e.g.
  `SmartPicIntelligence{RelationMatrix, ReferenceAnchorPattern}`) is
  deferred: in-session the halves have different lifecycles (matrix =
  editable state; ref = per-run provenance) and only become *jointly
  authoritative* at cook and save. The named container becomes justified
  when a second consumer exists (e.g., the editor validating spread edits
  against the reference).
  **Qualifier:** for per-row species where rows vary the anchorPattern, the
  recorded reference is the **retained anchorPattern of the promoted/
  designated candidate** — the honest provenance of *that* SmartPic, not
  necessarily the dialog-time anchorPattern.

- **D-RC-8 — `AGHuePatternDoc` v2 `spreads` deferred.** The catalog DTO
  keeps v1 (name, description, formatVersion, anchorHues) until authored
  spread-bearing anchorPatterns need cataloging (the AG-APattern authoring
  path or a 595-enabled species). RelationMatrix retention must not depend
  on catalog upgrade — embedded spreads make the document self-contained.

- **D-RC-9 — Run aggregate lives controller-side.** `VariationResult` is a
  varyengine type and `SmartPicContext` deliberately has no varyengine
  imports (package direction varyengine → variationmodule.model). The run
  aggregate therefore rides the controller as a field — the exact precedent
  `variationGoalId` already set (it cannot ride context either). The
  `ReferenceAnchorPattern` projection crosses into the model only at the
  promotion/transfer seam.

- **D-RC-10 — v0U transfer mechanism is an explicit editor action.** Until
  promotion exists, the ref enters `RelationMatrixDraft` via an explicit
  "use session reference anchorPattern" action in the matrix editor (plus a
  "clear" action), never implicitly on document open or variation
  selection — implicit writes would mislabel provenance when the variation
  belongs to a *different* (unpromoted) SmartPic.

## 5. Current-state code facts (verified)

| Fact | Location |
|---|---|
| Results discarded at extraction | `SmartPicTopUIController` ~L186: `runCleanCycle` → `extract12VariationPalettes(results)` → Templates only |
| Selection opens a Template, not a SmartPic | `openVariationInWorkFrame(display, slot)` → `templateAt(slot)` → `TemplateWorkFrame` |
| Row-run matrix channel | `new SmartPicRMatrixFacts(context.smartPic())` (controller ~L182) → `runCleanCycle` |
| Cook matrix channel | `CookInputsMaterializer` → `InputRole.RELATION_MATRIX → context.relationMatrix()` |
| Save path | `RelationMatrixEditorController.writeDraftTo` → `draft.toDocument()` → `SmartPicFactory.writeAgPrefs` |
| Load entry | `RelationMatrixDraft.fromDocument(AgPrefsDocument)` — copies `name`/`description`/rows; the ref joins this block |
| Draft doc members precedent | `RelationMatrixDraft` already carries `name`/`description` — the ref is the same kind of member |
| Engine retention | `VariationResult.agHuePatternInEffect()` — `Optional<AGHuePattern>` (committed v0T) |
| Payload fields | `AGHuePattern.getName()`, `.hueNums()` (4× 1–36), `.spreadForAG(ag)` → `Spread.extentCCW()/extentCW()` |
| Absent-vs-0.0 precedent | `ShapeRow.spreadLocation` is boxed `Double` — Jackson distinguishes absent from authored |
| Display carrier | `TemplateVariationsResult` — javadoc already reserves per-slot provenance |
| Dialog name ≠ artifact | `SmartPicContext.lastAgHuePattern` is a `String` session param — not the retained `AGHuePattern` |

**Caveat found:** the cook channel reads the *member*
(`context.relationMatrix()`) while the row-run channel re-derives facts
from `smartPic` itself. If `setRelationMatrix` ever swaps in a matrix whose
prefs differ from the SmartDrawObjs', rows won't see it. Harmless today
(lazy member = same prefs); verify before relying on swapped matrices at
row run time. Recorded as open item O-4.

## 6. New and changed classes

| Class (package) | Change |
|---|---|
| `ReferenceAnchorPattern` (new, `variationmodule.model`) | Immutable value: `name`, `anchorHues[4]`, `spreads[4]{ccw,cw}`. Validates 4 hues 1–36 and each Spread's `ccwReach+cwReach<=35` invariant; name may be blank for ephemeral refs. `toDoc()/fromDoc(AnchorPatternRefDoc)` converters. |
| `SmartPicFactory.AnchorPatternRefDoc` (new nested DTO) | Public-field JSON DTO: `name`, `anchorHues[4]`, `spreads` (4× `{extentCCW, extentCW}`). `AgPrefsDocument` gains `public AnchorPatternRefDoc referenceAnchorPattern`. |
| `AnchorPatternRefs` (new, `variationmodule.varyengine.model`) | Static translator `from(AGHuePattern) → ReferenceAnchorPattern` — the only code that sees both types; respects package direction. |
| `SmartPicVariationRun` (new, `variationmodule.controller`) | Run aggregate: `{VariationGoal, sourceSmartPicName, reference RelationMatrix identity, List<SmartPicCandidate>[12]}`. |
| `SmartPicCandidate` (new, `variationmodule.controller`) | `{slot, Template, VariationResult}` — the potential SmartPic: display face + verbatim provenance. |
| `SmartPicTopUIController` | Keep `results`; zip with Templates into `SmartPicVariationRun`; hold as `lastRun` field beside `context`/`variationGoalId` (precedent). Display still receives the 12 Templates. |
| `SmartPicContext` | Add `ReferenceAnchorPattern referenceAnchorPattern` holder + getter/setter (nullable). Not `lastAgHuePattern` — that stays a String dialog param. |
| `AgPrefsDocument` | `referenceAnchorPattern` field + pass-through in `formatVersion()` area docs. |
| `RelationMatrixDraft` | `referenceAnchorPattern` member; copy in doc ctor (`fromDocument`); emit in `toDocument()`; accessors. |
| `SmartPicFactory` | `validate()` — structural checks on a present ref (4 hues in 1–36, 4 spreads finite ≥ 0, sum-of-reaches ≤ 35); malformed ref → `SmartPicFactoryException` naming the file. |
| `RelationMatrixEditorController` + menu | "Reference anchorPattern" actions: display current, *use session value*, *clear*. Transfer is explicit (D-RC-10). |

**Unchanged:** `SmartPic`, `SmartDrawObj`, `RelationMatrix` (its secondary
`toDocument(name,description)`/`save` path is not the active save path —
note only), `VariationResult`, `AGHuePatterns`/`AGHuePatternDoc`, the
display frame (still iterates Templates).

## 7. JSON schema

```jsonc
{
  "name": "myMatrix",
  "description": "...",
  "formatVersion": 2,
  "referenceAnchorPattern": {          // optional; absent = "not recorded"
    "name": "09-27-25-29-synt05",      // informational; may be ephemeral
    "anchorHues": [9, 27, 25, 29],     // user-facing 1..36, AG1..AG4 order
    "spreads": [                        // anchorless extents in hue steps
      { "extentCCW": 2.5, "extentCW": 1.0 },
      { "extentCCW": 0.0, "extentCW": 0.0 },
      { "extentCCW": 0.0, "extentCW": 0.0 },
      { "extentCCW": 0.0, "extentCW": 0.0 }
    ]
  },
  "shapes": [ /* existing v2 rows incl. spreadLocation */ ]
}
```

## 8. Execution flow (target state)

1. **Run** — `runCleanCycle` returns `List<VariationResult>`; controller
   zips `results.get(slot)` with `variationTemplates.get(slot)` into
   `SmartPicCandidate`s; builds `SmartPicVariationRun{variationGoalId,
   context.smartPic().name(), matrix identity, candidates}`; stores as
   `lastRun`. Display unchanged.
2. **Preview** — `openVariationInWorkFrame` opens `candidate.template()`
   (no provenance transfer — explicit promotion only, D-RC-2).
3. **Transfer (v0U bridge)** — user selects a candidate and invokes the
   explicit action ("record as session reference"); controller projects
   `AnchorPatternRefs.from(candidate.result().agHuePatternInEffect())` —
   empty Optional → context holder cleared to null — into
   `context.setReferenceAnchorPattern(ref)`.
4. **Draft acquisition** — matrix editor action "use session value" copies
   `context.referenceAnchorPattern()` into `draft`; "clear" nulls it.
5. **Save** — `draft.toDocument()` sets `doc.referenceAnchorPattern =
   ref.toDoc()`; `writeAgPrefs` serializes.
6. **Load** — `readAgPrefs` parses (factory `validate()` checks ref
   structure); `fromDocument` reconstitutes `ReferenceAnchorPattern` into
   the draft member — symmetric round-trip.
7. **(Future) promotion** — explicit gesture → save variation Template
   (D-RC-3/B) → `CreateSmartPicController` spawns session with candidate
   pairing and the ref pre-installed → steps 4–6 unchanged.

## 9. Phases

- **Phase 1 — ref types.** `ReferenceAnchorPattern` + `AnchorPatternRefDoc`
  + `AnchorPatternRefs.from`. Unit: construction validation, translation of
  cataloged (Spread.ZERO) and synthetic (real spreads) instances.
- **Phase 2 — document round-trip.** `AgPrefsDocument` field; draft copy
  in/out; factory validation. Unit: write→read→write stability, absent
  field on old docs, malformed ref errors.
- **Phase 3 — run aggregate.** `SmartPicVariationRun` + `SmartPicCandidate`;
  controller `lastRun` wiring (results retained, not discarded). Unit: zip
  correctness, slot↔row mapping.
- **Phase 4 — session holder + editor transfer.** Context member; editor
  actions; end-to-end: run → select → transfer → save → reopen → ref
  present. Cycle test mirroring existing cycle-test conventions.
- **Phase 5 — (later version) promotion.** Save-then-promote →
  `CreateSmartPicController` spawn; `TemplateRef`-A evaluation; lineage.

## 10. Alternatives considered

- **Session trivia** (`context.lastRunAnchorPattern` at selection) —
  rejected by D-RC-1: loses 11 artifacts, couples to display lifetime.
- **Catalog-name-only reference** — rejected: ephemeral synthetics
  unresolvable; name is `AGHuePattern`'s only equality key and carries no
  spread data.
- **Explicit "none" marker** — deferred (D-RC-6).
- **Session-side container class** — deferred (D-RC-7); document is the
  container for now.
- **Implicit ref transfer on TemplateWorkFrame-open / doc-open** — rejected
  (D-RC-10): mislabels provenance for unpromoted variations.
- **formatVersion 3** — rejected (D-RC-5): optional additive field needs no
  migration.

## 11. Open items

- **O-1 — Candidate/SmartPic naming at promotion** (derived
  `source-var5` vs user-named).
- **O-2 — Matrix-in-effect recorded on the run aggregate**: reference or
  file name? (Recommended: the `RelationMatrix`'s source file name when
  known.)
- **O-3 — Display label source** for candidates (existing
  `agHuePattern`/`frozenLabel` params vs run-aggregate views).
- **O-4 — Dual-channel caveat** (§5): member-vs-snapshot matrix divergence
  under `setRelationMatrix` — verify before trusting tailored matrices at
  row run time.
- **O-5 — Editor display of a loaded ref** (read-only panel vs editable) —
  recommend read-only in v0U.

## 12. Validation and tests

- `mvn -q test` green at each phase (current baseline: 225 tests).
- New tests in `pkgVariationModule` mirroring existing conventions:
  - `ReferenceAnchorPattern` validation + translation (555 ZERO-spread and
    594/595 synthetic cases).
  - `AgPrefsDocument`/draft round-trip incl. absent-field backward
    compatibility (a pre-v0U v2 file loads; ref survives write→read→write).
  - Malformed-ref rejection via `SmartPicFactoryException`.
  - Run-aggregate zip test; explicit-none (`Optional.empty()`) → null ref
    projection test.
