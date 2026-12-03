# COMMIT_MESSAGE_0M-prelim3 (120326): New v1-baseline VariationGoal design document superseding the 112926 design doc; FineTuneCookKeepEV stress-test worksheet

Third preliminary commit for the "VariationGoal" feature (version 0M).
Documentation only: no code changes. The centerpiece is a consolidated
design document that supersedes the 112926 design document (kept unchanged
as a historical record), plus a new stress-test worksheet.

## New documents

- `120326_v0M_SONNET_VariationGoal_Design_v1baseline.md` (new): the v1
  baseline design document for the VariationGoal feature. Consolidates the
  feature doc, the run-time anchorPattern analysis, and the 120326
  spec-roles-and-flow guide into a single design reference, with every claim
  tagged `[CODE]`, `[DECIDED]`, `[PROPOSED]` or `[OPEN]`.
- `120326_v0M_SONNET_StressTest_FineTuneCookKeepEV_worksheet_draft1.md`
  (new): stress-test worksheet for the palette-based
  `FineTuneCookKeepEV` species.
- `COMMIT_MESSAGE_120326_v0M-prelim3.md` (new): this file.

## Design document contents (chapter outline)

- **Front matter:** status, tag legend (`[DECIDED]`, `[PROPOSED]`, `[OPEN]`,
  `[CODE]`), how to read it, supersedes the 112926 design document.
- **Feature goals:** points to the 112926 feature document as the goals
  document.
- **Vocabulary:** brief; points to the 120326 guide for the novice-level
  explanation.
- **Architecture overview:** the four moments, the pipeline diagram, the
  layering of spec, stratg and record.
- **Execution contract:** channels, phases, stratg order, where 555 and 594
  sit.
- **Spec, param and schema mechanism:** `StratgParam`, `ParamKind`
  (including `AG_ABSTRACT_PATTERN`), slot affinity, extraction, fail-fast.
- **Species model:** family versus species, `VariationGoal`, the catalog,
  `VariationGoalCook`, `VariationCycleSpec`, `CycleKind` (D5).
- **Inputs and reference data:** role-keyed `Inputs` (D2), the 031 freeze
  role (D3), `RMatrixFacts`, the Template palette.
- **anchorPattern machinery:** `AGAbstractPattern`, 594, D1, D4, hue
  numbering, dialog-time analysis for TuneUp.
- **Driver and `runCleanCycle`:** verification driven by contract data, the
  single entry point.
- **Species reference:** one table per species with kind, definition status
  and stress-test status.
- **Decision log:** D1-D5 plus the earlier settled decisions, each with its
  date and rejected alternatives.
- **Open-questions register:** consolidated from all sources.
- **Sequencing and status:** revised implementation order, what is coded and
  what isn't.
- **Forward compatibility:** spreads, automated assembly.
- **Appendix A - supersession map:** how the new document maps onto the old.
- **Appendix C - evidence index:** code files read.

## Revised documents

- `120326_v0M_SONNET_VariationGoal_Design_v1baseline.md`: revisions applied
  after initial staging (working-copy edits folded into this commit).

## Verification

Documentation-only commit; no code changed, no tests run.
