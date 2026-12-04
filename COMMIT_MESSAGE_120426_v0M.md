# COMMIT_MESSAGE_0M (120426): SmartPic usage session — new SmartPicTopUIFrame/SmartPicTopUIController split usage out of the creation UI; user-given SmartPic names

Final commit for version 0M. This commit lands two related pieces: (1)
every SmartPic instance now carries a user-given name, captured at
Template-selection time; and (2) SmartPic *use* functionality moves out of
CreateSmartPicFrame into a new, fully independent SmartPicTopUIFrame +
SmartPicTopUIController pair — one per SmartPic, so multiple SmartPic
usage sessions can be open at once.

## New functionality: SmartPic names

- `SmartPic` (modified): new immutable `name` field (required by the
  constructor, surfaced by `name()`). Validation: max 40 chars, trimmed,
  non-empty, rejects filename-unsafe characters `/\:*?"<>|` and ISO
  control chars via `nameError(String)`.
- `SmartPicFactory.createSmartPic(Template, Path, String)` (modified):
  the name parameter flows through both the positional v1 and the
  UUID-keyed v2 AGprefs paths.
- `CreateSmartPicController.chooseTemplate()` (modified): a modal naming
  dialog appears immediately after the saved-Template selection. It
  suggests the first 20 characters of the Template display name (filename
  fallback), re-prompts on invalid input, and cancelling aborts the whole
  Template selection. The pending name shows in the creation frame until
  it becomes the created SmartPic's name.
- `CreateSmartPicFrame` (modified): new "SmartPic name" label row.

## New functionality: SmartPic usage sessions

A **SmartPic usage session** is the bundle of one SmartPic instance, its
`SmartPicTopUIController`, its `SmartPicTopUIFrame`, and that session's
usage state. The creation side is now a pure factory: it hands the
created SmartPic + Template context to a new session controller and
retains no reference to it — there is NO ongoing linkage, and closing
the creation window does not affect open sessions.

- `SmartPicTopUIFrame` (new, `view` package): the display window for a
  usage session. Title `SmartPic: <name>`; content shows the SmartPic
  name, its shape count, and a status line. Menus:
  - **VariationGoals**: "Save new AGHuePattern..." (top — the user may
    want a new pattern before running variations), "QuadVariety (legacy)"
    (the former "Create 12 variations" flow), and "Select
    VariationGoalSpecies" — a disabled stub documenting the design
    direction (user chooses from the species).
  - **Aux-info Controls**: "Select Frozen drawObjs", "Template drawObj
    list", "Hue anchors/frozen".
- `SmartPicTopUIController` (new, `controller` package): owns one usage
  session. Pins `smartPic`, `chosenTemplate`, and `chosenTemplateFile` as
  final construction-time state, plus `userFrozenShapes`,
  `lastAgHuePattern`/`lastFrozenSet`, and the `RunParams` record. Holds
  all migrated action methods: `createVariations` (run-parameter dialog +
  clean-cycle + palette application + VariationDisplayFrame),
  `saveAGHuePattern`, `showTemplateDrawObjList`, `showHueAnchorsFrozen`,
  `showUserSelectFrozenFrame`, `setUserFrozenShapes`, and helpers
  (`chooseRunParameters`, `loadPaletteColoredTemplates`,
  `openVariationInWorkFrame`, `variationName`).

## Flow of execution

`Create SmartPic` (creation frame) → `SmartPicFactory.createSmartPic` →
`new SmartPicTopUIController(created, chosenTemplate, chosenTemplateFile,
mediator)` → `launch(Point)`. The new frame opens to the right of the
creation window with a 30px cascade per spawned session. Inside a session,
"QuadVariety (legacy)" runs the parameter dialog, `VariationPaletteExtractor`
clean cycle, palette application onto 12 fresh Template copies, and the
`VariationDisplayFrame` — unchanged behavior, now session-scoped.
"Select Frozen drawObjs" still opens a scratch TemplateWorkFrame plus the
modeless `UserSelectFrozenFrame`, whose commit now installs the shape set
on the session controller.

## UI menu changes (CreateSmartPicFrame)

- `3)SmartPic` keeps only "Create SmartPic" — "Create 12 Variations" is
  removed (it lives on the usage frame as "QuadVariety (legacy)").
- `4)Controls-info` renamed to **Help**, keeping only "Help -open help
  doc"; the three aux items moved to the top frame.
- `Actions` interface slimmed to `chooseTemplate`, `chooseAgPrefsFile`,
  `createSmartPic`, `showHelpDoc`; the usage-only enable setters are gone.

## Retargeted collaborators

- `UserSelectFrozenFrame` / `UserSelectFrozenController` (modified): the
  owner type is now `SmartPicTopUIController`; a committed frozen set
  lands on the usage session that opened the selection UI.
- `CreateSmartPicController` (modified): factory role only — Template
  selection + naming, AGprefs selection, SmartPic creation, session
  spawn, help, and file/storage plumbing.

## Documents and tests

- `120426_v0M_SWE_SmartPicTopUIFrame_Design_plan.md` (new): the design
  plan for this refactor (usage-session model, no-linkage rule).
- `RelationMatrixRoundTripTest` / `SmartPicCycleTest` (modified): factory
  calls updated for the name parameter.
- `COMMIT_MESSAGE_120426_v0M.md` (new): this file.

Verified: `mvn compile test-compile` clean; `RelationMatrixRoundTripTest`
and `SmartPicCycleTest` pass. Manual smoke: two SmartPics created from one
creation frame → two independent, cascaded top frames that survive closing
the creation window.
