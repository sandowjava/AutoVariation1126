# Run-time anchorPattern: Data-Flow Analysis and Design Alternatives (prelim1)

**File:** `113026_v0M_SONNET_Run-time_AnchorPattern_Analysis_prelim1.md`
**Date of discussion:** Nov 29-30, 2026
**Status:** PRELIMINARY. Captures the discussion so far. Nothing in this document is a design decision unless it is explicitly marked as agreed.
**Revision 2 (Nov 30, late):** adds the species types (anchorPattern-based and palette-based FrozenShapes; AGPattern species that vary the anchorPattern row by row), the input AGHuePattern / row AGHuePattern vocabulary, row-scoped versus cycle-scoped anchorPatterns, and alternatives F2, G and H. Statements in revision 1 that assumed every FrozenShapes species uses an anchorPattern, or that every row uses the input AGHuePattern unchanged, are corrected (see 13.3).
**Revision 3 (Dec 1, 2026):** records decision **D1** (Section 15): the row's `StratgSpec` is the carrier of the recipe (AGAbstractPattern and AG1 hueNum), and one new full stratg synthesizes the row AGHuePattern and assigns hues, using a shared pure helper (alternative E). The earlier statement that "the 930 stratg" is a full producer stratg is withdrawn; the name "930" in Sections 1-14 is only the discussion's working name for the role that D1 now fills. Sections 1-14 are kept as the discussion record and are annotated where D1 supersedes them. No hue-number content was changed.
**Revision 4 (Dec 2, 2026):** records decisions **D2** (the Template palette is supplied to every row through a role-keyed, read-only `Inputs`) and **D3** (the freeze reference role is a param of stratg 031), the four-moment vocabulary, the terms "dialog AGHuePattern" and "congruity row", and the FrozenShapesCookTuneUp sketch so far (Section 16).
**Revision 5 (Dec 2, 2026, evening):** adds Section 17: the complete FrozenShapesCookTuneUp sketch (dialog sequence and the three new analysis classes), my observations on it, the questions still open, and the species' entry for the taxonomy. No new decisions are recorded in Sections 17.1-17.6.
**Revision 6 (Dec 2, 2026, night):** adds Section 17.7: decision **D4** (the AG1 hueNum param is user-facing 1-36; `FIRST_ANCHOR_HUE` is no longer code-facing) and the new `AGAbstractPattern` class. The numbering question of Section 2.6 is answered for the AG1 hueNum param.
**Revision 7 (Dec 3, 2026):** adds Section 17.8: decision **D5** (ownership and shape of `CycleKind`: three kinds, the new `INDEPENDENT_FREEZE`, the kind chosen per species by the cook, the enum carrying its own contract data) and the status of the species taxonomy (postponed). Updates the three places that said the owner of `CycleKind` was undecided (10.5, 16.3, 16.6).

**Related documents:**
- `112926_v0M_SWE-2_VariationGoal_architecture_Design_prelim1.md`
- `112926_v0M_SWE-2_VariationGoal_feature_architecture_prelim1.md`
- `120326_v0M_SONNET_VariationGoal_Spec_roles_and_flow.md` (the novice-oriented walk-through of the spec classes, created Dec 3; its Chapter 9 describes the proposed classes, including `CycleKind`)

---

## 1. Introduction and status

### 1.1 The design direction is NOT well-defined yet

**The design direction for carrying a run-time anchorPattern through the pipeline is NOT well-defined yet.**

**It is not even a decided requirement that a run-time synthetic anchorPattern needs to be carried in the pipeline.** It may be decided that an approach like alternative **E** (a single stratg that creates and applies) or alternative **F** (pre-compute in the cook and bind by name) is better.

**The design direction for using a synthetic run-time anchorPattern is NOT well-defined yet. The best approach is still a wide-open question.**

Since revision 1, the discussion has added alternatives F2, G and H (Section 8) and clarified the species types (Section 2.6). None of this changes the status above.

**Update (Dec 1, revision 3):** the status above is partly superseded. The user confirmed that every species under consideration fixes the AGAbstractPattern and the AG1 hueNum from the dialog choices plus the cook's per-row recipe, and decided on alternative E with a shared helper (decision D1, Section 15). A run-time carrier (A-D) is therefore not needed for these species.

We do not want to get locked into any prematurely narrow assumptions about the refactoring. This document therefore:

- records the vocabulary agreed so far,
- records what the existing code does (verified by reading it),
- lays out all alternatives with pros and cons,
- records the other pipelines (FineTuneCookKeepEV, Template palette plus bootstrap base, HopskotchPalettesCook, palette-based FrozenShapes, AGPatternCookComplemVariety) that bear on the choice, and
- lists open questions.

### 1.2 What is agreed and what is not

**Agreed by the user (design intent):**

- **[SUPERSEDED Dec 1]** Earlier text here said "Stratg 930 will be a full stratg". The user withdrew that: the role was undefined, and it was never decided. **Decision D1 (Dec 1, Section 15):** the stratg's `StratgSpec` carries the recipe (AGAbstractPattern, AG1 hueNum); one new full, executable, registered stratg creates the row AGHuePattern from them via a shared helper and assigns hues. No separate "930" producer stratg.
- The new design needs stratgs like 920/921 to continue assigning an AG number to each drawObj. That part of the essential flow (anchorPattern -> hueNum -> ostDot) is unchanged.
- The existing 555 does **not** need to be retrofitted to accept a down-stream anchorPattern. [Superseded by D1: the new stratg does not receive an `AGHuePattern` from up-stream; it synthesizes it itself from its own bound params (Section 15).]
- [Superseded by D1] Earlier text: "a family of stratgs similar to 930 will exist". Under D1 the same new stratg serves both the AGPattern species and the anchorPattern-based FrozenShapes type (the cook binds different values per row, or the same values in all 12 rows). A palette-based FrozenShapes species uses no anchorPattern and none of this.
- **Species types (clarified Nov 30).** The FrozenShapes family is defined only by having a set of frozen drawObjs (stratg 031). It is NOT defined by using an anchorPattern.
  - **anchorPattern-based FrozenShapes species** (today's): all 12 rows share ONE anchorPattern. Otherwise frozen and unfrozen drawObjs within a row would be inconsistent, which violates the user's mental model and adds unnecessary complexity.
  - **palette-based FrozenShapes species** (for example FrozenShapesCookFineTuneKeepEV): no anchorPattern in any row, and no bootstrap base. It works one drawObj at a time from the Template palette, like FineTuneCookKeepEV, plus a frozen set handled as usual by 031. A frozen drawObj keeps exactly its Template palette color. All stratgs are in the 5xx band or lower.
  - Other FrozenShapes types may exist later (out of scope).
- **AGPattern species** (for example AGPatternCookComplemVariety) vary the anchorPattern from row to row. The cook receives an input AGHuePattern and synthesizes a concrete row AGHuePattern for each row according to that row's recipe approach, using it as the basis for that row's 555 spec. A row may alter the input AGHuePattern or leave it unchanged. Assuming every row uses the input unchanged is incorrect (2.6).
- `VariationResult` should record the anchorPattern in effect, or explicitly record that none is in effect (Section 9.5).
- A single row needing two different anchorPatterns at once is theoretically possible in far-future pipelines, but it is **excluded** from the present design analysis.

**Not decided:**

- ~~Whether a run-time anchorPattern must be carried between stratgs at all.~~ **Answered Dec 1:** no, for every species under consideration (D1, Section 15).
- ~~Which of alternatives A-H (Section 8) is best.~~ **Decided Dec 1:** E (D1). A-D, F, F2, G, H remain recorded as considered.
- ~~Where the logic that derives a row AGHuePattern lives.~~ **Decided Dec 1:** in the new stratg, through a shared pure helper. The cook decides which recipe values it binds per row (Section 15).
- ~~Whether the Template palette lives in `RMatrixFacts` or `Inputs` (Section 10.6).~~ **Decided Dec 2:** in a role-keyed, read-only `Inputs` (D2, Section 16).

### 1.3 Evidence labels used in this document

- **[code]** verified by reading the source files in this session.
- **[doc]** taken from the two design docs as cited earlier in the discussion. Section numbers were not re-verified in this session and should be re-checked against the current revision of the docs.
- **[inferred]** my reasoning or characterization; not stated in code or docs.
- **[design intent]** stated by the user in the discussion.

Line numbers are as read on Nov 30, 2026 and may drift.

---

## 2. Vocabulary

The vocabulary was established term by term in the discussion. Terms the user has accepted are marked **agreed**.

### 2.1 hue pattern versus anchorPattern (NOT synonymous) - agreed

| | hue pattern | anchorPattern |
|---|---|---|
| **What it is** | The collection of "occupied" hues: a hue (one of 36; see the numbering note in 2.6) is occupied if any drawObj's color resides in that hueNum | Always exactly four hueNums (duplicates allowed): the central hues of AG1..AG4 |
| **Size** | 1 to 36 hueNums | Exactly 4 |
| **Existence** | ALWAYS exists, implicitly. An explicit form (a class or variable) is seldom needed in the current code | Entered the pipeline so far only as a stored instance, accessed by name |
| **Role** | The outcome: what the palette actually contains | A way of CREATING hue patterns; also usable for ANALYZING hue patterns |
| **Relationship** | Typically created FROM an anchorPattern by a stratg like 555 | Often seen as an idealized version of a hue pattern, but that is an over-simplification |

**Never assume** the hue pattern equals, or is a subset of, the hues in the anchorPattern.

- In the current implementation, 555 sets each drawObj's hueNum to exactly its AG's central hue, so the hue pattern happens to be a subset of the anchorPattern's hues. That is a simplified implementation.
- The future "Spread" mechanism will let a drawObj get a hueNum in the vicinity of its AG's central hue. In general the two are different.

**Naming rule:** never use the unqualified word "pattern". Always say "anchorPattern" or "hue pattern", and name any other sort explicitly (for example "call-and-return"). Use "AGHuePattern" only for the code's named anchorPattern instance (`AGHuePattern` / `AnchorHueSet`).

### 2.2 AG vocabulary - agreed

- **AG**: anchor group. An AG number is an integer 1-4. It identifies a group; it is not a hue. An AG number is an index into an anchorPattern.
- **AG assignment**: the function A that maps each drawObj to one AG number. This replaces my rejected term "placement".
- **AG channel**: the code's storage of the AG assignment, one slot per drawObj, holding an integer 1-4 or UNDECIDED.
- **"drawObj id"**: the per-drawObj identifier 1..N. The code's own identifiers use a different word for these ids; the user wants that word used only as shorthand for DrawObjs/SmartDrawObjs, so this document says "drawObj id". [code: `SmartPicRMatrixFacts` keys the per-drawObj facts by the ids of `SmartPic.smartDrawObjs()` and reads each `SmartDrawObj`'s `ShapeColorPrefs` (`SmartPicRMatrixFacts.java:46-76`).]

### 2.3 Engine vocabulary (from the code)

| Term | Meaning |
|---|---|
| **Facts** (`RMatrixFacts`) | Read-only authored per-drawObj data: `defaultAG`, `agPref`, `valueTarget`. Never modified by stratgs. |
| **Spec-time data** (shorthand; see note below) | Values bound into `StratgSpec` params by the cook, before `ColorChangeEngine.run` starts for that row. Static, serializable. |
| **Run-time data** | Values created while one variation runs. |
| **Decided layer** | The per-drawObj slots stratgs write: AG, HUE, OSTDOT. Empty = `UNDECIDED`. |
| **Channel** | One kind of decided slot. Exactly three exist: `AG`, `HUE`, `OSTDOT`. |
| **Override layer** | The `frozen` flag plus the reference palette it reads (today the bootstrap base). Deliberately not a channel. |
| **Decided vs effective** | Decided is what this row's stratgs wrote. Effective is the reference value when the drawObj is frozen (the bootstrap base today; the Template palette for palette-based FrozenShapes species), otherwise the decided one. |
| **`RunState`** | The narrow interface stratgs write through. Implemented by the live `VariationRunState`, by scratches, and by the `RecordingRunState` decorator. |
| **`Proposal`** | An immutable partial map (channel, drawObj id) -> value, returned by a nested run. |
| **Pool** | 920's word for one `Proposal` used as a whole-roster AG assignment. A pool is NOT an anchorPattern. |
| **`Seed`** | The set of channels copied into a scratch before a nested run. |
| **Scratch** | A throwaway run state for a nested run. |
| **`PureCore`** | Optional fast-path interface: `compute(facts, params) -> Proposal`, no run state, no base, no runner. |
| **`Inputs`** | Run-level read-only inputs carried by the stratg context. Today only the bootstrap base. |

**Terminology note (Dec 1).** "Spec-time" is shorthand and ambiguous, because several classes are specs (`BroadCategorySpec`, `StratgSpec`, `PartialGoalSpec`, `ArtisticGoalSpec`, and the planned `VariationCycleSpec`). In this document it means exactly: *a value bound into a `StratgSpec` at cook time, before the row runs*. The three moments are dialog time (the user's choices become a `BroadCategorySpec`), cook time (the cook builds the 12 `ArtisticGoalSpec`s and binds values into their `StratgSpec`s) and row run time (`ColorChangeEngine.run`, with `StratgContext` and `RunState`). Sections 15 onward use these exact phrases.

### 2.4 Palette vocabulary - agreed

- **bootstrap base**: the code's `base`, the `VariationResult` of the bootstrap run (row 1). Used by the anchorPattern-based FrozenShapes species (today's). Absent during row 1 itself. Palette-based FrozenShapes species have no bootstrap base.
- **Template palette**: the exact palette of the saved Template instance that is the basis for the 12 variations. It is the same for all 12 rows of a cycle. **It is NOT the same as the bootstrap base.** (The word "base" in the code already means the bootstrap result; that is why the two terms are distinguished.)

### 2.5 The forms an anchorPattern takes in the pipeline

| Form | Where | Lifetime |
|---|---|---|
| **Stored** | The `AGHuePatterns` catalog, as an `AGHuePattern` | Whole session |
| **Referenced** | A name string in 555's `AGHUE_PATTERN` param | As long as the spec |
| **Resolved** | A local variable inside `AssignAnchorHuesStratg.execute` | One method call |
| **Synthesized** | A concrete row AGHuePattern derived from an input AGHuePattern, by the cook (spec-time) or by a 930-family stratg (run-time) | Spec-time: as long as the spec. Run-time: one row's run |
| **Dissolved** | Per-drawObj HUE writes | The run |
| **Implicit** | Reconstruction by polling per-drawObj AG and hue values | Not an object; an analysis result |

The spec also stays on `VariationResult` as provenance, so the anchorPattern's **name** outlives the run. That is a durable reference, not an encapsulated object in flow. [code: `VariationResult` holds the `ArtisticGoalSpec`.]

### 2.6 Species types, scopes and AGHuePattern roles - agreed (user clarifications, Nov 30)

**Two AGHuePattern roles in an AGPattern species**

- **input AGHuePattern**: the AGHuePattern the cook receives.
- **row AGHuePattern**: the concrete AGHuePattern in one row's recipe, used as the basis for that row's 555 spec. It is NOT necessarily identical to the input AGHuePattern. The row's recipe approach may alter the input or leave it unchanged.
- **User's illustration** for AGPatternCookComplemVariety, input AnchorHueSet (0, 18, 15, 21):

| Row | Row AnchorHueSet | Relation to the input |
|---|---|---|
| 1 | (0, 18, 15, 21) | unchanged |
| 2 | (0, 18, 17, 19) | AG3 and AG4 hueNums altered |
| 3 | (0, 18, 21, 21) | AG3 altered |
| 4 | (0, 18, 15, 15) | AG4 altered |
| 5 | (0, 18, 15, 21) | unchanged (the same as row 1) |

  In these five rows AG1 and AG2 happen to stay the same. Whether other rows alter them has not been stated. Duplicate hueNums within a row AGHuePattern (rows 3 and 4) are allowed.

**Scope terms**

- **per-drawObj**: one value per drawObj id (the channels, the facts, the Template palette).
- **row-scoped**: one object per row (one run of one `ArtisticGoalSpec`). Section 8 and earlier text call the same thing "run-scoped" (for example "run-scoped slot"), because one row is one run.
- **cycle-scoped**: one object shared by all 12 rows.

**Species types known so far**

| Species or type | Frozen set | anchorPattern use | Bootstrap row/base | Template palette |
|---|---|---|---|---|
| anchorPattern-based FrozenShapes (today's) | yes | ONE anchorPattern shared by all 12 rows | yes | no |
| palette-based FrozenShapes (e.g. FrozenShapesCookFineTuneKeepEV) | yes; a frozen drawObj keeps exactly its Template palette color | none | no | yes |
| AGPattern species (e.g. AGPatternCookComplemVariety) | not stated | a row AGHuePattern per row, derived from the input AGHuePattern | not stated | not stated |
| FineTuneCookKeepEV | no | none | no | yes |
| HopskotchPalettesCook | no | none | no | yes (two) |

Family membership predicts neither anchorPattern use nor the presence of a bootstrap row. "Not stated" cells are not assumed.

**Numbering note (unresolved):** this document earlier described hues as numbered 1-36. The user's example uses the hueNum 0. Whether the numbering is 0-35, or 1-36 with 36 equal to 0, has not been confirmed. **[Update Dec 2, night: answered for the AG1 hueNum param by D4 in Section 17.7. User-facing hue numbers are 1-36 everywhere a hue crosses a boundary; only `AGAbstractPattern`'s own offsets are code-facing 0-35. Examples in this document that show a hue 0 are code-facing illustrations.]**

---

## 3. The essential flow and the three channels

### 3.1 What is correct

For the anchorPattern-based species (anchorPattern-based FrozenShapes, AGPattern), the essential flow of each of the 12 palette-variations is anchorPattern -> hueNum -> ostDot, realized as three channel writes against `RunState`. The three channels map onto the successive phases of the ArtisticGoal. Palette-based species (Section 10) do not follow this flow: they use no anchorPattern and may never write the AG channel.

### 3.2 Two corrections to the statement of the flow [code]

1. **The seam is the `RunState` interface.** `VariationRunState` is the live implementation. Scratches and `RecordingRunState` implement the same interface, and stratgs depend on the interface (`RunState.java:12-13`).
2. **The first channel holds AG numbers, not the anchorPattern.** An AG number is an index into an anchorPattern. The anchorPattern itself has **no channel**. In today's code it arrives as a name in 555's params.

So the channels are **AG -> HUE -> OSTDOT**, and the anchorPattern is a side input to the AG -> HUE step. The missing slot for that side input is the open question of this document.

The OVERRIDE phase (freeze) writes the `frozen` flag, which is deliberately not a channel (`Channel.java:8-9`).

### 3.3 Phase mapping [code]

`PartialGoalType`: PG2 = AG phase, PG3 = HUE, PG4 = COLOR, PG1A = OVERRIDE. Phase confinement is enforced when a stratg is added to a partial goal (`PartialGoalSpec.java:55-66`).

### 3.4 The mathematical view [inferred, agreed as explanatory]

Let D = {1..N} be the drawObj ids.

- **AG assignment** is a partial function A: D -> {1,2,3,4}. An empty slot (`UNDECIDED`) means A is undefined at that id.
- **anchorPattern** (`AGHuePattern`) is a total function P: {1,2,3,4} -> {1..36}. It is not injective, because duplicate hueNums are allowed.
- **555** computes the composition hue(d) = P(A(d)) wherever A(d) is defined.

The AG number is a symbolic indirection: A partitions D into at most four classes, and P assigns a hueNum to each class. A and P can vary independently:

- The current FrozenShapes cook (the anchorPattern-based type) varies A across rows (921/920 with different levels) and binds the **same** anchorPattern in every row. That sharing is a rule for the type, not an accident (2.6).
- The AGPattern species vary P across rows [design intent]: each row has its own row AGHuePattern, derived by the cook's recipe from the input AGHuePattern. A row's P may equal the input or differ from it (2.6).

**Granularity difference:**

| | Domain size | Scope |
|---|---|---|
| A (AG channel) | N entries | per-drawObj, one slot each |
| P (anchorPattern) | exactly 4 entries | one object per row (AGPattern) or per cycle (anchorPattern-based FrozenShapes) |

The engine's data-carrying machinery is built for the first kind. This is the root of the open question.

---

## 4. The existing code: 920, 921, 555 and the engine [code]

### 4.1 The engine run

`ColorChangeEngine.run` flattens every `StratgSpec` of all partial goals, refuses any that is not fully specified, sorts by `StratgType` id **descending**, and for each calls `StratgResolver.resolve(type).execute(ctx, spec)` (`ColorChangeEngine.java:57-72`).

- `StratgResolver` is an `EnumMap<StratgType, Stratg>`. An unregistered type throws `IllegalArgumentException` at run time (`StratgResolver.java:33-38`).
- Partial-goal list order is authoring/provenance order only.

### 4.2 Stratg 921

- `AssignAGsStratg` is `PureCore`-eligible: `compute(facts, params)` returns a `Proposal`.
- It reads only facts (`defaultAG`, `agPref`) and the `CONTROL_LEVEL` param, and assigns each drawObj an AG number 1-4.
- It reads no hues and no anchorPattern.

### 4.3 Stratg 920 (hopskotch AG alternation)

```
Proposal firstPool  = ctx.nested().run(innerSpec(firstLevel));
Proposal secondPool = ctx.nested().run(innerSpec(secondLevel));
state.apply(firstPool,  oddIds,  EnumSet.of(Channel.AG), Coverage.REQUIRE_FULL);
state.apply(secondPool, evenIds, EnumSet.of(Channel.AG), Coverage.REQUIRE_FULL);
```
(`AlternateAGPoolsStratg.java:36-58`; odd/even is by drawObj id parity.)

Data flow of 920:

1. Two params (`FIRST_PREF_LEVEL`, `SECOND_PREF_LEVEL`) are spec-time data.
2. 920 **builds two new `StratgSpec`s at run time** for 921. These are not taken from the row. This is a precedent for run-time-created specs.
3. `ctx.nested().run(spec)` returns an immutable `Proposal`. Because 921 is `PureCore`, no scratch is built.
4. Each pool is a whole-roster AG assignment.
5. 920 writes pool 1 to odd drawObj ids and pool 2 to even ones via `apply`, restricted to the AG channel with `REQUIRE_FULL`.
6. `apply` calls `setAG` per drawObj.

**What remains afterward:** per-drawObj integers in the AG slots. The two `Proposal`s are garbage once `execute` returns. 920 does nothing with hues.

**Worked example (illustrative values):** six drawObjs; roster A = {1:2, 2:1, 3:2, 4:1, 5:3, 6:3}, roster B = {1:4, 2:4, 3:1, 4:2, 5:2, 6:1}. 920 takes A for odd ids (1, 3, 5) and B for even ids (2, 4, 6). The final AG channel is {1:2, 2:4, 3:2, 4:2, 5:3, 6:1}.

### 4.4 Stratg 555

```
AnchorHueSet hueSet = AGHuePatterns.get(params.getStringParam(StratgParam.AGHUE_PATTERN)).getAnchorHueSet();
for (int d : state.<all drawObj ids>) {
    Optional<Integer> ag = state.ag(d);
    if (ag.isPresent()) state.setHue(d, hueSet.anchorHueForAG(ag.get()));
}
```
(`AssignAnchorHuesStratg.java:33-43`.)

- The anchorPattern arrives **by name** from the `AGHUE_PATTERN` param, is resolved to an `AnchorHueSet` locally, and dissolves into per-drawObj HUE writes.
- drawObjs with no AG are skipped.
- Worked example (illustrative): anchorPattern 09-27-25-29 (AG1=09, AG2=27, AG3=25, AG4=29) with the AG channel above gives HUE {1:27, 2:29, 3:27, 4:27, 5:25, 6:09}.

### 4.5 Two data-passing styles in the engine

| Style | Mechanism | Example |
|---|---|---|
| **Blackboard** | Sibling stratgs in a row share mutable `RunState`, ordered by stratg id | 921 writes AG, 555 reads AG and writes HUE |
| **Call and return** | An outer stratg gets an immutable `Proposal` back from a nested stratg | 920 receives pools from 921 |

A third carrier is **spec params** (spec-time data bound by the cook).

---

## 5. How the anchorPattern exists in the pipeline today

### 5.1 Is the anchorPattern encapsulated "in effect"? [answer to the user's question]

After 920/921 finish, **no anchorPattern is in effect at all**. They deal with AG numbers, not hues. The anchorPattern becomes operative only at 555.

After 555 runs, the anchorPattern is not an object in the pipeline; it has dissolved into per-drawObj hues. Its existence at the data-flow level is **on and off, or episodic**: a stored instance, then a name string, then a local variable inside one `execute` call, then nothing. (The AG assignment behaves the same way: the only encapsulated AG assignments are the two `Proposal`s inside 920's `execute`.)

### 5.2 Why polling is not a reliable substitute

Recovering an anchorPattern by polling the per-drawObj AG and hue values has these limits:

- **It is lossy.** An AG -> hueNum entry is recoverable only for AGs that some drawObj actually uses.
- **Frozen drawObjs distort it.** `effectiveHue` returns the base's value for frozen drawObjs (`VariationRunState.java:109-121`), so polling effective hues in a FrozenShapes row can mix the base's hues with the current row's. Polling decided hues gives only this row's.
- **It is not unique.** Different anchorPatterns can yield identical hues on the AGs in use.
- **Spread breaks it.** With the future Spread mechanism, hue values near an AG's central hue no longer identify that central hue. Recovering an anchorPattern then becomes an analysis problem, not a lookup.
- **The implicit thing that always exists is a hue pattern**, the set of occupied hues, which polling `hue(drawObj id)` gives directly. The anchorPattern is not implicit in that way.

It is NOT a current design requirement that the anchorPatterns playing a part in a variation have an ongoing encapsulated existence at the data-flow level. The question was asked to understand the overall data flow.

### 5.3 The need

Whether an encapsulated form for run-time anchorPatterns is needed depends on the species type and on the scope of the anchorPattern (Section 10.9):

- anchorPattern-based FrozenShapes: one anchorPattern for the whole cycle.
- AGPattern species: one row AGHuePattern per row, derived from the input AGHuePattern.
- palette-based species: none.

In every example discussed so far, each anchorPattern is a function of spec-time data only. Whether any species needs one that depends on run-time facts (facts, decided values, the bootstrap base) is still open. If none does, the cook-time alternatives (F, F2) or a single stratg (E) are sufficient. If some do, a run-time carrier is needed.

---

## 6. Stratg 930 in the existing engine

### 6.1 Is it legal for a row to hold two stratgs of the same phase? [code]

**Yes.** No rule limits a cooked row to one stratg per phase.

- `PartialGoalSpec` holds an ordered list of 1..n `StratgSpec`s. The only constraint is that each spec's phase equals the partial goal's phase (`PartialGoalSpec.java:55-66`).
- `ArtisticGoalSpec` requires only a non-empty list of partial goals, with no limit on partial goals of the same type (`ArtisticGoalSpec.java:30-55`).
- The engine runs everything it flattens, sorted by id descending, with no uniqueness or per-phase check.
- 930 sorts before 921, so a row holding 930 and then 921 would build and run in that order.
- 920 already performs two AG assignments in one phase (via nested 921), so the model has a precedent for multiple AG-phase operations.

Not read (and so not ruled out): the tests, `BasicStratgContext`, `DefaultNestedRunner`. Nothing read suggests a hidden per-phase rule.

### 6.2 Legal does not mean it works [code]

- 930 can compute an `AGHuePattern`, but **it has nowhere to put it**: `RunState` has only the three per-drawObj setters plus `setFrozen`, and the stratg context offers facts, run state, inputs and the nested runner.
- Today's 921 does **not** consume an anchorPattern. It reads only facts and `CONTROL_LEVEL`. A 921 placed after 930 would run unchanged and ignore 930's product.
- The only stratg that uses an `AGHuePattern` is 555, and it takes the anchorPattern **by name** from its param. It runs after 930 (555 is a lower id), which is the right order, but it cannot take an anchorPattern from the run.

### 6.3 Carrier-only versus full 930 (revised Dec 1: dissolved by D1)

Earlier in the discussion I raised the risk that a "carrier-only" 930 (an input-vocabulary carrier with no executable) would put a type with no executable into `StratgType`. `StratgResolver` throws for any type without an executable, and the engine would fail if such a spec appeared in a cooked row. [code]

**[Corrected Dec 1]** Earlier text said the user's design intent was that 930 is a full, executable, registered stratg. The user withdrew that: the 930 role was undefined and a carrier-only stratg is not wanted. **D1 dissolves the concern differently:** the carrier of the dialog's input values is the `StratgSpec` of the new full stratg, which has an executable and a resolver entry (Section 15). No `StratgType` without an executable is needed. I had also said that `StratgType` is a registry of *runtime* stratgs; that was my characterization [inferred]. The enum's javadoc calls it "the slice-1 Stratg registry", and nothing in the code enforces that every constant is executable.

### 6.4 A new 5xx consumer rather than a retrofitted 555 [design intent]

Retrofitting 555 to accept an up-stream anchorPattern is NOT required. A new 5xx stratg that expects an `AGHuePattern` from up-stream is acceptable.

- **Pro:** 555 keeps its simple, named-lookup behavior. No mode switch inside one stratg.
- **Con:** two near-identical stratgs differ only in where the anchorPattern comes from, so a shared helper for "AG -> hueNum mapping" is worth considering.

### 6.5 A family of 930-like stratgs [design intent; SUPERSEDED by D1, Section 15]

AGPattern species create a synthesized row AGHuePattern for each row, and similar stratgs will exist inside the anchorPattern-based FrozenShapes type (where one anchorPattern is shared by all 12 rows). Palette-based FrozenShapes species use none. So any carrying mechanism must serve a family of producers, and must work at two scopes: row-scoped (AGPattern) and cycle-scoped (anchorPattern-based FrozenShapes).

---

## 7. Inventory of the engine's data-carrying machinery [code]

| Carrier | What it holds | Can a run-time anchorPattern ride it? |
|---|---|---|
| `StratgSpec` params | Spec-time typed values | Only as a **name**, fixed before the run |
| `RMatrixFacts` | Authored per-drawObj facts, read-only | No |
| `Inputs` | Run-level inputs; today only the bootstrap base; javadoc leaves "room for future run-time inputs" (`Inputs.java:7-13`); read-only | Read-only, set before the run |
| `RunState` decided layer | One slot per drawObj on each of three channels | No (4 entries, not one per drawObj) |
| `Proposal` | Entries keyed by (`Channel`, drawObj id) (`Proposal.java:108-113`) | No |
| `Seed` | A set of `Channel`s to copy into a scratch | No |
| `RecordingRunState` | Hard-codes three write methods that log into a `Proposal` (`RecordingRunState.java:116-132`) | Any new write path needs a policy here |
| `VariationResult` | Effective colors, decided AG/hue/ostDot maps, frozen set, the spec (`VariationResult.java:28-49`) | Records the anchorPattern only as a name inside the spec |

**Conclusion:** the machinery is built for per-drawObj data keyed by (channel, drawObj id). It is **not built for carrying a run-scoped single object such as an anchorPattern between stratgs at run time.** That is correct for the run-time hand-off path.

**This does NOT imply a large refactoring.** The alternatives in Section 8 range from small additions to a redesign. `Proposal`, `Seed`, `RecordingRunState` and `newScratch` need attention only if the chosen alternative lets a nested run read or write the anchorPattern.

---

## 8. Alternatives for carrying a run-time anchorPattern

None is chosen. "Consumer" means the new 5xx stratg. Every alternative also has to answer the same cross-cutting questions in Section 9.

### A. Run-scoped slot on `RunState` (blackboard)

Add something like `Optional<AGHuePattern> anchorPattern()` and `setAnchorPattern(...)`, separate from `Channel`.

**Touches:** `RunState`, `VariationRunState`, `RecordingRunState` (pass-through plus a policy), `newScratch` (copy or not).

**Pros**
- Fits the existing sibling-stratg model: 930 runs before the consumer, ordered by id.
- Small change. Existing stratgs are unaffected.
- A typed accessor keeps stratg code stable if a later move to alternative B is made.

**Cons**
- Widens an interface whose javadoc calls it the "narrow seam".
- Needs decisions:
  - what "empty" means to the consumer (error or skip),
  - whether a nested run may write it (flag writes are the precedent: they throw),
  - what a second writer does (last wins or error).
- Dependency stays implicit (ordering only).

### B. Typed keyed run-scoped store on the context

Generalize A into a small store such as `ctx.runScoped()`, so future run-level values (for example Spread settings) have a home.

**Pros**
- Covers more than the anchorPattern.
- Avoids repeating the A change for each new run-level value.

**Cons**
- `StratgContext`'s own javadoc warns about becoming a kitchen sink; it says run-time inputs are to be added "only deliberately".
- More design up front, with a risk of over-building for one value.

### C. Make `Inputs` writable

**Pros**
- `Inputs` already exists and its javadoc anticipates future run-time inputs.

**Cons**
- `Inputs` means "what the run received". Making it writable blurs that meaning.
- Not recommended. (A read-only, generalized `Inputs` for reference palettes is a different, favored change; see Section 10.)

### D. Return-value hand-off (call and return)

The consumer nests 930 and receives the anchorPattern directly.

**Pros**
- Explicit and private: no shared state.

**Cons**
- `NestedRunner.run` returns only a `Proposal` (`NestedRunner.java:29-36`), so this needs a second return type or a non-channel payload on `Proposal`.
- Does not match the described flow, in which 930 and its consumer are sibling stratgs in a row.

### E. A single stratg that creates and applies

One stratg creates the anchorPattern from its params and applies it to produce hues, keeping the anchorPattern local to the call. This is today's 555 extended.

**Pros**
- No hand-off, no engine change, and the anchorPattern is encapsulated for exactly the span in which it is used.
- Remains a full stratg.

**Cons**
- Conflicts with the direction that 930 is a separate stratg whose product other stratgs consume.
- Bundles creation with use, so a family of creators cannot be freely mixed with a family of consumers.
- If many species want the same creator, the creation logic must be shared or duplicated.

### F. Pre-compute in the cook and bind by name

The cook creates the synthetic anchorPattern, registers or encodes it under a name, and binds that name to 555 unchanged.

**Pros**
- No engine change.
- Reuses the existing named-lookup path (referenced -> resolved -> dissolved).
- The spec remains a complete record, including the name.

**Cons**
- Makes 930 a cook-time activity, not a runtime stratg, contrary to the stated design intent for 930.
- Works only if the anchorPattern depends solely on spec-time inputs. If a species ever needs an anchorPattern that depends on facts or on earlier decisions made during the run, this fails.
- Needs a way to make synthetic anchorPatterns resolvable by name (a registry entry or an encoded name). Today `AGHUE_PATTERN` is a name into the fixed `AGHuePatterns` catalog, resolved by `AGHuePatterns.get(...)` (`FrozenShapesCategory.java:147, 168`), so a synthesized instance has no name.

### F2. Pre-compute in the cook and bind by value (added in revision 2)

The cook synthesizes each row AGHuePattern (for an AGPattern species, from the input AGHuePattern and the row's recipe approach) and binds the concrete four hueNums into that row's consumer spec as a **value** (a new param kind), instead of as a catalog name. This matches the user's description of the AGPatternCookComplemVariety cook, which uses each row AGHuePattern "as the input or basis for that row's 555 spec". The open point is the mechanism: today's param is a name, not a value.

**Pros**
- No run-time carrier and no `RunState` change.
- The spec stays self-contained and serializable. The cook code already states the principle: "specs remain self-contained — these are bound values, not defaults" (`FrozenShapesCategory.java:146`).
- Exact provenance: the four hueNums are recorded in the spec.
- Works at both scopes: a different value per row (AGPattern) or the same value in all 12 rows (anchorPattern-based FrozenShapes).

**Cons**
- Needs a new param kind, its validation, and a consumer that takes the value (a new 5xx stratg, or 555 extended).
- The derivation logic lives in the cook (the species class), not in reusable stratgs. The spec records the result but not how it was derived, unless the recipe row is recorded separately.
- Cannot depend on run-time facts.
- Does not make 930 a runtime stratg.

### G. Carry the anchorPattern through the bootstrap base (added in revision 2)

Row 1 runs a 930-family stratg, the result is recorded in `VariationResult` (as already agreed), and rows 2-12 read it from `Inputs.base()`.

**Pros**
- Uses carriers that already exist.
- Guarantees that all 12 rows share one anchorPattern, by construction.
- Matches the agreed recording rule.

**Cons**
- Only for species that have a bootstrap row (anchorPattern-based FrozenShapes). Not for AGPattern species, which vary the anchorPattern by row, nor for palette-based species.
- Couples the anchorPattern to the bootstrap base's lifetime.
- Row 1 then differs from rows 2-12 in which stratgs it runs, and rows 2-12 depend on row 1 finishing.

### H. A cycle-scoped value in a generalized `Inputs` (added in revision 2)

A cycle-level step (the cook, or the driver before row 1) creates the anchorPattern once and places it in a role-keyed `Inputs` as a read-only input. Consumers read it.

**Pros**
- Enforces sharing across the 12 rows by construction.
- Read-only, which matches what `Inputs` means.
- Same mechanism family as the Template palette and the bootstrap base (Section 10), and needs no catalog name.

**Cons**
- Needs a cycle-level step, which is a new concept. If that step is the cook, this collapses into F2.
- Changes the engine entry point (the same change that Section 10.2 already motivates).
- Cycle-scoped only; it does not serve AGPattern species by itself.

### Summary table

| | Engine change | Fits sibling-stratg model | Keeps 930 a runtime stratg | Handles run-dependent anchorPatterns | Enforces one shared anchorPattern by construction |
|---|---|---|---|---|---|
| A. run-scoped slot | small | yes | yes | yes | no (convention) |
| B. keyed store | moderate | yes | yes | yes | no |
| C. writable `Inputs` | small | partly | yes | yes | no |
| D. return value | moderate | no | yes | yes | no |
| E. create-and-apply | none | n/a | partly | yes | no |
| F. cook pre-compute by name | none | n/a | no | no | yes |
| F2. cook pre-compute by value | small (new param kind) | n/a | no | no | yes |
| G. through bootstrap base | small | partly | row 1 only | partly (row 1 may use run data) | yes |
| H. cycle-scoped `Inputs` value | moderate | n/a | partly | partly | yes |

### Which alternatives fit which scope

| Need | Natural fits |
|---|---|
| row-scoped, derivable from spec-time data (AGPattern example) | F2, E, A |
| row-scoped, depends on run-time data | A, B, D |
| cycle-scoped (anchorPattern-based FrozenShapes) | F, F2, G, H |

---

## 9. Cross-cutting design questions

### 9.1 "Sibling stratgs communicating through the run state": implications

**Status: the user is not sure whether this is the model wanted for 930 and its consumers.**

The model: stratgs in a row do not call each other. The engine runs them in id order against one shared `RunState`. Each reads what earlier ones left behind. The current chain is 921/920 -> 555 -> 255.

If an anchorPattern were carried this way, the consequences are:

1. **Ordering is the only dependency declaration.** Nothing checks that a row containing the consumer also contains a 930-type stratg. The cook has to get it right.
2. **Missing input fails late and obscurely.** The convention is that a stratg skips drawObjs that lack inputs (`Stratg.java:17-18`). If the consumer skipped when no anchorPattern was present, the failure would appear only at `materialize`, as "no effective color" for some drawObj (`VariationRunState.java:193-197`), which does not name the cause. A consumer should throw explicitly.
3. **The slot is readable by every later stratg.** Flexible, but each new reader enlarges the contract and the coupling.
4. **Reproducibility is unaffected.** The spec stays the complete recipe because 930's inputs are in the spec. The anchorPattern is derived data. Its value should still be recorded in `VariationResult` (9.5).
5. **Nested runs and scratch states need a policy.** Flag writes are the precedent (`RecordingRunState.FLAG_WRITE_ERROR`, lines 31-33).
6. **The alternatives make flow explicit or move it earlier.** Call-and-return is private and explicit; E removes the hand-off; F hands over through the spec.

The question underneath is whether stratg-to-stratg data flow should be **implicit** (order plus shared state, as now) or **declared** (each stratg type states what it reads and writes).

### 9.2 Declared reads and writes (option)

Each `StratgType` could declare the channels and inputs it reads and writes. The cook or engine could then validate a row, for example "a consumer of an anchorPattern requires a provider", and "a stratg that reads the Template palette requires the cycle to supply it". This addresses points 1 and 2 above. It is an option for discussion, not a recommendation.

### 9.3 Frozen interaction

For a frozen drawObj the effective color comes from the reference palette: the bootstrap base (anchorPattern-based FrozenShapes) or the Template palette (palette-based FrozenShapes, where a frozen drawObj keeps exactly its Template palette color). In the anchorPattern-based type all 12 rows share one anchorPattern with the bootstrap, so frozen and unfrozen drawObjs stay consistent by rule. Whether AGPattern species have a frozen set has not been stated.

Frozen flags are set by 031, which has the lowest id (31) and therefore runs last, so earlier stratgs in a row cannot read them [code: `StratgType` ids, `ColorChangeEngine` sort]. Every earlier stratg decides all drawObjs, and the override is applied at materialization. The consumer should state whether it writes frozen drawObjs. Today's 555 writes decided hues for all drawObjs with an AG.

### 9.4 Granularity pressure test (excluded for now)

A future stratg could apply different anchorPatterns to different drawObjs (analogous to 920 alternating two AG assignments). A single run-scoped slot cannot express that. The user has decided this possibility should NOT influence the present analysis. It is recorded so that the choice does not silently foreclose it.

### 9.5 `VariationResult` provenance [agreed, with a condition]

`VariationResult` should record the anchorPattern in effect. In future pipelines no anchorPattern is used, and then the fact "none in effect" should be recorded instead. That requires three distinguishable states:

1. in effect: X,
2. none in effect,
3. not recorded.

`Optional.empty` alone would conflate 2 and 3. Today `VariationResult` has no field for any of them.

### 9.6 What a stratg does when its inputs are absent

Today stratgs skip drawObjs lacking inputs; completeness is enforced once at materialization, and only on effective ostDot per drawObj (`VariationRunState.java:192-201`). That tolerance is what lets species that never write the AG channel run at all (Section 10).

---

## 10. Other pipelines that bear on the design

### 10.1 FineTuneCookKeepEV (no anchorPattern)

- "EV" is equal value: specifically RGB luminance.
- Works **one drawObj at a time**, referring directly to the Template palette. For each of the 12 rows, a recipe either shifts the hueNum a small step, changes saturation, or both. Example: if saturation is below a threshold, shift the hueNum by one step and keep the same fillOrderNumber; if above, keep the hueNum and pick a different ostDot in that hue with approximately the same luminance.
- **No anchorPattern is ever used**, so every stratg is in the 5xx band or lower: probably a 5xx stratg that sets hues and certainly a 2xx stratg that sets colors.
- It is not in the FrozenShapes or AGPattern family.

**What it shows**

1. **Its data is entirely per-drawObj**: the Template palette's ostDot, the new hueNum, the new ostDot. The existing machinery (`Channel`, `Proposal`, `Seed`, even `PureCore`) fits it.
2. **The three-channel chain is not universal.** It never writes the AG channel, and its hue step reads the Template palette, not an anchorPattern. The engine already tolerates this (9.6); the AG and hue maps in `VariationResult` simply stay empty. That is the "none in effect" case.
3. **The Template palette is cycle-scoped, read-only reference data**: identical for all 12 rows [confirmed by the user]. `Inputs` is the existing home for read-only run-level data.

### 10.2 Template palette plus bootstrap base

A species may use both [confirmed by the user, and described as a very good approach for certain kinds of palette-variations].

| Reference input | Row 1 (bootstrap) | Rows 2-12 |
|---|---|---|
| Template palette | present | present |
| bootstrap base | absent | present |

- Four combinations are possible: neither, Template palette only, bootstrap base only, or both.
- `Inputs` today expresses only the bootstrap base (`Optional<VariationResult>`).
- The engine has two `execute` overloads, one without and one with the base. They do not scale to four combinations; a single entry point that takes an `Inputs` object is the natural direction.
- The two inputs differ in lifetime: the Template palette is cycle-wide; the bootstrap base is produced during the cycle.

### 10.3 HopskotchPalettesCook (two Template palettes from the same Template)

A species may use two saved Template palettes from the same Template [confirmed by the user, and described as a very good approach for certain kinds of palette-variations]. From the user's perspective it is another form of hopskotch, very different from stratg 920's.

| | FineTuneCookKeepEV | Template palette + bootstrap base | HopskotchPalettesCook |
|---|---|---|---|
| Reference inputs | 1 Template palette | Template palette + bootstrap base | 2 Template palettes |
| Origin | saved, user-authored | one saved, one produced in the cycle | both saved, user-authored |
| Lifetime | whole cycle | Template palette whole cycle; bootstrap base from row 2 | both whole cycle |
| What a row does | transforms one palette, drawObj by drawObj | transforms or freezes against two references | **selects** per drawObj between two palettes |
| Bootstrap row needed | no | yes | no |

Differences:

1. **Uniform lifetimes.** Both palettes exist before the cycle and do not change. All 12 rows are independent; row 1 has no special role.
2. **Selection, not transformation.** It chooses which palette supplies each drawObj's color. This mirrors 920, which chooses between two AG assignments by drawObj id parity. Possible scoping rules (odd/even ids, halves, and so on) are examples only; the user has not specified the 12 rules.
3. **No AG and no anchorPattern in effect.** Rows write OSTDOT directly, possibly HUE for provenance. Each row's hue pattern is just the occupied hues of the chosen colors.

Consequences:

- `Inputs` needs a **role-keyed set** of reference palettes (for example primary Template palette, secondary Template palette, bootstrap base), not fixed fields.
- A stratg's params must **name which palette it reads**. The dialog must let the user pick the second saved palette. That reference is a spec-time param naming an external saved object, like `AGHUE_PATTERN` naming a stored anchorPattern. The cook or driver resolves it into `Inputs` before the run, so no run-time creation is needed.
- The selection step may reuse existing machinery: a palette is a map from drawObj id to ostDot, so converting each to a `Proposal` on the OSTDOT channel is conceptually natural, and then two parity-scoped `apply` calls (as 920 makes with AG pools) do the selection. **[inferred]** The conversion does not exist, and `Proposal`'s javadoc describes entries "an inner Stratg actually wrote", a small semantic mismatch.

The user's view is that this pipeline does not change the design conclusions. It reinforces them.

### 10.4 The base-versus-Template-palette naming collision

The code's `base` is the bootstrap result. The Template palette is different. Terms agreed: "bootstrap base" and "Template palette".

### 10.5 `CycleKind` versus inputs

[Updated Dec 3: the two-value `CycleKind` described here was superseded by decision D5 in 17.8: three kinds, chosen per species.] `CycleKind` (INDEPENDENT or BOOTSTRAP_THEN_FREEZE, as named in the design docs and not verified in code) describes how rows run, not which reference inputs they receive. These are separate axes. FineTune is INDEPENDENT with a Template palette. A species using both a Template palette and a bootstrap base is BOOTSTRAP_THEN_FREEZE. A palette-based FrozenShapes species is INDEPENDENT yet every row carries a freeze, so "has a freeze" and "has a bootstrap row" are independent properties (10.8).

### 10.6 Where the Template palette lives: `RMatrixFacts` or `Inputs` [DECIDED Dec 2: `Inputs`, see D2, Section 16]

This is an open decision with a real consequence:

- `PureCore.compute(facts, params)` receives no run state, no base, no flags and no runner (`PureCore.java:9-13`).
- If the Template palette is in `RMatrixFacts`, a FineTune hue stratg can be `PureCore`-eligible and nestable.
- If it is in `Inputs`, it cannot be; it needs the context.
- Argument for facts: the Template's colors are properties of the drawObjs. Argument for `Inputs`: it is cycle-scoped reference data with the same lifetime as the bootstrap base.

### 10.7 A taxonomy of the data a pipeline touches

| | Per-drawObj | Row-scoped single object | Cycle-scoped single object |
|---|---|---|---|
| **External input, read-only** | facts; Template palette | none known | input AGHuePattern (to the cook) |
| **Produced for or by a stratg** | AG, HUE, OSTDOT channels | row AGHuePattern (AGPattern species): open | the shared anchorPattern (anchorPattern-based FrozenShapes): open |

Today's machinery covers the per-drawObj column and the bootstrap base. The open questions are the two single-object cells in the bottom row.

**Consequence for the design:** FineTune, the combined case, and HopskotchPalettesCook neither require nor argue against a run-scoped slot. They argue for a generalized, role-keyed `Inputs` for reference palettes. That is a separate refactoring, best designed alongside the anchorPattern hand-off (row-scoped or cycle-scoped) so the engine does not acquire two ad hoc extensions.

### 10.8 FrozenShapesCookFineTuneKeepEV (palette-based FrozenShapes) [design intent]

The pipeline is FineTuneCookKeepEV plus a set of frozen drawObjs handled as in other FrozenShapes species (stratg 031). There is **no bootstrap base** and **no anchorPattern**. It works one drawObj at a time from the Template palette, and a frozen drawObj keeps exactly its Template palette color [confirmed by the user]. All stratgs are in the 5xx band or lower.

Consequences:

1. **The override layer needs a configurable reference palette.** Today a frozen drawObj reads the bootstrap base. Here it must read the Template palette. "Frozen" therefore means "keep the reference color", where the reference is the bootstrap base or the Template palette depending on the species. This fits the role-keyed `Inputs` (10.3); the freeze step, or the species, must say which role it reads.
2. **No bootstrap row.** All 12 rows are independent and every row carries a freeze. Today `buildRow` gives rows 2-12 a freeze and row 1 none (`FrozenShapesCategory.java:207-215`).
3. **No anchorPattern is in effect**, so `VariationResult` records "none in effect" for the whole species (9.5).
4. **The cook differs.** Today `FrozenShapesCategory.cook` throws unless the spec binds an `AGHUE_PATTERN` (`FrozenShapesCategory.java:107-112`), and `BroadCategoryType.FROZEN_SHAPES` is a single constant. A palette-based species needs its own cook or a type axis within the family. How is not proposed here.

### 10.9 AGPatternCookComplemVariety (AGPattern species) [design intent]

The cook receives an input AGHuePattern and creates 12 recipes. Every row receives the same input AGHuePattern as input but can consume it differently. The cook synthesizes a concrete row AGHuePattern for each row according to that row's recipe approach, and uses it as the basis for that row's 555 spec. The cook's job is to work with the input AGHuePattern, not to use it unchanged in each row (illustration in 2.6).

What the example shows:

1. **Each row AGHuePattern is a function of the input AGHuePattern and the row's recipe approach.** Both are spec-time data, so in this example nothing run-time is needed to derive the row AGHuePattern.
2. **Two places could hold the derivation logic:** the cook (alternative F2, binding by value) or a 930-family stratg parameterized by the recipe (alternatives A or E). That is a real design choice and is open (open question 9).
3. **The scopes are layered.** The input AGHuePattern is cycle-scoped (it enters the cook once). Each row AGHuePattern is row-scoped.
4. **Rows may repeat.** Row 5 equals row 1 in the example, so no uniqueness of row AGHuePatterns is required [inferred from the example].
5. **Duplicate hueNums within a row AGHuePattern occur** (rows 3 and 4), consistent with anchorPatterns allowing duplicates.
6. **Assumption retired:** any assumption that every row uses the input AGHuePattern unchanged is incorrect.

Not stated: whether AGPattern species have a frozen set or a bootstrap row, and whether the input AGHuePattern is itself a stored (catalog) instance or a synthetic one.

---

## 11. Tentative assessment (mine, not decisions)

1. **The scope of the anchorPattern should drive the mechanism.**
   - Cycle-scoped (anchorPattern-based FrozenShapes): F, F2, G or H enforce "all 12 rows share one anchorPattern" by construction. A, D and E can only follow it by convention, and would break it if the producer used any randomness or row-specific input.
   - Row-scoped (AGPattern): F2, E or A, depending on whether the derivation needs run-time data.
2. **The cheapest sufficient answer may be at cook time.** In the two anchorPattern-using examples discussed, every anchorPattern is derivable from spec-time data. If that holds for every species, F2 is the smallest change and no run-time carrier is needed. The question to settle is whether any species needs a run-dependent anchorPattern. If not, A, B and D can be deferred.
3. **If 930 stays a runtime stratg and sibling stratgs communicate through run state, alternative A is the smallest runtime option.** Build it as a typed accessor so a later move to B does not change stratg code.
4. **Where the derivation logic should live is a design choice:** in the cook (F2) or in reusable, spec-visible stratgs (A, E). A stratg keeps the rule visible in the spec and reusable across species. The cook keeps the engine unchanged.
5. **Whatever is chosen, record the anchorPattern in effect, or an explicit "none", in `VariationResult`.** "None in effect" is a normal state for a whole species type (palette-based FrozenShapes, FineTuneCookKeepEV, HopskotchPalettesCook).
6. **Generalize `Inputs` into a role-keyed set of read-only reference palettes**, independent of the anchorPattern decision, and let the override layer name which reference palette it reads (10.8).
7. **Do not hard-wire the AG -> HUE -> OSTDOT chain as universal**, nor treat family membership as a predictor of anchorPattern use. The engine already tolerates species that skip the first two channels (9.6).
8. **Consider declared reads and writes** (9.2), including a declaration of whether a species uses an anchorPattern.

---

## 12. Open questions

1. Is "sibling stratgs communicating through the run state" the model wanted for 930 and its consumers? (the user is not sure; see 9.1) [Dec 1: moot for the AGHuePattern, because under D1 no AGHuePattern passes between stratgs. It still applies to the AG channel read by the new stratg.]
2. **[Answered Dec 1: no, for every species under consideration; see D1, Section 15.]** Does any species need an anchorPattern that depends on facts or on earlier run-time decisions? So far none does: the anchorPattern-based FrozenShapes and AGPattern examples are derivable from spec-time data. The answer decides whether cook-time alternatives (F, F2) or a single stratg (E) suffice.
3. Where should the Template palette live: `RMatrixFacts` or `Inputs`? (10.6) [Decided Dec 2: a role-keyed, read-only `Inputs` (D2, Section 16).]
4. Should stratg types declare their reads and writes? (9.2)
5. How should the dialog identify the second saved palette for HopskotchPalettesCook, and how is that reference resolved into `Inputs`? (10.3)
6. What should the new 5xx consumer be called and numbered, and should it share logic with 555? (6.4) [Dec 1: under D1 the new stratg is both creator and consumer; name, number and phase remain open, see 15.4.]
7. What exactly should `VariationResult` record to distinguish "in effect", "none in effect" and "not recorded"? (9.5)
8. What is the hueNum numbering: 0-35, or 1-36 with 36 equal to 0? (2.6)
9. Should the derivation of a row AGHuePattern from the input AGHuePattern live in the cook or in a 930-family stratg? (10.9) [Answered Dec 1 in part: the synthesis from the bound recipe values lives in the new stratg via a shared helper; the cook's per-row recipe decides which values it binds. See Section 15.]
10. Do AGPattern species have a frozen set or a bootstrap row? (10.9)
11. Is the input AGHuePattern a stored catalog instance, a synthetic one, or either? How does it reach the cook? (10.9)
12. How should the cook or spec identify a palette-based FrozenShapes species, given that `FrozenShapesCategory.cook` requires an `AGHUE_PATTERN` today? (10.8)
13. How is the reference palette for frozen drawObjs selected (a param of 031, or a species-level setting)? (10.8) [Decided Dec 2: a param of 031 (D3, Section 16).]

---

## 13. Related earlier discussion (background)

### 13.1 Two labels in `BroadCategorySpec` (`categoryType` and `variationGoalId`)

My earlier claim that the design has two sources of truth for one fact was **overstated**:

- Neither design doc describes a two-argument constructor; the example I used was my own invention.
- The docs say the catalog entry's family lands in `BroadCategorySpec.categoryType`, which reads as one-way. In that reading there is a single writer and the contradiction cannot arise from the dialog.
- The accurate claim is narrower: the docs list two fields without stating which is authoritative. A sentence stating the rule (family is copied from the goal at spec creation) would remove the ambiguity.
- The term "Quadratic goal" came from my shortening of the design doc's `FrozenShapesCookQuadraticVariety`.

### 13.2 Stratg 930 as carrier-only

Dissolved by D1 (6.3, Section 15). The earlier "resolved by the design intent that 930 is a full stratg" was withdrawn on Dec 1.

### 13.3 Assumptions of revision 1 that the user has corrected

1. **"FrozenShapes family means uses an anchorPattern" was wrong.** The family is defined only by having frozen drawObjs. Palette-based FrozenShapes species use no anchorPattern and have no bootstrap base (2.6, 10.8).
2. **"A FrozenShapes producer's anchorPattern may differ per row" was wrong for the anchorPattern-based type.** All 12 rows share one anchorPattern. My earlier remark that a row could reflect two anchorPatterns (the bootstrap's and its own) described a case the rule forbids.
3. **"Every row uses the input AGHuePattern unchanged" is incorrect for AGPattern species.** Each row has a row AGHuePattern that may or may not differ from the input (2.6, 10.9).
4. **"Frozen drawObjs read the bootstrap base" is true only for the anchorPattern-based type.** Palette-based species read the Template palette (10.8).
5. **The interpretation of `CycleKind` was incomplete.** Freeze and bootstrap are independent properties (10.5).
6. **The hue numbering "1-36" in revision 1 is unconfirmed** (2.6).

---

## 14. Evidence index

### 14.1 Code read in this discussion [code]

- `ColorChangeEngine.java`: run loop (lines 57-72)
- `StratgResolver.java`: resolve (33-38)
- `AlternateAGPoolsStratg.java` (920): 36-58
- `AssignAGsStratg.java` (921): 43-55
- `AssignAnchorHuesStratg.java` (555): 33-43
- `RunState.java`: seam interface, setters, `apply` (12-13, 48-51, 74-115)
- `Channel.java`: 8-15
- `Proposal.java`: 22-24, 108-113
- `Seed.java`, `NestedRunner.java` (29-36), `PureCore.java` (9-13)
- `RecordingRunState.java`: 31-33, 116-132
- `VariationRunState.java`: effective reads (109-121), `newScratch` (154-174), `materialize` (184-204)
- `VariationResult.java`: 28-49
- `Inputs.java`: 7-28
- `RMatrixFacts.java`, `StratgContext.java` (16-34), `Stratg.java` (17-18)
- `PartialGoalSpec.java`: 55-66; `ArtisticGoalSpec.java`: 30-55; `PartialGoalType.java`
- `StratgType.java` (ids, lines 18-42: 921, 920, 555, 255, 031)
- `FrozenShapesCategory.java` (`cook(BroadCategorySpec)` lines 77-122 requires one `AGHUE_PATTERN` and exactly one frozen-set binding; the bound values are uniform across rows; `buildRow` lines 183-218; row 1 carries no freeze)

### 14.2 Not read, so not ruled out

`DefaultNestedRunner`, `BasicStratgContext`, the tests, and any validation code outside the files listed above.

### 14.3 Design-doc sections cited in the discussion [doc, not re-verified here]

- Design doc: §3 (pipeline), §4 (execution contract, phase slots), §5.1/5.3/5.5 (declared-only binding, slot affinity), §6 (synthetic anchorPatterns bound as names), §8.2 (930 and its open role), §10 (catalog entry), §12 (open items).
- Feature doc: §2, §3, §4, §7, §8.

Re-check these section numbers against the current revision before relying on them.

---

## 15. Decision record D1 (Dec 1, 2026): the row's `StratgSpec` carries the recipe (alternative E with a shared helper)

### 15.1 The decision [design intent, Dec 1]

- **D1.** The `StratgSpec` of one new full stratg is the carrier of the recipe for the row AGHuePattern. The recipe is the AGAbstractPattern and the AG1 hueNum. The stratg synthesizes the row AGHuePattern from those two bound values, through a shared helper, and assigns hues from it. This is alternative **E** (Section 8) with the helper made explicit.
- The user considers it an advantage that the stratg's `StratgSpec` is the carrier.
- **Premise confirmed (P2):** for every species under consideration, the AGAbstractPattern and the AG1 hueNum are fixed by the user's dialog choices plus the cook's per-row recipe. Both are therefore values bound into a `StratgSpec` at cook time. Nothing used to synthesize the row AGHuePattern is available only during row run time.
- The thing earlier called "the 930 stratg" is not a separate producer stratg. Its two roles are now: (a) creating the row AGHuePattern, done inside the new stratg; (b) carrying the dialog's input values, done by that stratg's `StratgSpec`.

### 15.2 How the flow works under D1

1. **Dialog time.** The user selects a saved Template instance and a species. The species dialog collects the AGAbstractPattern and the AG1 hueNum. They become params of one `StratgSpec` of the new stratg type, inside a `PartialGoalSpec` of the `BroadCategorySpec`'s sparse template (the same mechanism by which `FrozenShapesCategory` extracts bound values from the `BroadCategorySpec` today: it loops partial goals and their `StratgSpec`s, keyed on `StratgType`) [inferred from the existing extraction code].
2. **Cook time.** The cook builds the 12 `ArtisticGoalSpec`s. In each row it creates the new stratg's `StratgSpec` and binds that row's recipe values: for an AGPattern species the values differ by row according to the row's recipe; for an anchorPattern-based FrozenShapes species the values are identical in all 12 rows.
3. **Row run time.** `ColorChangeEngine.run` sorts by stratg id descending. 921/920 (the AG-assignment stratgs) run first. The new stratg (5xx) then runs, reads the decided AG number of each drawObj id from `RunState`, synthesizes the row AGHuePattern from its own bound params through the shared helper (a pure function of those two values; it needs no `StratgContext`), and writes each drawObj id's hue to the HUE channel. 255 follows and writes ostDots.

The synthetic row AGHuePattern exists only as a local value inside one `execute` call, like the resolved anchorPattern in today's 555 (Section 2.5, "Resolved").

### 15.3 Implications and consequences

**Alternatives**

- **A-D (run-time carriers) are not needed** for the species under consideration. `RunState`, `Proposal`, `Seed`, `RecordingRunState`, `Inputs`, `StratgContext` and `NestedRunner` need no change for this decision.
- **F, F2, G and H are not chosen.** They stay recorded in Section 8 as considered alternatives.
- **Nested-stratg rules are not needed** for this decision: nothing nests. The open questions about nested rules (what a nested run may return, depth, whether inner specs must be visible in the row) apply only if a future design nests something.
- **Section 6.5's "family of 930-like producers" is not needed.** One new stratg serves both the AGPattern species and the anchorPattern-based FrozenShapes type; they differ only in what the cook binds.

**Stratg contract**

- The new stratg is a full stratg under the working definition proposed on Dec 1: it has a `StratgType` entry, a registered `StratgResolver` executable, is deterministic in (facts, incoming `RunState`, `Inputs`, its `StratgSpec`), and its only effects are decisions written through `RunState` (here, the HUE channel). The definition is a proposal; the user's agreement is not yet recorded.
- **No `StratgType` without an executable is needed.** The "carrier-only" problem of Section 6.3 does not arise.
- **Declared params.** The new `StratgType` must declare the AGAbstractPattern and the AG1 hueNum as params, because a bound param that the `StratgType` does not declare fails fast (`StratgSpec` checks that each bound param is declared by its `StratgType`) [code: `StratgSpec.java`]. The ParamKind for the AGAbstractPattern is open (15.4).
- **Phase.** The new stratg writes the HUE channel, so its phase is HUE (PG3, the 5xx band) [inferred; to be confirmed]. The design docs had placed the input vocabulary on a 930 stratg in the AG phase (PG2) by "slot affinity". Under D1 the slot-affinity rule points to the stratg that applies the values, so the input vocabulary moves to the HUE phase [inferred; the design docs should be revised accordingly when they are next updated].
- **Ordering.** The new stratg runs after the AG-assignment stratgs because its id is lower. Like 555, it skips a drawObj id with no decided AG (Section 9.6). The question of whether it should instead throw when a row has no decided AG at all (Section 9.1, point 2) remains open.

**Existing code**

- **555 is unchanged** and keeps its named-lookup behavior for stored AGHuePatterns.
- **Shared helper.** Two pieces of logic are candidates for sharing between 555 and the new stratg: the AG-to-hueNum mapping (`AnchorHueSet.anchorHueForAG`) and the synthesis (AGAbstractPattern + AG1 hueNum -> row AGHuePattern). The synthesis helper is a pure function with no `StratgContext` argument. Its location and name are open.
- **No catalog pollution.** The synthesized row AGHuePattern is never resolved by name, so it need not be registered in `AGHuePatterns`, which has persisted user entries. The synthetic-name grammar in the design doc is no longer needed for resolution; whether a name is still wanted as a provenance label is open.

**Provenance and reproducibility**

- The row's `StratgSpec` records the recipe, so the row is reproducible from its `ArtisticGoalSpec`. The synthesized row AGHuePattern is derived data that the helper can recompute from the recorded recipe.
- **`VariationResult` and the anchorPattern in effect (Section 9.5) is still open.** The result already holds the `ArtisticGoalSpec`. Whoever records the anchorPattern in effect (the stratg, the driver, or `VariationResult` itself) must obtain it by calling the helper on the recorded recipe, or by being told by the cook. The three states "in effect", "none in effect" and "not recorded" are still required.

**Scope rules**

- **Cycle-scoped sharing is enforced by convention, not by construction.** In an anchorPattern-based FrozenShapes cycle the cook must bind identical recipe values in all 12 rows. A test (or a validation step that compares the 12 rows) could verify that. This is the cost of choosing E over F, F2, G or H.
- **Frozen drawObjs** behave as with 555 (Section 9.3): the new stratg writes decided hues for every drawObj id with an AG, and 031, running last, sets the freeze flags; the override is applied at materialization.

**Robustness**

- Because the synthesis runs inside `execute`, it has access to `StratgContext` should a later species need run-time data (facts, `Inputs`, decided values). The decision does not foreclose that. If it happened, the synthesis helper would stop being a pure function of the two bound values, and the row would no longer be reproducible from its `ArtisticGoalSpec` alone. That is a revisit trigger.

### 15.4 What D1 does NOT settle

The name and id of the new stratg; its `StratgType` param schema (including the ParamKind of the AGAbstractPattern); whether the cook's per-row recipe is expressed only by different bound values or by an extra per-row treatment param; where the shared helper lives; who records the anchorPattern in effect; whether the new stratg throws on a row with no decided AG; whether a synthetic name is kept as a label.

### 15.5 Suggested verification (not done)

- Unit tests for the synthesis helper: the same two inputs always give the same row AGHuePattern.
- A test that every `StratgType` constant has a `StratgResolver` entry. This enforces the "every full stratg is executable" rule, which the code does not currently enforce at the enum level.
- A test that the anchorPattern-based FrozenShapes cook binds identical recipe values in all 12 rows.

### 15.6 Pending

The user will next sketch the species that uses the AGAbstractPattern and the AG1 hueNum to create the anchorPattern it uses. The hue-number questions (Section 2.6 numbering note, Section 12 question 8) stay a separate discussion; nothing in this document or in the code was changed about hue numbers.

[Update Dec 2: the sketch has begun; see Section 16.]

---

## 16. Vocabulary, FrozenShapesCookTuneUp sketch so far, and decisions D2 and D3 (Dec 2, 2026)

### 16.1 Vocabulary adopted

- **Four moments** [agreed]: **dialog time** (the user's choices become a `BroadCategorySpec`), **cook time** (the cook builds the 12 `ArtisticGoalSpec`s and binds values into their `StratgSpec`s), **driver time** (`VariationDriver` sequences the rows and supplies per-row inputs between rows) and **row run time** (`ColorChangeEngine.run` executes one row's `StratgSpec`s in id order). The bare word "run-time" is no longer used.
- **Template palette** [agreed]: the exact palette of the saved Template instance the user selected, identical for all 12 rows. This applies to every species, including anchorPattern-based ones. **It is not assumed to equal the colors currently held by the `SmartPic`'s drawObjs**; in the normal workflow it often will, but that must not be assumed (user, Dec 2).
- **Template palette's hue pattern**: the hues the Template palette occupies; the input of the dialog-time analysis in FrozenShapesCookTuneUp.
- **Dialog AGHuePattern** [agreed]: the AGHuePattern the cook creates at cook time from the dialog's (AGAbstractPattern, AG1 hueNum) pair. It replaces the terms "base AGHuePattern" (user) and "input AGHuePattern" (earlier text), which collided with "bootstrap base".
- **Bootstrap base**: stays narrow: a row-1 result that later rows consume.
- **Congruity row** [agreed]: a row whose recipe aims for maximal congruity with the Template palette (row 1 in FrozenShapesCookTuneUp). It describes the recipe's goal, not an engine mechanism. It replaces the working terms "quasi-bootstrap base" and "approximation row".
- **Key AG**: the AG central hue used as the key when an AGHuePattern is created from (AGAbstractPattern, AG1 hueNum). The stored pair always means key = AG1. Re-keying (for example `AGHuePatternMutateByKey(startAGHuePattern, newKeyAGNum)`) does not exist, is not under development and is out of scope.

### 16.2 FrozenShapesCookTuneUp, as sketched so far [design intent]

- It is in the FrozenShapes family and is **anchorPattern-based**.
- At dialog time a flow of new analysis classes analyzes the Template palette's hue pattern and produces the (AGAbstractPattern, AG1 hueNum) pair. The analysis is out of scope here. The cook creates the dialog AGHuePattern from the pair.
- **All 12 rows use the dialog AGHuePattern unchanged.**
- **Frozen drawObjs keep the Template palette's color in all rows, including the congruity row** (unconditional).
- **Row 1 is the congruity row.** It tries to produce a very close, not identical, approximation of the Template palette. Exact identity would need classes not yet implemented, starting with the Spread/spreadLocation mechanism.
- **Rows 2-12 do not need row 1's result at all**, at driver time or row run time. So there is no bootstrap base, and the rows are independent of each other.
- Rows 2-12 use a range of recipe approaches, still under development; for the initial version possibly the range already implemented for FrozenShapes. The main differences from today's FrozenShapes: frozen drawObjs keep Template palette colors, and the dialog AGHuePattern is calculated from the Template palette.
- Rows do not read the Template palette in their recipes. They need it only for the frozen drawObjs (the user's first answer, changed on Dec 2 after the frozen requirement was noticed).
- Future species will have rows that read the Template palette for color comparisons and similar uses.
- It is assumed that the AG of a frozen drawObj is undefined and that no stratg of this species reads the hue or AG of a frozen drawObj. This is worth substantial later discussion, and the user's assumption is not verified in code.

### 16.3 Decision D2 (Dec 2): the Template palette is supplied through a role-keyed, read-only `Inputs`

The user accepted my recommendation. It consists of:

1. **Role-keyed, read-only references in `Inputs`.** The roles include the Template palette and, for species that have one, the bootstrap base. The driver (or its caller) fills `Inputs` before row 1. `Inputs` today exposes only `Optional<VariationResult> base()` [code].
2. **One engine entry point that takes an `Inputs` object**, replacing the two `ColorChangeEngine.execute` overloads [code].
3. **A small read-only interface for reference colorings.** `VariationResult` already has `ostDot`, `ag` and `hue` by drawObj id [code], so it fits. A Template-palette adapter would implement it as well.
4. **`VariationRunState` is constructed from "reference given", not "base given".** Today it has only `noBase(n)` and `withBase(n, base)`, and a frozen read throws under `noBase` [code]. A frozen read in the congruity row becomes legal because the Template palette exists before row 1.
5. **The driver's validation becomes per cycle kind.** Today row 1 must carry no `FREEZE_SHAPES` and every later row must carry one [code]. For independent freeze cycles like this species, every row, including the congruity row, carries a freeze. **[Decided Dec 3, D5, Section 17.8:] `CycleKind` is a standalone enum that carries its own contract data; the species' cook chooses the kind; the driver verifies it.**
6. **`FrozenShapesCategory.buildRow` changes for this species**: row 1 gets a freeze.

Rejected alternatives: **(b)** 031 carries the colors by value (duplicated in 12 specs, no help for future stratgs that read the palette); **(c)** the Template palette passed as `Inputs.base` (overloads `base`, and blocks species that need both a Template palette and a bootstrap base); **(d)** the Template palette in `RMatrixFacts` (couples the facts to a user-selected Template whose relation to the `SmartPic` is not certain).

Consequences:

- Nested runs inherit the same `Inputs` (`DefaultNestedRunner.boundTo(facts, state, inputs)`) [code].
- Stratgs that read the Template palette are not `PureCore`-eligible, because `PureCore` receives only facts and params.
- This answers open questions 3 (section 12) and the "Not decided" bullet in 1.2.
- The generalization of `Inputs` is the one recommended in 11.6 and 10.7, and it also serves HopskotchPalettesCook (two Template palettes) and the combination of a Template palette with a bootstrap base.
- `materialize` throws if a frozen shape's reference has no ostDot [code], which is a useful check for a missing Template palette entry.

### 16.4 Decision D3 (Dec 2): the freeze reference role is a param of stratg 031

031's `StratgSpec` names the role of the reference that the freeze reads (for FrozenShapesCookTuneUp, the Template palette; for today's anchorPattern-based FrozenShapes, the bootstrap base). Consequences:

- The row's spec records which reference its freeze uses, so the row stays reproducible from its `ArtisticGoalSpec`.
- The driver can check that the named role is supplied before the row runs.
- 031's `StratgType` must declare the new param, and existing cooks must bind it. The param's name and kind are not yet defined.
- This answers open question 13.

### 16.5 Implications for the earlier decision D1 [inferred]

For FrozenShapesCookTuneUp every row binds the same (AGAbstractPattern, AG1 hueNum) pair, so the per-row variation approaches A-D that were discussed for the "D1 cook" question collapse for this species. The cook creating the dialog AGHuePattern is then optional (validation or preview). The user has deferred the "D1 cook" decision until after the sketch is complete.

### 16.6 Not decided and deferred

- The remaining parts of the sketch: the recipes of rows 1-12, the frozen set, what the `BroadCategorySpec` stores, whether the user sees or edits the analysis result.
- The AG of a frozen drawObj (assumed undefined): later discussion.
- ~~Owner of `CycleKind`~~ **[Decided Dec 3, D5, Section 17.8]**; still open: the name and kind of the 031 role param, and the interface name for reference colorings.
- The mechanism for passing a cook-time object (deferred).
- The "D1 cook" decision: whether and how the cook calls the synthesis helper (see 15.3), deferred until after the sketch.
- All hue-number details (the hue-number discussion is still separate).

[Update Dec 2, evening: the rest of the sketch is in Section 17.]

---

## 17. FrozenShapesCookTuneUp: the complete sketch, observations and open questions (Dec 2, 2026, evening)

Evidence labels as in 1.3. Everything in 17.1 and 17.2 is [design intent] (the user's sketch). Section 17.3 onward is my [inferred] reading unless marked [code].

### 17.1 The logical sequence

**Step 1: before the species dialog (existing code plus one assumed new menu item).**

- The user has a `SmartPic`, created through the "Create SmartPic" menu item (Templates menu, `ApplicFrame`) and `CreateSmartPicFrame`. It was built from a saved Template instance and a saved RelationMatrix instance.
- **Assumed new menu item** in the "3)SmartPic" menu of `CreateSmartPicFrame` (package `com.csurf.variationmodule.view`): "Choose VariationGoal for 12 variations". It opens the new window for choosing a VariationGoal species. This menu item does not exist yet.

**Step 2: species chosen; Template chosen (dialog time).**

- The user chooses FrozenShapesCookTuneUp. Its dialog lets the user choose a saved Template instance that properly matches the `SmartPic`: the same "type" and the same number of shapes. (What "type" means is out of scope; the user says it is not complex.)
- The selected Template supplies the **Template palette**.
- **Tailored RMatrix (optional, out of scope in detail).** If the Template's huePattern consists of just 4 hues (not always true), the app can automatically generate a "tailored RMatrix": a RelationMatrix with very good congruity potential for that Template. The code for this is in the flow of the "Create RMatrix from Template" menu item (Templates menu, `ApplicFrame`). The user can name and save it and use it as the RelationMatrix of the `SmartPic`.
- In all cases some RelationMatrix is in effect for the `SmartPic`, tailored or not. **The logical sequence of the species is the same in all cases**; a tailored RMatrix only gives better congruity potential.

**Step 3: FrozenSet, color direction, analysis (still dialog time).**

- The best-fit AGHuePattern does not exist yet. The user must first select the **FrozenSet** of SmartDrawObjs and answer a small set of simple questions about "color direction". One question, presented as mutually exclusive radio buttons: *"Do you want analogous, complementary or triadic hues for the UNFROZEN remainder of shapes?"* The user then confirms, and the analysis flow is triggered.
- Three new classes are involved (still in development):
  - **`AnchorPatternLevel`**: represents the concept of AnchorPatternLevel discussed earlier. It records the radio-button choice and holds knowledge and responsibilities in this part of the anchorPattern domain. It will probably know AGHuePattern instances as archetypes for the different anchorPattern levels. It is an input to the analyzer.
  - **`HuePattern`**: represents the huePattern of **any** set of SmartDrawObjs, not only the whole roster. Examples: the frozen set, or the unfrozen remainder (the roster minus the frozen set). There will probably be three instances as analyzer input.
  - **`HuepatternAnalyzer`**: probably a stateless service class. It analyzes certain relationships between the HuePattern of the frozen set and the HuePattern of the remainder, using the `AnchorPatternLevel`.
- **The end result** is that the analyzer decides the anchorPattern that is the "best fit" for the huePattern of the Template palette, given the user's frozen set, the Template palette and the user's desired color direction. A **"best-fit" AGHuePattern** is delivered. The existing `AGHuePattern` class will probably also gain some domain intelligence.
- **The delivery of the best-fit AGHuePattern marks the end of dialog time.**
- Interactions and inner methods of the three classes are out of scope for the architecture discussion.
- **Open, per the user:** how the RelationMatrix in effect may be used by `HuepatternAnalyzer`; and the assumption that the AG of a frozen drawObj is undefined.

**Step 4: cook time onward.**

- The cook uses the best-fit AGHuePattern row by row, as already recorded in Section 16.2 (all 12 rows use the dialog AGHuePattern unchanged; frozen drawObjs keep Template palette colors in all rows; row 1 is the congruity row; rows are independent).
- **Basic design direction:** the best-fit AGHuePattern is applied **only to the unfrozen shapes**. If the AG of each frozen shape is undefined, that is irrelevant because the pattern does not operate on the frozen shapes.
- This **departs from the established pattern**, in which the AGHuePattern operates on the frozen shapes too. The best approach is not determined. It may involve meaningless AG assignments for the frozen shapes, which would not be a new approach. The user says the discussion is out of scope and not complex.

### 17.2 What the user states is settled

- **Row run time is completely settled for this species.** The pair is fixed at dialog time. Who produced it (analysis rather than typing) does not matter for D1; only when it is fixed matters. There is no danger of complications at row run time.
- The analysis does not need to be discussed in depth. Its end result is that a best-fit AGHuePattern is delivered by the flow the dialog triggers.

### 17.3 Observations on how the sketch meets the architecture [inferred]

- **(a) Analyzer output versus the stored pair.** The analyzer delivers an AGHuePattern, while D1 binds a (AGAbstractPattern, AG1 hueNum) pair. Either the result is decomposed at key AG1 into the pair (the user says every row AGHuePattern in the sketch can be expressed as a pair), or the analyzer returns the pair directly. I suggested two names: **best-fit AGHuePattern** (the analyzer's output at dialog time) and **dialog AGHuePattern** (the cook's instance, created from the pair). The two must be equal; a round-trip test (`synthesize(decompose(p)) == p`) would check that. The user has not yet adopted the name "best-fit AGHuePattern" formally.
- **(b) Freeze-last ordering versus "AG only on unfrozen shapes".** The engine runs the stratgs in descending id order: 921/920, then 555, then 255, and 031 last [code: `ColorChangeEngine`]. The stratgs that assign AGs therefore cannot read freeze flags, because 031 sets them last. Assigning AGs only to unfrozen shapes needs either the frozen set bound into those stratgs at cook time, or today's behavior (assign AGs to all shapes and let the freeze override the frozen shapes' colors at materialization). The question is out of scope for now.
- **(c) The frozen set is used twice.** It is an analyzer input and 031's param. It should have a single source in the `BroadCategorySpec`. If the user changes the frozen set, the color direction or the Template after the analysis, the delivered pattern is stale, so the dialog must invalidate it.
- **(d) The `BroadCategorySpec` must identify the Template.** The caller of the driver needs it to load the Template palette into `Inputs` (D2). Type and shape count should be validated when that `Inputs` entry is built.
- **(e) Family mental model.** Section 16 and earlier notes record "the user selects the frozen shapes, then chooses the VariationGoal". In this species the FrozenSet is selected **inside the species dialog**, after the Template.
- **(f) AG numbers carry meaning in the RelationMatrix.** The facts' `defaultAG` and `agPref` are authored per drawObj, so which hue becomes AG1-AG4 matters to what the RelationMatrix does. This is a plausible reason the analyzer may need the RelationMatrix.
- **(g) Naming.** `HuePattern` (new) and `AGHuePattern` (existing) differ only by a prefix. "hue pattern" means the hues a set of drawObjs occupies; the anchorPattern is the four central hues. `HuepatternAnalyzer` is capitalized differently from `HuePattern`.
- **(h) D1 stays untouched.** Every row binds the same pair, and the pair is fixed before the cook runs, so the earlier D1 analysis applies unchanged.

### 17.4 Questions still open (asked, not yet answered)

1. Does the analyzer deliver an AGHuePattern (so it is decomposed at key AG1) or the pair directly? (17.3a)
2. Is the FrozenSet selection part of each species' dialog, or part of the family step that precedes choosing the species? (17.3e)
3. Should the `BroadCategorySpec` record the color-direction choice (the `AnchorPatternLevel`) for provenance, or only the frozen set, the Template and the pair? (17.3c, 17.3d)
4. What recipe does the congruity row use? For example, does it use each drawObj's `defaultAG` from the facts with no variation?

### 17.5 Taxonomy entry

| Aspect | FrozenShapesCookTuneUp |
|---|---|
| Family | FrozenShapes (frozen drawObjs; 031 in every row) |
| anchorPattern use | anchorPattern-based; one dialog AGHuePattern shared by all 12 rows |
| Origin of the pair | Code, by dialog-time analysis of the Template palette's hue pattern; not typed by the user |
| Freeze reference | Template palette (named by a param of 031, D3) |
| Row 1 | Congruity row (not a bootstrap base) |
| Rows 2-12 | A range of recipe approaches (initially possibly the range already implemented for FrozenShapes) |
| Row dependency | Rows independent; no bootstrap base |
| `Inputs` | Template palette role (D2) |
| Dialog-time inputs | Template, FrozenSet, color direction |
| Applies the AGHuePattern to | The unfrozen shapes only (implementation approach undecided) |
| Dialog-time classes | `HuepatternAnalyzer`, `AnchorPatternLevel`, `HuePattern` (out of scope) |
| Recipe reads the Template palette | No; only the freeze needs it |

### 17.6 Out of scope here

The inner workings of `HuepatternAnalyzer`, `AnchorPatternLevel` and `HuePattern`; "tailored RMatrix" and congruity potential; the meaning of the Template "type"; the AG of frozen drawObjs; hue-number details; the mechanism for passing a cook-time object; the "D1 cook" decision.

### 17.7 Decision D4 and the AGAbstractPattern class (Dec 2, 2026, night)

**D4 [decided]: the AG1 hueNum param in a `StratgSpec` is user-facing 1-36.**

- Evidence in the code: `AnchorHueSet` accepts only 1-36 and rejects 0; `AGHuePatterns` validates "anchorHues entries must be 1..36"; `AGHuePatternDoc` documents its hues as 1..36; `HueNumGUI.getHueNumGUIInstance` takes a user-facing number; `RunState` stores hues as `HueNumGUI`. No existing `StratgParam` holds a hue, so these boundary types are the precedent.
- `FIRST_ANCHOR_HUE` (an `INT` param) is therefore user-facing 1-36. The earlier line in `112926_..._feature_architecture_prelim1.md` that listed it as "INT, code-facing 0-35" is corrected. The section 6 example in that document, which showed hue 0 in `(0,18,15,21)`, is also corrected (0 became 1), because `AnchorHueSet` rejects 0.
- Consequence: the stratg passes the param straight to `HueNumGUI.getHueNumGUIInstance(...)` and then calls `AGAbstractPattern.rotateTo`. No manual +1 is needed. The same int means different hues in the two conventions (code-facing n is user-facing n+1), so tests and examples must say which convention they use.
- Validation: `HueNumGUI`'s factory throws `ArrayIndexOutOfBoundsException` for 0 or 37, and `StratgSpec.bind(INT)` does no range check [code]. The proposal that the 594 executable checks 1-36 with a clear message is not yet confirmed.

**AGAbstractPattern [implemented].** New class `com.csurf.variationmodule.varyengine.model.AGAbstractPattern`, with a test `pkgVariationModule.AGAbstractPatternTest`.

- Immutable; four code-facing ints, each 0-35. This is a design decision (the class is not user-facing) and is noted in the class comment. The decision has not changed.
- The first int must be 0 (the pattern is always held in 12 o'clock orientation). The other three have only the 0-35 range check; duplicates are allowed; `(0,0,0,0)` is legal.
- `rotateTo(HueNumGUI firstAnchorHue)` returns an `AnchorHueSet`. All circular arithmetic uses `HueNumGUI.circularAddOrSubtract`.
- `toString` uses two digits per entry, for example `00-02-04-06`.
- The `ParamKind` is named `AG_ABSTRACT_PATTERN` (bound by value) [confirmed].

**Stratg 594 [implemented, Dec 2, 2026, night].** Confirmed: the `StratgParam` names `ABSTRACT_PATTERN` (kind `AG_ABSTRACT_PATTERN`) and `FIRST_ANCHOR_HUE` (an `INT`, user-facing 1-36), and the range check of `firstAnchorHue` inside the executable's `execute`.

- `StratgType.ASSIGN_SYNTHETIC_AG_HUES` (id 594, external id "594", phase HUE; both params required; no `CONTROL_LEVEL`).
- `StratgSpec.bind(StratgParam, AGAbstractPattern)` and `getAbstractPatternParam`.
- `SyntheticAGHuePatternAssigner` (package `varyengine.model.stratgs`), registered in `StratgResolver`. It rotates the pattern to `firstAnchorHue` through `HueNumGUI`, then sets each decided-AG shape's hue like 555; undecided AGs are skipped; frozen shapes are written too (031 overrides at materialization). It runs before 555, so a row binds 594 or 555, never both (a convention; not enforced in code).
- Test: `SyntheticAGHuePatternAssignerTest` (spec params, hue mapping, wraparound, equivalence with 555 for a named set, range check 1..36, wrong spec type).
- Still not decided or written: the cook that binds the pair, the dialog, and the analysis classes.

### 17.8 Decision D5 (Dec 3, 2026): ownership and shape of `CycleKind`

**Context.** The two-value `CycleKind` of the design documents (`BOOTSTRAP_THEN_FREEZE` for the FrozenShapes family, `INDEPENDENT` for the AGPattern family) cannot express the FrozenShapesCookTuneUp sketch: no bootstrap row, a freeze on all 12 rows. Section 10.5 had already noted that "has a freeze" and "has a bootstrap row" are independent properties. The user asked to settle the owner before the new document was written.

**D5 [decided]:**

1. **Three kinds** [design intent]:

| Kind | Bootstrap row | Freeze (031) on | Later rows get the bootstrap base |
|---|---|---|---|
| `BOOTSTRAP_THEN_FREEZE` | yes (row 1) | rows 2-12 | yes |
| `INDEPENDENT` | no | no row | no |
| `INDEPENDENT_FREEZE` (new; name accepted by the user) | no | all 12 rows | no |

2. **The choice is made at species level.** Each species' cook declares the kind of its cycle through `VariationCycleSpec`. A family does not determine the kind: FrozenShapesCookQuadraticVariety (`BOOTSTRAP_THEN_FREEZE`) and FrozenShapesCookTuneUp (`INDEPENDENT_FREEZE`) are in the same family.
3. **Option E: the enum owns its contract data.** `CycleKind` is a standalone enum in `varyengine.model`. Each constant carries its own rules (for example whether row 1 is a bootstrap row, and how the freeze applies: none, all rows, or rows after the bootstrap). The field names are illustrative and not decided. The driver reads that data instead of switching on the constant, which is the same design approach as `StratgType`, whose constants carry phase and param rules.
4. **Three jobs were separated:** define (the enum itself), choose (the species' cook), interpret and verify (`VariationDriver`).
5. **Rejected owners:** the family (a family is a mental-model grouping, not an execution contract, and one family needs two kinds); the species catalog entry (duplicates what the cook produces and could disagree with it; the entry is meant to stay minimal); the driver (the cook would depend on a vocabulary owned by its consumer).

**Orientation table** (kinds follow from the species descriptions so far; the species themselves are unevenly defined) [inferred]:

| Species | Kind | Definition status |
|---|---|---|
| FrozenShapesCookQuadraticVariety (today's cook, renamed) | `BOOTSTRAP_THEN_FREEZE` | exists as the current cook |
| FrozenShapesCookTuneUp | `INDEPENDENT_FREEZE` | sketched (Section 17) |
| FrozenShapesCookFineTuneKeepEV | `INDEPENDENT_FREEZE` | outline only |
| FineTuneCookKeepEV | `INDEPENDENT` | outline only |
| AGPattern species (for example AGPatternCookComplemVariety) | `INDEPENDENT` | partly illustrated |

**Consequences and cautions:**

- `CycleKind` still says how rows run, not which reference inputs they receive. A species can combine a Template palette with a bootstrap base (10.5, D2).
- Declaring `INDEPENDENT_FREEZE` does not by itself make it runnable. Today `VariationDriver` hard-codes the bootstrap-then-freeze checks by sniffing for `FREEZE_SHAPES`, and a frozen read fails when no base exists [code: `VariationDriver.run`; the `ColorChangeEngine` comment "Frozen-flag writes without a base would fail at read time"]. The D2 change (reference-given run state, role-keyed `Inputs`) is also needed.
- The wording in `112926_v0M_SWE-2_VariationGoal_architecture_Design_prelim1.md` Section 2 ("Family: a contract (`CycleKind`) + a uniform input vocabulary") and its CycleKind table ("Family" column) are superseded by D5. Those documents have not been edited; the user authorized edits only to the feature document and to this document.
- Implementation order from the agreed sequencing is unchanged: step 1 (`VariationCycleSpec` + `CycleKind` + driver dispatch/verification) now includes the third kind and the contract data.

**Species taxonomy [postponed, Dec 3].** The user decided not to create the species taxonomy document now: the collection of species is very uneven and not sufficiently defined. The species inventory given on Dec 2-3 stays as the working list (FrozenShapesCookTuneUp, FrozenShapesCookQuadraticVariety, FrozenShapesCookFineTuneKeepEV, FineTuneCookKeepEV, HopskotchPalettesCook, AGPatternCookComplemVariety, and the name-only proposals). Section 17.5 remains the only taxonomy entry. The class-relationship and data-flow walk-through was written instead: `120326_v0M_SONNET_VariationGoal_Spec_roles_and_flow.md`.

**New document (Dec 3).** `120326_v0M_SONNET_VariationGoal_Spec_roles_and_flow.md` is for an intermediate Java programmer with little experience of architectural design. It covers the spec classes by role and by flow (four moments), binding and schemas from first principles, the 594 stratg as a worked example, `RunState`, `Proposal` and `VariationResult` (including the "evolving spec" perspective), the proposed classes (including D5), the design patterns used, pitfalls, a status appendix and a glossary. Its status tags ([CODE], [DECIDED], [PROPOSED]) should be kept in step with this document.

**Still open (unchanged by D5):** the name and kind of the 031 role param; the interface name for reference colorings; the field names of the `CycleKind` contract data; the mechanism for passing a cook-time object; the "D1 cook" decision; the AG of frozen drawObjs; hue-number details.

