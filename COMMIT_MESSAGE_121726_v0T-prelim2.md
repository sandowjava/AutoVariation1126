COMMIT_MESSAGE_0T-prelim2 (121726): spreadLocation design record update — Spread enlarge/shrink and rounding (effective zero, clamped inverse), editor and persistence impact analysis, expanded RelationMatrix / hue-variance mechanism description, decision 14 withdrawn — design-only prelim2 commit for v0T (no behavior change)

# Design direction

Design-only commit: no code changes. It extends the spreadLocation design record
begun in prelim1 (121426). spreadLocation is a per-shape normalized value
(-1..1, relative to the anchorHue; +1 = CW limit, -1 = CCW limit) that places
the shapes of one AnchorGroup on different hues inside a **Spread** around the
AG's anchorHue.

New direction recorded in this commit:

- **Storage type**: spreadLocation is a `double` at the storage level
  (ShapeColorPrefs, DraftRow, ShapeRow DTO, JSON).
- **Proportional enlarge/shrink**: the default Spread operation multiplies both
  extents (CW and CCW) by one "enlarge/shrink factor"; the anchorHue stays
  fixed. Factor domain: finite and >= 0 (0 = exact zero extents; negative, NaN,
  infinite rejected). Shrinking to zero is allowed. The factor is one of several
  mechanisms VariationGoal species will use to create the 12 variations. The sum
  limit stopping rule and independent CW/CCW adjustment (future UI) are deferred.
- **Reversibility is a design requirement**: the UI will give continuous,
  interactive control of Spread variation with live recoloring, so scaling never
  rewrites the Spread state or any stored spreadLocation.
- **Rounding principle**: scaled extents stay real-valued; only the final offset
  is rounded (half away from zero, with a tolerance of about 1e-9 so floating-point
  noise cannot flip ties; `Math.round` is not used).
- **"Effective zero" approach**: a side with extent < 0.5 (including 0) has
  integer reach 0 and collapses to the anchorHue, but is never snapped to 0, so
  it stays valid and reversible. This holds when both extents are small and when
  only one side is small or zero. It is a conceptual attribute of the results of
  the 12 variations.
- **Clamped inverse mapping**: locationOf(h) = clamp(k / e, -1, 1), with k = 0
  giving location 0. Needed because the integer reach round(e) can exceed e
  (e = 2.5, k = 3 gives 1.2; e = 0.5, k = 1 gives 2.0), which would otherwise give
  a member hue with no legal location. Decision 9 now states the derivation
  direction (division) and the forward direction (multiplication) explicitly.
- **Hue-variance mechanisms**: the AGHuePattern anchorPattern mechanism (with AG
  selection through agPrefs / defaultAG) is the foremost mechanism; the Spread
  mechanism is an extension and a refinement of it. The Spread mechanism straddles
  two classes: Spreads belong to AGHuePattern, spreadLocation belongs to
  ShapeColorPrefs (the RelationMatrix). The join: Spread + spreadLocation give the
  hueNum. Stored ShapeColorPrefs values are fixed during a run; the varied
  parameters are the mechanisms' own (anchor hues, Spread extents, AG decisions,
  value choices based on valueTarget).
- **Decision 14 withdrawn** ("the saved RelationMatrix records the reference anchor
  pattern"): it was a persistence/containment claim belonging to the SmartPic
  snapshot discussion, and at run time the anchor pattern that matters is the one
  used in the recipe that produced the palette variation.
- **Deferred**: the container class (conceptually RelationMatrix plus the
  anchorPattern used in the recipe that produced a palette variation) and SmartPic
  snapshot / persistence. Design intent: any of the 12 variations can become the
  basis of a new SmartPic, which needs the RelationMatrix and the anchorPattern in
  that Template instance's provenance.

# Classes involved

Planned (NOT implemented in this commit):

- `Spread` (new, immutable): hueNumAt(location), locationOf(hueNum),
  contains(hueNum), a scale-by-factor operation (extents only), invariants
  round(CW) + round(CCW) <= 35 and extents >= 0.
- `AGHuePattern`: will hold four Spreads (zero-extent factory from AnchorHueSet).
- `ShapeColorPrefs`: gains spreadLocation (double, default 0.0).
- `RelationMatrix`: toDocument carries spreadLocation.
- `RelationMatrixDraft.DraftRow`: field, accessor, setter.
- `SmartPicFactory` (ShapeRow DTO, validate, createSmartPicByPosition,
  createSmartPicByUuid): load/save and validate spreadLocation; an absent field
  defaults to 0.0 (existing files load unchanged).
- `RelationMatrixEditorFrame` and `RelationMatrixEditorController`: a new column
  appended after the four AG preference columns; controller branch accepting only
  [-1, 1] (and rejecting NaN).
- `RMatrixFacts`: no spreadLocation accessor yet (engine join, later step).

Touched in this commit: none (documents only).

# Flow of execution (design level)

Authoring ("AG-APattern UI"; UI deferred): the user assigns drawObjs to AGs and
edits Spreads -> finalization validates (single AG per drawObj, each Spread
contains its members' hues) -> spreadLocation is derived per drawObj with the
inverse mapping (k = signed integer offset of the Template hue from the anchorHue;
location = clamp(k / e, -1, 1)) -> RelationMatrix saved through
RelationMatrixDraft.toDocument / SmartPicFactory.writeAgPrefs. Later edits go
through the RelationMatrixEditorFrame cellEdited path.

Interactive Spread scaling (future UI): the UI keeps the base Spread and applies
the cumulative factor, so dragging is drift-free and factor 0 is recoverable; each
change recomputes hueNums with the forward map (offset = location * e; k =
round-half-away with tolerance; one HueNumGUI.circularAddOrSubtract(int) call) and
recolors the drawObjs of the selected AG.

Run time: stratg resolves the AG (defaultAG or stratg-decided) -> AGHuePattern
supplies that AG's Spread (possibly scaled by the species' factor) ->
Spread.hueNumAt(spreadLocation) -> int hueNum -> existing palette generation.
RMatrixFacts stays read-only; zero-extent Spreads with location 0 reproduce
today's behavior.

# Changes to the new document since the last commit

`121426_v0T_SWE_spreadLocation_Design_decisions.md`:

- Status line: species now covered only through the Spread notes (decisions 18, 28).
- Terms: removed the "Reference anchor pattern" definition; added graphic
  intelligence / color intelligence, target / preference, hue-variance mechanism.
- Class roles: RelationMatrix described as a collection of color and graphic
  intelligence; the SmartPic bullet's second sentence replaced by the full
  description (ShapeColorPrefs targets and preferences, hue-variance mechanisms,
  the Spread straddle and join, fixed stored values during a run, engine role,
  container note); container bullet reduced to one conceptual statement.
- Decisions: 9 rewritten (inverse mapping, forward direction, worked example);
  14 withdrawn with reasons; 6 and 13 use "RelationMatrix"; new 15-28 (storage
  type, shrink to zero, proportional enlarge/shrink with examples, species use,
  deferred independent limits and sum-limit stopping, rounding principle,
  tolerance, clamped inverse, factor domain, effective zero, fixed anchor,
  reversibility, 12-variation / SmartPic snapshot note).
- New section "Editor and persistence impact": data path, the small editor
  change, the changes beyond the two editor classes, format compatibility
  (optional field, no formatVersion bump, open write-or-omit-at-0.0 choice), and
  semantic points the editor does not solve.
- New section "Proportional enlarge/shrink and rounding": reversibility
  rationale, rounding principle, factor domain, fixed anchor, the two senses of
  zero, the five worked examples, tolerance, and the detailed clamped-inverse
  issue and rule.
- Minimal plan item 5 and Open questions updated; container, sum-limit stopping,
  independent limits, and serialization details listed as deferred.

# Supersedes

Where `COMMIT_MESSAGE_121426_v0T-prelim1.md` says the saved RelationMatrix records
the reference anchor pattern, or lists decisions 1-14, this commit's document
supersedes it (decision 14 withdrawn; decisions now run 1-28). That earlier
message is left unchanged as history.

# New documents

- `COMMIT_MESSAGE_121726_v0T-prelim2.md`: this commit message.

# Modified documents

- `121426_v0T_SWE_spreadLocation_Design_decisions.md` (see above).

# Verified

Documentation-only changes; no code changed and no tests were run for this commit.
