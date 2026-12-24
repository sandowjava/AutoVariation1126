COMMIT_MESSAGE_0U-prelim1 (122426): retention-closure implementation plan doc + SmartPicTopUIFrame templateDisplayPanel (60x60 pinned-Template rendering, usage-session identity cue) + HueNumGUI 1-36 range check & tests — prelim1 commit for v0U

# Design direction

v0U opens the retention-closure feature: carrying the anchorPattern in
effect from a selected variation's `VariationResult` into the saved
RelationMatrix document. This commit is the design baseline plus two small
independent fixes — no engine or persistence behavior changes yet.

- **Implementation plan doc**: `122426_v0U_SWE_Retention_Closure_Implementation_Plan.md`
  records the settled decisions (D-RC-1..10): the retained anchorPattern
  lives on reified candidate objects carrying the `VariationResult`
  verbatim (provenance, not session trivia); promotion = explicit user
  action spawning a NEW SmartPic usage session (no in-place swap);
  TemplateRef interim = Option B save-then-promote (Option A documented);
  persistence = a self-contained `referenceAnchorPattern` field in
  `AgPrefsDocument` carrying name + 4 anchor hues + 4 Spread extents BY
  VALUE (ephemeral synthetics are unresolvable by name; formatVersion
  stays 2 — optional additive); the document itself is the "two halves"
  container, session-side container deferred; transfer into
  `RelationMatrixDraft` is explicit, never implicit.

- **templateDisplayPanel**: each SmartPic usage session's
  `SmartPicTopUIFrame` now renders its session-pinned Template at 60x60
  via the existing `ThumbnailPanel` fit-to-bounds renderer — the visual
  identity cue distinguishing concurrent usage sessions (the displayed
  Template IS the SmartPic in the user's mental model). Delivered via a
  `setTemplate(Template)` setter rather than a ctor param so the future
  Template re-face/swap direction uses the same seam; null clears the
  panel. Panel sits in `BorderLayout.EAST` inside a GridBagLayout holder
  (stays square), reuses `ThumbnailPanel` — zero new rendering code.

- **HueNumGUI range check**: `getHueNumGUIInstance(userFacing)` now
  validates the 1-36 user-facing range and throws
  `IllegalArgumentException` naming the invalid value (previously
  ArrayIndexOutOfBounds on 0 or 37). Tests added in `HueNumGUITest`;
  stale javadoc in `SyntheticAGHuePatternAssigner` corrected.

# Classes involved

Modified: `SmartPicTopUIFrame` (templateDisplayPanel field, EAST holder,
setTemplate); `SmartPicTopUIController` (one-line wiring:
`frame.setTemplate(context.currentTemplate())` at session construction);
`HueNumGUI` (factory range check); `SyntheticAGHuePatternAssigner`
(javadoc); `HueNumGUITest` (range-check tests).

Unchanged by design: `SmartPic`, `SmartPicContext` (pairing stays
immutable — the pinned Template is read, never mutated), `ThumbnailPanel`,
`VariationResult`, `AgPrefsDocument`.

# Flow of execution

Usage-session construction: CreateSmartPicController ->
`new SmartPicTopUIController(smartPic, chosenTemplate, chosenTemplateFile)` ->
`new SmartPicContext(smartPic, chosenTemplate, chosenTemplateFile)` (pins
the pairing) -> `new SmartPicTopUIFrame(this, smartPic)` ->
`frame.setTemplate(context.currentTemplate())` ->
`ThumbnailPanel.setDrawObjs(template.getAllDrawObjs())` -> fit-to-bounds
render of the Template's drawObjs in their AWT colors. Each subsequent
usage session displays its own pinned Template — the distinctness cue.

Target flow (planned, not implemented): runCleanCycle results -> zip into
SmartPicCandidate{slot, Template, VariationResult} on a controller-side
SmartPicVariationRun -> explicit transfer projects
`AnchorPatternRefs.from(result.agHuePatternInEffect())` into a
model-side `ReferenceAnchorPattern` -> `SmartPicContext` holder ->
`RelationMatrixDraft` -> `AgPrefsDocument.referenceAnchorPattern` -> file;
load reverses through `fromDocument`.

# Documents

- `COMMIT_MESSAGE_122426_v0U-prelim1.md`: this commit message.
- `122426_v0U_SWE_Retention_Closure_Implementation_Plan.md`: the v0U
  implementation plan — context and prior decisions, terminology, ten
  design decisions with rationale, verified current-state code facts
  (including the dual-channel RelationMatrix caveat), new/changed class
  table, JSON schema for `referenceAnchorPattern`, target execution flow,
  five implementation phases, rejected alternatives, open items O-1..O-5,
  validation/test strategy.

# Data files

Four new dev_storage files (two Template palettes + their drawObj-group
sidecars): heroEye122326OrngMgntaDrk-4hues-v1,
heroEye122326rosyMauvsDk-4hues-v1.

# Verified

`mvn -q compile` clean. HueNumGUI range-check covered by HueNumGUITest
(invalid 0/37 throw; endpoints 1/36 accepted).
