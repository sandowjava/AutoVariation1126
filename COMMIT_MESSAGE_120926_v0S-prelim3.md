# COMMIT_MESSAGE_0S-prelim3 (120926): SmartPicContext reifies the session composition + real CookSpeciesInputs materializer (Phase 6 core)

The "composition of artistic intelligence" is now a first-class object:
SmartPicContext owns the SmartPic ↔ currentTemplate pairing and the
session's usage state; the controller holds one context instead of the
loose fields; and the real CookSpeciesInputs materializer (D-CTX-4)
reads the context at dialog end, replacing the interim factory.
146/146 tests green.

New functionality (Phase 6, core):
- SmartPicContext (variationmodule.model — deliberately varyengine-free:
  the package direction is varyengine → variationmodule.model only):
  holds the smartPic + currentTemplate + currentTemplateFile pairing,
  the RelationMatrix in effect (lazily derived, swappable for a
  tailored matrix), the user frozen selection, and the last-run
  parameters; currentTemplateIdentity() supplies the .json-stripped
  filename the dialog binds into inputIdentities.
- CookInputsMaterializer (varyengine.cooks): forSpecies(goal) stocks
  each declared required cook-input role from the context
  (RELATION_MATRIX → context.relationMatrix(); roles with no context
  supplier fail loudly until member kinds grow). InterimCookInputsFactory
  deleted.
- SmartPicTopUIController rewired: all six loose fields
  (smartPic/chosenTemplate/chosenTemplateFile/userFrozenShapes/
  lastAgHuePattern/lastFrozenSet) moved into the context; the funnel
  call materializes the desk via CookInputsMaterializer;
  variationGoalId stays a controller field (a varyengine type cannot
  ride the context without a circular package dependency);
  setVariationGoal/getVariationGoal + dialogSpecFor(goal, params) are
  the species chooser's wiring points — non-QuadraticVariety species
  fail loudly until their dialogs exist.

Flow of execution (unchanged funnel, real supplier):
  session → SmartPicContext (composition + RelationMatrix in effect) →
  chooseRunParameters → dialogSpecFor(variationGoalId) →
  CookInputsMaterializer(context).forSpecies → CookDispatcher →
  species cook → VariationCycleSpec → BoundaryInputsLoader (fresh
  Template via inputIdentities) → VariationDriver → engine → palettes.

NOT COMPLETE: Phase 6 remaining — the species-chooser window and its
menu hook (wiring points exist; only QuadraticVariety has a dialog
today — TuneUp's dialog needs the dialog-time analyzer classes, which
are out of scope), plus per-species dialog UIs. Phase 5 remainder:
HopskotchPalettesCook (needs a new per-drawObj A/B-selection stratg),
produced-colorings Explore (gated on PaletteArray, D-COOK-15).
