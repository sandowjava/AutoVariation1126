# SmartPicTopUIFrame — Design Plan (120426, v0M)

Design plan for adding `SmartPicTopUIFrame`, the new UI window for *using* a SmartPic, and for slimming `CreateSmartPicFrame` back to its proper role of *creating* SmartPics.

## 1. Terminology

- **SmartPic usage session** — the bundle of one `SmartPic` instance + its `SmartPicTopUIController` + its `SmartPicTopUIFrame`, holding that SmartPic's usage state (chosenTemplate/chosenTemplateFile, userFrozenShapes, last run params). Each "Create SmartPic" invocation spawns one new, independent SmartPic usage session; multiple sessions may coexist simultaneously.

## 2. Decisions

- **No-linkage factory model.** `CreateSmartPicController` is a factory of SmartPic usage sessions, not a parent. Its only relationship to a `SmartPicTopUIController` is the single moment it spawns one — inside `createSmartPic()`, after the factory call succeeds, handing it `smartPic`, `chosenTemplate`, `chosenTemplateFile` (+ `mediator`). After the handoff, no reference flows in either direction. Closing `CreateSmartPicFrame` (DISPOSE_ON_CLOSE) does NOT close or change any open `SmartPicTopUIFrame`.
- **Multi-instance.** The design intent is that multiple `SmartPicTopUIFrame`s can be open at once. Each usage session pins its own `chosenTemplate` object; a later Template re-selection in the creation frame cannot disturb an existing session.
- **Separate controller.** A distinct `SmartPicTopUIController` owns each usage session — matching the rationale that the frame is for *using* a SmartPic and both will evolve.
- **"Save new AGHuePattern..."** moves to the **top** of the "VariationGoals" menu in `SmartPicTopUIFrame` (renamed from "Save AGHuePattern..."), since the user may want to create a new AGHuePattern for the current SmartPic before creating the 12 variations.
- **"Select VariationGoalSpecies"** is a disabled stub for now, with a comment recording the design direction (user will choose from the available VariationGoal species; a species-chooser window comes later).
- **Re-creating a SmartPic** (what happens when "Create SmartPic" runs while a usage session is already open): DEFERRED — to be discussed separately. Under the no-linkage model the natural behavior is that each invocation spawns another usage session.
- **Placement/title/content defaults (accepted):** each `SmartPicTopUIFrame` opens to the right of `CreateSmartPicFrame` with a small cascade offset so multiple sessions don't stack; title format `"SmartPic: <name>"`; minimal content (SmartPic name + shape count + status line).

## 3. Class map

### `SmartPicTopUIFrame` (new, `com.csurf.variationmodule.view`)

View-only, same `Actions`-interface pattern as `CreateSmartPicFrame`.

- **Title:** `"SmartPic: <name>"`.
- **Menu "VariationGoals":**
  - "Save new AGHuePattern..." → `saveAGHuePattern()`
  - "QuadVariety (legacy)" → `createVariations()` (the current flow, renamed from "Create 12 variations")
  - "Select VariationGoalSpecies" → disabled stub
- **Menu "Aux-info Controls":**
  - "Select Frozen drawObjs" → `showUserSelectFrozenFrame()`
  - "Template drawObj list" → `showTemplateDrawObjList()`
  - "Hue anchors/frozen" → `showHueAnchorsFrozen()`
- **Content:** SmartPic name label, shape-count label, status line.

### `SmartPicTopUIController` (new, `com.csurf.variationmodule.controller`)

Owns one usage session. Receives `smartPic`, `chosenTemplate`, `chosenTemplateFile`, `mediator` at construction; creates its own `TemplateStorage` and `SmartPicTopUIFrame`.

Migrates from `CreateSmartPicController`:

- **State:** `smartPic`, `chosenTemplate`, `chosenTemplateFile`, `userFrozenShapes` (+get/set), `lastAgHuePattern`, `lastFrozenSet`, `RunParams` record.
- **Actions:** `createVariations`, `chooseRunParameters`, `loadPaletteColoredTemplates`, `openVariationInWorkFrame`, `variationName`, `showTemplateDrawObjList`, `showHueAnchorsFrozen`, `showUserSelectFrozenFrame`, `saveAGHuePattern`.

### `CreateSmartPicController` (slimmed to factory role)

- **Keeps:** `chooseTemplate` (+ the naming dialog), `chooseAgPrefsFile`, `createSmartPic` (factory call → spawn `SmartPicTopUIController`), `showHelpDoc`, `chooseFile`/`ensureAgPrefsDir`/`stripJsonExtension` helpers, file/status plumbing.
- **Drops:** `smartPic` field (becomes a local between factory call and spawn), `chosenTemplate` stays (needed to create another SmartPic), all migrated usage actions/state.

### `CreateSmartPicFrame` (updated)

- Menu `3)SmartPic`: keeps "Create SmartPic"; **removes** "Create 12 variations".
- Menu `4)Controls-info` → renamed **"Help"**; keeps only "Help -open help doc"; the three moved items are removed.
- Dead `Actions` methods (`createVariations`, `showUserSelectFrozenFrame`, `showTemplateDrawObjList`, `showHueAnchorsFrozen`, `saveAGHuePattern`) are dropped from the interface; the frozen-set `JMenuItem` field goes too.

## 4. Coupling changes

- **`UserSelectFrozenFrame`** constructor currently takes `CreateSmartPicController owner` (and constructs `UserSelectFrozenController` with it). Retarget the parameter type to `SmartPicTopUIController` (or a narrow receiver interface exposing `setUserFrozenShapes`/`getSmartPic`/`getMediator`).
- **`AGHuePatternSaveDialog`** is constructed inside `saveAGHuePattern()` — moves with the method; its parent becomes the `SmartPicTopUIFrame`.
- **Other references to `CreateSmartPicController`/`CreateSmartPicFrame`** (`ApplicFrame`, `TemplateWorkFrame.createSmartPic()`, `RelationMatrixEditorController`, `CreateRMatrixController`, `RelationMatrixEditorFrame`) construct the creation controller/frame — they are entry points only and need no changes; verify at compile time.

## 5. Flow

1. User picks Template → naming dialog → picks AGprefs file.
2. "Create SmartPic" → `SmartPicFactory.createSmartPic(template, agprefsPath, name)` succeeds → controller constructs `new SmartPicTopUIController(smartPic, chosenTemplate, chosenTemplateFile, mediator)`, which creates and shows its `SmartPicTopUIFrame`.
3. Creation frame stays open for further SmartPic creation; each usage session is thereafter fully independent.

## 6. Verification

- `mvn compile test-compile` clean; run `RelationMatrixRoundTripTest` + `SmartPicCycleTest`.
- Manual check: create two SmartPics from one `CreateSmartPicFrame`; confirm two independent `SmartPicTopUIFrame`s; close the creation frame; confirm both sessions still function.

## 7. Out of scope

- VariationGoal-species chooser window and species dialog.
- SmartPic persistence, name uniqueness enforcement, rename operation.
- Re-create semantics (deferred decision).
- `SmartPicTopUIFrame` evolution beyond the initial menus/content.
