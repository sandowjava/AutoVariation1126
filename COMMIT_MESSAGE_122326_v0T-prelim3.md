COMMIT_MESSAGE_0T-prelim3 (122326): synthetic AGHuePattern design analysis + phased implementation plan — anchorless Spread / AnchoredSpread, Approach B data flow via new StratgType, circularDifferenceTo + syntNN name + strict locationOf resolved — design-only prelim3 commit for v0T (no behavior change)

# Design direction

Design-only commit: no code changes. It adds two documents that continue the
spreadLocation design record (prelim1/prelim2): a design analysis
(`122226_v0T_SWE_AGPattern_Design_Analysis.md`) and a phased implementation
plan (`122326_v0T_SWE_AGPattern_Implementation_Plan.md`).

New direction recorded in this commit:

- **Anchorless Spread**: `Spread` stores only the two real-valued extents
  (extentCCW, extentCW) and owns all math with the anchor passed per call.
  `AnchoredSpread` is the thin immutable placed view (anchor + Spread,
  delegates all math) — `Spread.atAnchor(anchor)` parallels
  `AGAbstractPattern.rotateTo`. `AnchorHueSet` remains the sole source of
  anchor hues.
- **The 594 seam closed**: `SyntheticAGHuePatternAssigner` (594) currently
  rotates an `AGAbstractPattern` directly to an `AnchorHueSet` and never builds
  an `AGHuePattern`. `AGHuePattern.synthetic(AnchorHueSet, Spread[])` creates a
  row-local uncataloged ("ephemeral") instance so both engine seams (555 and
  the new spread-aware stratg) produce and consume the same shape.
- **Data flow = Approach B**: the cook places the `AGAbstractPattern` once per
  species into a cycle-shared `AnchorHueSet` (D-COOK-12 precedent); each row
  recipe binds `(ANCHOR_HUE_SET, SPREAD_SET)` on a **new** `StratgType` —
  `ASSIGN_ANCHORED_SPREAD_HUES` (proposed id 595, `Phase.HUE`) — leaving the
  594 contract untouched.
- **Retention**: "ephemeral" means uncataloged, not unretained. The selected
  variation's `(AGHuePattern, RelationMatrix)` pair is the unit needed for
  future interactive work; `VariationResult` is the per-row carrier
  (channel still open: ctx artifact slot vs. runner collection vs.
  spec-param re-derivation).
- **Finalization scoped to the "AG-APattern UI" use case**: `locationOf` is
  strict (throws outside; `contains` is public so callers check first). The
  reject/clamp/enlarge policy — incl. the "shrink-fit" scenario — stays with
  the deferred UI discussion.
- **Resolved pre-implementation decisions**: `HueNumGUI.circularDifferenceTo`
  (signed offset in `(-18, +18]`, antipode `+18` — circular arithmetic stays in
  `HueNumGUI`); synthetic names `NN-NN-NN-NN-syntNN` carry the row tag via an
  optional `ROW_TAG` INT param (`StratgContext` exposes no row index — the spec
  factory binds it); `SPREAD_SET` binds `List<Spread>` via `List.copyOf`
  (arrays violate the bound-value immutability contract).
- **Regression invariant**: zero-extent Spreads + `spreadLocation = 0.0`
  reproduce today's behavior exactly — the compat path lands in the existing
  `AGHuePattern` ctor delegating with `Spread.ZERO`s, and the file format's
  absent-field default matches.

# Classes involved

Planned (NOT implemented in this commit):

- `Spread` (new, immutable): `hueNumAt(anchor, location)`, `contains`,
  `locationOf` (strict), `scaledBy`, `atAnchor`, `Spread.ZERO`; invariants
  `roundHalfAway(CCW) + roundHalfAway(CW) <= 35`, extents finite and >= 0.
- `AnchoredSpread` (new, immutable): `{anchorHue, Spread}` delegate.
- `HueNumGUI`: `circularDifferenceTo(HueNumGUI)` — the only addition.
- `AGHuePattern`: internal `(name, anchorHueSet, spreads)` ctor; existing ctor
  delegates with zero extents; `synthetic` factories (`-synt` / `-syntNN`);
  `spreadForAG` / `anchoredSpreadForAG` / `hueNumAt(ag, location)`.
- `ShapeColorPrefs`: 4-arg ctor with `spreadLocation`; 3-arg delegates `0.0`.
- `RMatrixFacts`: `default spreadLocation(shape) -> 0.0`;
  `SmartPicRMatrixFacts` delegates; `AuthoredRMatrixFactsTable` untouched.
- `AssignAnchorHuesStratg` (555): join to `anchoredSpreadForAG(ag).hueNumAt(...)`.
- `ParamKind` + `ANCHOR_HUE_SET`/`SPREAD_SET`; `StratgParam` +
  `anchorHueSet`/`spreadSet`/`rowTag`; `StratgSpec` bind/get pairs;
  `StratgType` + `ASSIGN_ANCHORED_SPREAD_HUES`; `StratgResolver` registration;
  `AnchoredSpreadHueAssigner` (new stratg class, working name).
- `SmartPicFactory` (`ShapeRow` field, `validate`, both create paths),
  `RelationMatrixDraft.DraftRow`, `RelationMatrix.toDocument` — propagation.
- `VariationResult` (retention carrier, Phase 5); `StratgContext` artifact
  slot (deferred channel).

Touched in this commit: none (documents only).

# Flow of execution (design level)

Row-run (new stratg): spec factory binds `anchorHueSet` (once, cycle-shared) +
`spreadSet` (per-row) + `rowTag` -> `AnchoredSpreadHueAssigner.execute` builds
`AGHuePattern.synthetic(set, spreads, rowTag)` -> per shape: skip undecided AG
(frozen drawObjs still written) -> `pattern.anchoredSpreadForAG(ag).hueNumAt(
facts.spreadLocation(shape))` -> `state.setHue` -> existing palette generation
(255/256). Absent `spreadSet` -> four `Spread.ZERO`s -> anchor hues (594 parity).

Row-run (555): cataloged `AGHuePattern` (zero spreads until authored) ->
`anchoredSpreadForAG(ag).hueNumAt(...)` -> identical hues under zero extents.

Finalization ("AG-APattern UI", deferred): per drawObj — `contains` check ->
`locationOf` (k = `circularDifferenceTo`, `location = clamp(k / e, -1, 1)`,
k = 0 -> 0.0) -> write into `ShapeColorPrefs.spreadLocation`.

# New documents

- `122226_v0T_SWE_AGPattern_Design_Analysis.md`: the full discussion record —
  context and code-verified facts, anchorless `Spread`/`AnchoredSpread`
  decisions (D-AGP-1..3), `AGHuePattern.synthetic` and cataloged-vs-ephemeral
  rules (D-AGP-4..9), Approach A vs. B with the D-COOK-12 context, the
  `RMatrixFacts` seam, retention framing, the "AG-APattern UI" finalization
  section (verbatim Terms 9-10 quote, edge-case analysis), and open questions
  O1-O7 — with O2/O3/O5 marked resolved and the strict `locationOf` contract
  recorded (Dec 23).
- `122326_v0T_SWE_AGPattern_Implementation_Plan.md`: the phased plan — §0
  resolved preliminaries (circularDifferenceTo spec, `-syntNN`/ROW_TAG
  mechanism, strict-contract rationale); Phase 1 model core; Phase 2
  AGHuePattern + ShapeColorPrefs; Phase 3 RMatrixFacts/555 join/persistence;
  Phase 4 new StratgType + params + stratg; Phase 5 retention (O4); deferred
  work; per-phase test lists and gates.
- `COMMIT_MESSAGE_122326_v0T-prelim3.md`: this commit message.

# Modified documents

- None beyond the Dec 23 resolution markings in the analysis doc (both docs are
  new in this commit).

# Verified

Documentation-only changes; no code changed and no tests were run for this commit.
