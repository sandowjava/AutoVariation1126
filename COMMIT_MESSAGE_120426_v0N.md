# COMMIT_MESSAGE_0N (120426): Unique SmartPic session names via a generic NameRegistry; MonotriWorkFrame child-window lifecycle fix

## Overview

Two independent hardening changes on top of the version 0M SmartPic
usage-session work:

1. **Unique SmartPic session names, enforced.** Two simultaneously open
   SmartPic usage sessions can no longer share a name. "Create SmartPic"
   still spawns a new independent session on every invocation; when the
   pending name collides with an already-open session, the user is warned
   and re-prompted inline for a different valid name instead of spawning a
   duplicate-named session.
2. **MonotriWorkFrame child-window lifecycle fix.** Every MonotriWorkFrame
   spawned from a TemplateWorkFrame is now registered as a linked child, so
   it is disposed when its parent TemplateWorkFrame closes — ending the
   technical debt where double-click-spawned Monotri windows outlived their
   owning frame.

## New classes

- **`com.csurf.core.NameRegistry<V>`** — reusable generic name→instance
  lease registry: atomic `tryRegister` (duplicate names rejected without
  disturbing the live lease), ownership-checked `deregister` (a stale
  release cannot evict a newer same-named instance), `isNameInUse`, `get`.
  `ConcurrentHashMap`-backed, thread-safe. Deliberately generic so other
  display types can hold their own instance later.
- **`pkgVariationModule.NameRegistryTest`** (test) — unique registration,
  duplicate rejection, ownership-checked release, null/blank rejection.

## Modified classes

- **`SmartPicTopUIController`** — now holds a shared
  `private static final NameRegistry<SmartPicTopUIController> OPEN_SESSIONS`
  — the single app-wide namespace for session names (the registry cannot
  live in the creation controller because sessions outlive and cross
  CreateSmartPicController instances). The constructor leases the SmartPic
  name via `tryRegister` (throwing `IllegalStateException` as a defensive
  backstop) and a `windowClosed` listener on the SmartPicTopUIFrame
  releases the lease when the session ends. New static
  `isNameInUse(String)` is the creation-side collision check.
- **`CreateSmartPicController`** — `createSmartPic()` checks
  `SmartPicTopUIController.isNameInUse(pendingSmartPicName)` before calling
  the factory; on collision it calls the new `chooseNewSessionName(String)`
  inline rename prompt, which warns that the name is already open and
  re-prompts until the entry both passes `SmartPic.nameError` and is
  unused (Cancel aborts creation — no session is spawned). A successful
  rename updates `pendingSmartPicName` and the frame's SmartPic-name label.
- **`TemplateWorkFrame`** — new `linkMonotriFrame(MonotriWorkFrame)` helper
  extracting the child-registration block from `openMonoTriFrameLinked`
  (sets `activeMonoTriFrame`, installs the focus listener, installs the
  close-removal listener, adds to `linkedMonoTriFrames`). All four
  previously-unregistered `new MonotriWorkFrame(...)` spawn sites — two in
  `openMonotriWorkFrameWithCurrentHue`, two in
  `openMonotriWorkFrameWCurrFocusSwatch` — now call it before
  `setVisible(true)`. The frame's `windowClosed` handler now also calls
  `closeAllLinkedFrames()` as a safety net, so a programmatic `dispose()`
  (which never fires `windowClosing`) still cascades to linked children.

## Flow of execution

### Unique session names

1. User picks a Template → `chooseSmartPicName` validates and stores the
   `pendingSmartPicName`.
2. "Create SmartPic" → `createSmartPic()` checks `isNameInUse` against the
   shared `OPEN_SESSIONS` registry. Collision → warning dialog +
   `chooseNewSessionName` loops until a valid unused name; Cancel returns
   without constructing a session.
3. Factory builds the SmartPic under the final name; the new
   `SmartPicTopUIController` constructor atomically leases the name into
   `OPEN_SESSIONS`, so racing or unmanaged duplicates are rejected at
   registration too.
4. Closing the `SmartPicTopUIFrame` fires `windowClosed` →
   `deregister(name, controller)` releases the lease — the name becomes
   reusable. Only the owning controller's mapping is removed.

The no-linkage factory model is preserved: the creation controller only
*queries* the shared namespace and never holds references to spawned
sessions.

### MonotriWorkFrame lifecycle

`linkedMonoTriFrames` already existed, but 4 of 5 spawn sites (the two
double-click paths) bypassed it — those frames escaped disposal, the
Template-load `updatePanelDisplayStates()` refresh, `activeMonoTriFrame`
ColorSource selection, and the linked-frame shortcut dispatcher
(`isLinkedFrameShortcutWindow` checks `linkedMonoTriFrames.contains`, so
⌘Z/⌘B/⌘A/⌘D were dead while an unregistered frame was focused). Now every
spawn funnels through `linkMonotriFrame`, and both close paths —
`windowClosing`→`cleanup()` and the `windowClosed` safety net — cascade
to all children.

## Display aspects

- **`SmartPicTopUIFrame`** (existing session display) continues to title
  itself `SmartPic: <name>`; uniqueness enforcement guarantees two open
  top frames never show the same name.
- The creation frame's SmartPic-name label updates if the user accepts a
  rename after a collision, so the displayed pending name stays accurate.
- The collision rename prompt is an inline `JOptionPane` input dialog
  (warning icon) that carries the validation error into the next prompt —
  same pattern as the existing Template-selection naming dialog.

## Tests

- `NameRegistryTest` — new, 4 tests.
- `RelationMatrixRoundTripTest`, `SmartPicCycleTest` — pass unchanged.
- Manual verification: second "Create SmartPic" with unchanged inputs →
  rename prompt; double-click-spawned Monotri frame closes with its
  TemplateWorkFrame; ⌘Z works while a Monotri frame is focused.
