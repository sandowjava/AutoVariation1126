COMMIT_MESSAGE_0T-prelim1 (121426): spreadLocation conceptual design record — Spread / AGHuePattern / ShapeColorPrefs direction, authoring-time derivation via the "AG-APattern UI" use case, minimal implementation plan — design-only prelim1 commit for v0T (no behavior change)

# Design direction

Design-only commit: no executable behavior changes. It records the conceptual
design for **spreadLocation**, a per-shape normalized value (-1..1, relative to
the anchorHue; +1 = CW limit, -1 = CCW limit) that lets the shapes of one
AnchorGroup land on different hues inside a **Spread** around the AG's anchorHue
instead of all on the anchorHue.

Key decisions (all recorded in the new document):

- **Spread**: relative, real-valued, asymmetric CCW/CW extents; the anchorHue and
  its limits move together as a unit. Invariant:
  round(CW extent) + round(CCW extent) <= 35, which makes the inverse mapping
  (hueNum -> location) single-valued.
- **Location -> hueNum**: extents and locations stay real-valued; only the final
  offset is rounded (symmetric, half-away-from-zero) before the single
  HueNumGUI.circularAddOrSubtract call. +1/-1 lands on anchorHue +/- round(extent).
  Zero extents on both sides reproduce today's behavior.
- **Variation runs**: spreadLocation is fixed per shape in the matrix; variation
  comes from changing the anchor pattern (AGHuePattern: spread widths, anchors).
  A shape moved to another AG by a stratg keeps its spreadLocation.
- **Authoring time**: spreadLocation is relative to the anchor pattern the user
  finalizes in the "AG-APattern UI" use case. It is derived at finalization from
  (Template hue, the drawObj's single assigned AG, that AG's finalized Spread),
  may be edited afterwards (UI-deferred), and the saved RelationMatrix records
  the reference anchor pattern it was derived against (form deferred).
- **Working state vs. results**: a mutable working state (per AG: anchorHue,
  CCW extent, CW extent; per drawObj: AG assignment, multi-AG allowed only
  temporarily) is validated at finalization and produces the immutable
  Spread / AGHuePattern / RelationMatrix. Spreads of different AGs may overlap
  or be identical.

# New or modified classes

Planned (NOT implemented in this commit):

- `Spread` (new, immutable, variationmodule model): hueNumAt(location),
  locationOf(hueNum), contains(hueNum), invariants above.
- `AGHuePattern`: will hold four Spreads, with a zero-extent factory from
  AnchorHueSet (compatibility mechanism).
- `ShapeColorPrefs`: gains a real-valued spreadLocation (default 0.0).
- Engine join: AG anchor-hue consumers switch to spread(ag).hueNumAt(location).
- Candidate, deferred: a container class holding RelationMatrix + the reference
  anchor pattern.

Touched in this commit (no behavior change):

- `TemplateWorkFrame`: end-of-method comment and blank lines after
  openAnchorPatternFrameInstance1.
- `AnchorGroup`: javadoc rewording of the class description.

# Flow of execution (design level)

Authoring ("AG-APattern UI", modeled on the legacy AGsInfoFrame +
AnchorPatternFrame; UI design deferred): the user loops between assigning
drawObjs to AGs (RMatrixMiniPrelim-style per-AG membership) and editing Spreads
on the dial (WorkingAnchorPatternState-style working state) -> validation
("single AG per drawObj", "each Spread contains its members' hues") ->
finalization derives spreadLocation per drawObj with Spread.locationOf ->
save RelationMatrix + anchor pattern together.

Run time: stratg resolves the AG (defaultAG or stratg-decided) -> AGHuePattern
supplies that AG's Spread -> Spread.hueNumAt(spreadLocation) -> int hueNum ->
existing palette generation. With zero-extent Spreads and location 0 the result
equals today's anchorHue behavior, so existing tests are the regression gate.

# New documents

- `121426_v0T_SWE_spreadLocation_Design_decisions.md`: the running design record —
  terms (including the "anchor pattern" terminology rule), class roles,
  decisions 1-14, the location -> hueNum rule, the minimal implementation plan
  (model layer, tests first, with proposed defaults to confirm), and open
  questions (enlarge/shrink rules, container class; serialization, identity,
  UI, automated assignment deferred).
- `COMMIT_MESSAGE_121426_v0T-prelim1.md`: this commit message.

# Modified documents

- `121026_v0S_SWE_Species_Design_Plan_ostDot_by_Value_Close-Satur.md`: added
  section 5, post-implementation notes — the checklist and gotchas for adding
  the next FrozenShapes species.

# Verified

Documentation and comment/javadoc-only changes; no tests were run for this commit.
