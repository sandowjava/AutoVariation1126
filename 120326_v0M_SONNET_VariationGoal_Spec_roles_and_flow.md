# 120326_v0M_SONNET_VariationGoal_Spec_roles_and_flow

**A guided tour of the "spec" classes in the VariationGoal / variation-engine code**

Audience: an intermediate Java programmer who knows the Ostwald system as
implemented in this app and the related color ideas, but has little
experience with architectural design, design patterns, schemas, or the
idea of "binding".

Status of this document: written Dec 3, 2026, alongside the VariationGoal
architecture work (documents `112926_v0M_...feature_architecture_prelim1`,
`112926_v0M_...architecture_Design_prelim1`, and
`113026_v0M_SONNET_Run-time_AnchorPattern_Analysis_prelim1`).

All diagrams are plain ASCII (characters `+ - | > <` only) so they can be
cut-and-pasted into any text app and printed.

---

## How to read this document

Every statement about code is one of three kinds. The tags below are used
throughout, especially in the class cards and the status appendix (Chapter 12).

- **[CODE]**  This exists in the source tree today. It was read in the
  source while writing this document.
- **[DECIDED]**  The design has been agreed in the architecture
  discussion but is not (fully) coded yet.
- **[PROPOSED]**  A class or idea that is described in the design documents
  but not yet coded, and whose details may still change.

If a sentence has no tag, it is a general explanation.

Suggested reading order for a first read: Chapters 1 to 5 in order. After
that the chapters are reference material: Chapter 6 (class cards) is meant
to be consulted, not memorized.

| Chapter | What it gives you |
|---|---|
| 1 | One-page map of every spec-related class |
| 2 | The vocabulary (software words and color words) |
| 3 | Binding, from first principles |
| 4 | Schemas, from first principles |
| 5 | The flow: what happens at each of four moments |
| 6 | Class cards: one card per class |
| 7 | Worked example: how the new 594 stratg was added |
| 8 | Decisions and results: RunState, Proposal, VariationResult |
| 9 | Proposed classes and how a future species plugs in |
| 10 | Design patterns used by the spec classes |
| 11 | Pitfalls and FAQ |
| 12 | Status appendix |
| 13 | Glossary |

---

# 1. The one-page map

## 1.1 What problem do the spec classes solve?

The app creates 12 palette variations of a SmartPic. What the user wants
(a "VariationGoal") has to travel from a dialog, through some code that
turns it into 12 concrete recipes, to code that actually computes colors.

Rather than pass a pile of loose arguments along that path, the code passes
**descriptions of work**: small data objects that say *what to do* but do
not do it. These descriptions are the "specs". Each one is a Java object
that holds values and can be copied, compared, printed, and (in principle)
saved.

Because there are several stages, there are several kinds of spec, plus
supporting classes that define what a spec may contain, plus classes that
read specs and do the work. That is why the number of classes feels large.
This document sorts them.

## 1.2 The map

```
 DIALOG TIME        COOK TIME           DRIVER TIME       ROW RUN TIME
 -----------        ---------           -----------       ------------
 user choices       cook builds the     driver runs the   engine runs ONE
 are recorded       12 row recipes      12 rows in order  row's stratgs

 BroadCategorySpec
   |  (has)
   +-- PartialGoalSpec --> cook() --> ArtisticGoalSpec -> ColorChangeEngine
   |     |  (has)          (x12,        (one per row)       |
   |     +-- StratgSpec     all open                        | for each
   |           params       params                          | StratgSpec,
   |           bound or     now bound)                      | highest id
   |           open                                         | first:
   |                                                        v
   |                                                     Stratg.execute
   |                                                        |
   |                                                        v writes
   |                                                     RunState
   |                                                        |
   |                                                        v
   |                                                  VariationResult
   |                                                 (immutable record,
   |                                                  keeps its row's
   |                                                  ArtisticGoalSpec)
```

Read the map left to right: choices become recipes, recipes become
results.

## 1.3 The classes, grouped by role

The grouping below is the backbone of the whole document. Every class in
this document has exactly one **primary role**.

| Role | Question it answers | Classes |
|---|---|---|
| **Description** (the specs) | What is to be done? | `BroadCategorySpec`, `PartialGoalSpec`, `ArtisticGoalSpec`, `StratgSpec` |
| **Schema** (rules for specs) | What is a spec allowed to contain? | `BroadCategoryType`, `PartialGoalType`, `Phase`, `StratgType`, `StratgParam`, `ParamKind`, `Channel` |
| **Behavior** (code that acts) | Who builds specs and who carries them out? | cook (`FrozenShapesCategory`), `VariationDriver`, `ColorChangeEngine`, `Stratg` and its implementations, `StratgResolver`, `NestedRunner` |
| **Environment** (read-only surroundings) | What does a running stratg see besides its params? | `StratgContext`, `Inputs`, `RMatrixFacts` |
| **Record** (what the work produces) | What was decided? | `RunState` family, `Proposal`, `VariationResult` |
| **Referenced values** (named things a spec points at) | What do params refer to? | `AGHuePattern`, `AGHuePatterns`, `AnchorHueSet`, `AGAbstractPattern`, `FrozenSets` |
| **Proposed (not coded)** | What is still to come? | `VariationCycleSpec`, `CycleKind`, `VariationGoal`, the catalog, `VariationGoalCook`, role-keyed `Inputs`, and others (Chapter 9) |

## 1.4 The containment chain (the most important structural fact)

Specs are **nested**, like boxes inside boxes. [CODE]

```
 BroadCategorySpec          <- the whole dialog result
   categoryType : BroadCategoryType
   partialGoalSpecs : list of
     PartialGoalSpec        <- a slice of the goal for ONE phase
       partialGoalType : PartialGoalType (carries a Phase)
       stratgSpecs : list of
         StratgSpec         <- ONE stratg plus its parameter values
           stratgType : StratgType (carries id, Phase, param rules)
           boundParams : map StratgParam -> value

 ArtisticGoalSpec           <- ONE row's recipe
   partialGoalSpecs : list of PartialGoalSpec  (same class as above)
   recipeRow : int
```

Notice that `BroadCategorySpec` and `ArtisticGoalSpec` are **siblings of
the same shape**: both are "a list of `PartialGoalSpec`". The difference is
purpose and moment: a `BroadCategorySpec` is one sparse template that holds
what the user chose; an `ArtisticGoalSpec` is one finished row recipe, and
there are twelve of them.

---

# 2. Vocabulary

## 2.1 The four moments

Whenever this document says "when", it uses one of four named moments.
Never use plain "run-time" or "spec-time" for these; the vagueness causes
mistakes. [DECIDED vocabulary]

| Moment | What happens | Main classes |
|---|---|---|
| **Dialog time** | The user makes choices; they are recorded into a `BroadCategorySpec`. | `BroadCategorySpec`, `PartialGoalSpec`, `StratgSpec` (some params left open) |
| **Cook time** | The cook turns the `BroadCategorySpec` into 12 row recipes and binds every open param. | cook (`FrozenShapesCategory`), `ArtisticGoalSpec` |
| **Driver time** | The driver sequences the 12 rows and supplies anything that must be handed from one row to the next (the bootstrap base). | `VariationDriver` (the engine wraps the base it is given in `Inputs`) |
| **Row run time** | The engine executes one row's stratgs, in id order, producing one `VariationResult`. | `ColorChangeEngine`, `Stratg`, `RunState`, `VariationResult` |

## 2.2 Software words used in this document

- **Spec** (short for specification): a data object that describes work to
  be done, without doing it. When discussing a spec, always name its class
  (`StratgSpec`, `ArtisticGoalSpec`, ...) because "spec" alone is ambiguous.
- **VariationGoal**: what the user selects. One VariationGoal is one
  **species**. [DECIDED]
- **Species**: one selectable VariationGoal, for example
  `FrozenShapesCookQuadraticVariety` (the existing behavior, renamed).
- **Family**: a grouping of species that follows the user's mental model
  (for example "first select frozen drawObjs, then choose what to do").
  A family is **not** necessarily a Java class hierarchy and does not by
  itself imply an execution contract.
- **Cook**: the code that turns a `BroadCategorySpec` into the 12 recipes.
  The word also names the class that implements a species.
- **`ArtisticGoalSpec`**: the goal for **one variation (one row)**. It is
  not a species.
- **Stratg**: a small executable unit of color decisions (it decides AG
  assignments, or hues, or ostDots, or freezes drawObjs). The spelling
  "Stratg" is the code's. Each Stratg has a numeric id such as 555.
- **Executable**: a class registered with `StratgResolver` that implements
  `Stratg`. Its only effects are decisions written through `RunState`.
- **Param (parameter)**: a named, typed input of a stratg, for example
  `CONTROL_LEVEL` or `FIRST_ANCHOR_HUE`.
- **Template palette**: the palette of the saved Template the user chose.
  Never assume it equals the SmartPic's current drawObj colors.
- **Bootstrap base**: narrowly, a row-1 `VariationResult` consumed by later
  rows. [DECIDED]
- **Congruity row**: the first row of the proposed `FrozenShapesCookTuneUp`
  species; its recipe aims for maximal congruity with the Template palette.
  It is **not** a bootstrap base. [PROPOSED species]
- **drawObj id**: the per-drawObj index. (The code often says "shape";
  in this document "shape" is used only as shorthand for DrawObj or
  SmartDrawObj.)

## 2.3 Color words used in this document

You already know the Ostwald system. These are the words this project adds
on top of it. Read this section slowly; two of the words look alike and are
**not** the same thing.

### Hue pattern versus anchorPattern (the single most important distinction)

- **Hue pattern**: the collection of **occupied** hues. A hue (1 to 36) is
  occupied if any drawObj's color lies in that hueNum. It has between 1 and
  36 members. There is **always** an implicit hue pattern for any palette.
  Most of the code never needs it as an explicit object.
- **anchorPattern**: **exactly four** hueNums (duplicates are allowed), the
  central hues of AG 1, AG 2, AG 3 and AG 4. It is a way of **creating** hue
  patterns (stratg 555 does this) and can also be used to **analyze** a hue
  pattern.

Never assume the hue pattern equals or is a subset of the anchorPattern's
hues. Today 555 sets each drawObj's hue to exactly its AG's central hue, so
today the hue pattern happens to be a subset. That is a simplification of
the current implementation, not a law. A future mechanism may place each
drawObj's hue near its AG's central hue. Consequently an anchorPattern
cannot be reliably recovered by looking at per-drawObj hues; that would be
an analysis problem, not a lookup.

In this document the unqualified word "pattern" is never used. You will
read "hue pattern", "anchorPattern", or a class name.

### AG and AG assignment

- **AG** (as the app uses it): one of four groups numbered 1 to 4. Each AG
  has a central hue in a given anchorPattern.
- **AG assignment**: the mapping from each drawObj to one AG number (1 to
  4). It is stored in the AG channel of `RunState`.
- **AG central hue**: the hueNum at which an anchorPattern places an AG.

### The named things that represent an anchorPattern

| Class | What it is | Hue numbering |
|---|---|---|
| `AnchorHueSet` | exactly four concrete hueNums, AG1 to AG4 | **user-facing 1 to 36** |
| `AGHuePattern` | a named `AnchorHueSet` (name is its identity) | user-facing 1 to 36 |
| `AGAbstractPattern` | four **offsets**, a rotatable cookie-cutter: the first offset is 0, all are 0 to 35, duplicates allowed | **code-facing 0 to 35** |

`AGAbstractPattern` is called "abstract" because it is meant to be
**rotated** (placed at a concrete AG1 hue to produce an `AnchorHueSet`). It
is not an abstract base class or interface.

### The two hue numbering conventions

- **User-facing hueNum**: 1 to 36. This is what the user sees and what
  `AnchorHueSet`, `AGHuePattern`, `HueNumGUI.getHueNumGUIInstance(...)` and
  the `FIRST_ANCHOR_HUE` param use.
- **Code-facing hueNum**: 0 to 35. This is used inside circular arithmetic
  and in `AGAbstractPattern`'s offsets. `HueNumGUI.circularAddOrSubtract`
  works on code-facing numbers internally and returns a user-facing
  `HueNumGUI`.

A user-facing 0 does not exist. Never treat 0 as a user-facing hue.

### Other color-side words

- **Template**: a saved, named instance of a palette arrangement for a
  SmartPic of a given type and drawObj count.
- **RelationMatrix** (RMatrix): the saved per-drawObj relationships that
  are in effect for the SmartPic. Some RelationMatrix is always in effect.
- **Frozen drawObjs / override**: drawObjs whose colors are held fixed
  (stratg 031). A frozen drawObj's **effective** color comes from a
  reference coloring; its **decided** color is what the stratgs wrote.
- **Decided versus effective**: the decided layer is what stratgs wrote;
  the effective value is the decided one unless the drawObj is frozen, in
  which case it is the reference coloring's value.
- **Channels**: the three decided channels are AG, HUE and OSTDOT. There is
  no channel for the frozen flag.
- **ostDot**: the final color point of a drawObj (a `ColorPtOstDot`).
- **KeepEV**: used in species names such as `FineTuneCookKeepEV`; it means
  the variation keeps equal RGB luminance.
- **Spread**: a future (not coded) mechanism that lets a drawObj's hue lie
  near, not exactly on, its AG's central hue.

---

# 3. Binding, from first principles

The word "binding" appears in almost every class in this document
(`bind(...)`, "bound", "open", "binding layer"). This chapter builds the
idea from the ground up. Skip nothing; the later chapters assume it.

## 3.1 The basic idea: a name and a value

A **binding** is a connection between a **name** and a **value**.

In ordinary Java you make bindings all the time:

```java
int controlLevel = 4;
```

This line **binds** the name `controlLevel` to the value `4`. Before the
line, the name did not exist. After the line, wherever `controlLevel` is in
scope, it means 4.

A name with no value attached yet is **unbound** (the spec classes say
**open**). Java will not let you read a local variable that was never
assigned, because there is nothing bound to it.

## 3.2 Parameters and arguments

When you write a method:

```java
void paint(int hue, double value) { ... }
```

`hue` and `value` are **parameters**: names waiting for values. They are
open until someone calls the method:

```java
paint(18, 0.5);
```

The call **binds** `hue` to 18 and `value` to 0.5 for the duration of that
call. The things you passed (`18`, `0.5`) are the **arguments**. So:

- parameter = the **name** (and type) the method declares
- argument = the **value** supplied by a caller
- binding = the act of connecting them

In ordinary Java the binding happens **at the moment of the call**, and it
lasts only until the method returns. Hold on to that sentence, because the
spec classes change it.

## 3.3 The spec classes separate the declaring, the binding, and the using

The stratgs have params too. But look at what is different about when
things happen. Consider stratg 555, which needs an anchorPattern name:

1. Someone **declares** that 555 has a param called `AGHUE_PATTERN`.
   (That is the schema; see Chapter 4.)
2. Later, someone **binds** `AGHUE_PATTERN` to a value, say a canonical
   name. This happens inside a `StratgSpec`, which just **stores** the
   binding.
3. Later still, the engine **uses** the bound value when it actually
   executes 555.

In a plain method call, steps 2 and 3 happen together in one instant. In the
spec design they are **separated in time and in place**: the binding is
stored in a data object, carried along, and used much later, possibly by
different code on a different moment.

That separation is the entire point of a spec. It lets us build, inspect,
copy, compare, and test the recipe **before** any color is computed.

## 3.4 Open versus bound, and "fully specified"

A `StratgSpec` keeps its bindings in a map from `StratgParam` (the name) to
a value. [CODE]

- A param that is in the map is **bound**.
- A param that is declared for the stratg type but not in the map is **open**.
- A spec is **fully specified** when every **required** param of its
  `StratgType` is bound. [CODE: `StratgSpec.isFullySpecified()`]

"Fully specified" checks only that required params are bound. It does not
check that the values make sense; that is a separate step (Section 4.7).

Why allow open params at all? Because the early moments know only some of
the values. At dialog time the user has chosen an anchorPattern and a
frozen set, but nobody has yet chosen which AG-assignment strategy row 7
should use. So the dialog-time spec is **sparse**: some params bound, some
open. The cook later fills in the rest.

## 3.5 The same binding at different moments

The very same param can be bound at different moments depending on who
knows the value. This is one of the most important ideas in the design.

| Moment | What can be bound | Example in the current code [CODE] |
|---|---|---|
| Dialog time | Things the user chose | `AGHUE_PATTERN`, `FROZEN_SET` or `FROZEN_SHAPES`, optionally `VALUE_RANGE` |
| Cook time | Per-row values from the recipe table | `CONTROL_LEVEL`, `FIRST_PREF_LEVEL`, `SECOND_PREF_LEVEL` for each of the 12 rows |
| Driver time | Run-level inputs shared by rows | the bootstrap base, supplied by the driver and carried by `Inputs` (not a `StratgSpec` param) |
| Row run time | Nothing new is bound into a `StratgSpec`. The engine **reads** bindings and uses `StratgContext`. | `getIntParam(...)`, `getStringParam(...)` |

Notice the last row: by row run time the specs are finished. A stratg's
`execute` only **reads** them.

A compact way to remember it: **the earlier a value is bound, the more
"the user's choice" it is; the later, the more "the recipe's detail" it
is.**

## 3.6 Three ways a value can be bound

Not every binding stores the value itself. There are three styles, and the
code uses all three. [CODE]

### (a) Bound by value: the spec holds the data itself

`CONTROL_LEVEL` is bound to the number 4. `VALUE_RANGE` to a double. The
spec contains the actual value, so the spec is **self-contained**. You can
read the spec and know everything.

The 594 stratg binds an entire `AGAbstractPattern` object **by value**:
the spec holds the four offsets. There is nothing to look up later.

### (b) Bound by name: the spec holds a key into a catalog

`AGHUE_PATTERN` is bound to a **String**: a canonical name of an
`AGHuePattern`. The spec does not hold the four hues. At the moment the
stratg runs, the name is **resolved**: the code looks the name up
(`AGHuePatterns.get(name)`) and gets the real object.

Binding by name has an advantage and a danger:

- advantage: the spec is small, human-readable, and stable across sessions
  (the name means the same thing tomorrow)
- danger: the name might not exist. So the cook checks it early. In
  `FrozenShapesCategory.cook` the very first thing done with the name is
  `AGHuePatterns.get(agHuePattern)`, which **fails immediately** if the
  name is unknown. Failing at cook time is much better than failing in the
  middle of row 9.

### (c) Bound by table key: the spec holds an index into a fixed table

`FROZEN_SET` is an int index (0 to 5) into the `FrozenSets` table. Same idea
as (b), but the "name" is a small integer.

The `ParamKind` enum records which style each param uses: `INT`, `DOUBLE`
(by value), `NAMED_KEY` (by name), `TABLE_KEY` (by table key), `SHAPE_SET`
(by value; a set of drawObj ids), `AG_ABSTRACT_PATTERN` (by value).

## 3.7 Binding versus resolving

Do not confuse two different steps:

- **Binding** = connecting a name (the param) to a value or key **in the
  spec**.
- **Resolving** = turning a **key** into the thing it names, at the moment
  of use.

By-name and by-table-key bindings need resolving. By-value bindings do not.
A second kind of resolving also exists: `StratgResolver.resolve(StratgType)`
turns a `StratgType` into the executable class instance that carries it out.
That is a lookup, too, but it resolves a *type*, not a param.

## 3.8 Immutability: why bound values must not change

Once a value is bound into a spec, **nobody may change the value object**.
That is why the code is careful about what it stores:

- numbers and `String`s are immutable in Java
- `bind(param, Set<Integer>)` stores `Set.copyOf(...)`, an immutable copy
- `AGAbstractPattern` is an immutable class

Why it matters: the same spec may be used at several places and several
moments. If one place could change a bound value, another place would see
the change and the recipe would silently differ from what was cooked. With
immutable values, copying a spec is simple and safe: `copyForCooking()` just
creates a new map over the same (immutable) values.

## 3.9 Rebinding

`bind(...)` on an already-bound param **replaces** the value. That is the
current behavior. [CODE] The class comment notes the cook binds open params
and that "binding over a bound key replaces the value". So rebinding is
possible, but it is a deliberate act; the normal flow binds each param once.

## 3.10 Fail-fast binding

`StratgSpec.bind(...)` checks immediately:

- the param must be **declared** for this stratg type (otherwise the call
  throws)
- the value's Java type must match the param's `ParamKind` (otherwise the
  call throws)

"Fail fast" means the mistake is reported at the line that made it, not
later when some unrelated code trips over the bad value. You will see this
design idea again in Chapter 10.

## 3.11 Other meanings of "bind" that this document is NOT about

- **Dynamic binding / dynamic dispatch**: when Java decides at run time which
  overriding method to call. This happens inside the spec classes, as it does
  everywhere in Java, but it is not what the word "bind" means here.
- **Data binding in a user interface**: a different technique with the same
  word. It is not what is meant here.

In this document, "bind" always means **connecting a param name to a value
or key inside a spec**.

## 3.12 Binding in one picture

```
 StratgType 555 (the schema)       declares:  AGHUE_PATTERN, CONTROL_LEVEL
        |
        v
 new StratgSpec(ASSIGN_ANCHOR_HUES)       both params OPEN
        |
        |  .bind(AGHUE_PATTERN, "<name>")  <-- by NAME (needs resolving later)
        |  .bind(CONTROL_LEVEL, 3)         <-- by VALUE
        v
 StratgSpec 555 {agHuePattern=<name>, controlLevel=3}   FULLY SPECIFIED
        |
        |  (travels inside an ArtisticGoalSpec to the engine)
        v
 Stratg.execute(ctx, spec):
        spec.getStringParam(AGHUE_PATTERN)   <-- read the binding
        AGHuePatterns.get(name)              <-- resolve the name
```

---

# 4. Schemas, from first principles

## 4.1 What is a schema?

A **schema** is a description of the **shape** that some data is allowed to
have. It does not hold the data. It says what slots the data has and what
may go into each slot.

An everyday example is a paper form. The blank form has labeled boxes:
"Name (text)", "Age (number)", "Phone (optional)". The **blank form** is
the schema. A **filled-in form** is one *instance* of that schema. Many
different filled-in forms can follow one blank form. The blank form can
also say which boxes are mandatory.

## 4.2 Schema versus instance

| Concept | In the form analogy | In this code |
|---|---|---|
| Schema | the blank form | `StratgType` (+ `StratgParam`, `ParamKind`) |
| Instance | one filled-in form | one `StratgSpec` |
| Slot name | the label on a box | a `StratgParam`, e.g. `CONTROL_LEVEL` |
| Slot type | "text", "number" | a `ParamKind`, e.g. `INT`, `NAMED_KEY` |
| Required box | a box marked mandatory | `requiredParams` of the `StratgType` |
| Optional box | a box you may leave blank | `optionalParams` of the `StratgType` |
| Empty box | a box nobody filled | an open param |

The key habit: whenever you meet a new class here, ask **"is this a schema
or an instance?"** Types and enums are usually schema. `...Spec` classes are
instances.

## 4.3 Why have a schema at all?

Without a schema, a recipe could be any pile of values, and mistakes would
show up late and mysteriously: a misspelled param silently ignored, a
number where a name was expected, a required value forgotten. With a schema:

- mistakes are caught early (at `bind`, at cook time)
- the allowed vocabulary is written down in one place
- tools and documents can list what a stratg needs
- new stratgs can be added by extending the schema in a controlled way

## 4.4 This project uses a **light** schema

Many systems use heavyweight schema languages. This code deliberately uses a
**light schema**: small enums and sets, checked with a few simple rules. The
`ParamKind` comment says so directly: its kinds are "descriptive light-schema
metadata, not a type-checking framework". [CODE]

What the light schema **does** check:

1. **Declared**: a bound param must be declared by the stratg type.
   (`checkDeclared`)
2. **Kind-compatible**: the Java type of the value must fit the param's kind.
   (the `bind` overloads)
3. **Required present**: every required param is bound before the spec is
   executed. (`isFullySpecified`, and the engine refuses an open stratgSpec)
4. **Phase-confined**: a `StratgSpec` may only be added to a `PartialGoalSpec`
   of the same phase. (`PartialGoalSpec.addStratgSpec`)

What it **does not** check (so each stratg checks it inside `execute`):

- value ranges (594 checks that `FIRST_ANCHOR_HUE` is 1 to 36)
- "exactly one of these two optional params must be bound" (031 checks
  frozenSet versus frozenShapes)
- relationships between params

## 4.5 The schema classes, one by one

### `StratgType` (the heart of the schema) [CODE]

An enum. Each constant carries:

- `id`: the legacy number such as 555. **Execution order** is by id,
  highest first.
- `externalId`: the same number written as a string ("031"), stable for
  saving.
- `phase`: which `Phase` it belongs to.
- `requiredParams`, `optionalParams`: the param rules.

An example constant:

```java
ASSIGN_ANCHOR_HUES(555, "555", Phase.HUE,
        EnumSet.of(StratgParam.AGHUE_PATTERN, StratgParam.CONTROL_LEVEL),
        EnumSet.noneOf(StratgParam.class)),
```

Read it as: "stratg 555 is a HUE-phase stratg; it requires
`AGHUE_PATTERN` and `CONTROL_LEVEL`; it has no optional params."

### `StratgParam` [CODE]

An enum of every param name the stratgs can use. Each constant carries an
external name and a `ParamKind`. One param name can be declared by several
stratg types (for example `CONTROL_LEVEL` is used by 921, 555 and 255).

### `ParamKind` [CODE]

The value-kind tag: `INT`, `DOUBLE`, `TABLE_KEY`, `NAMED_KEY`, `SHAPE_SET`,
`AG_ABSTRACT_PATTERN`.

### `Phase` and `PartialGoalType` [CODE]

`Phase` is the list of stages of one row: `PRE, AG, HUE, COLOR, OVERRIDE,
POST`. The id numbers line up with them: 9xx stratgs are AG phase, 5xx HUE,
2xx COLOR, 0xx OVERRIDE.

`PartialGoalType` pairs a legacy name with a phase:

| `PartialGoalType` | Phase | Meaning |
|---|---|---|
| `PG2` | AG | decide AG assignments |
| `PG3` | HUE | decide hues |
| `PG4` | COLOR | decide ostDots |
| `PG1A` | OVERRIDE | freeze |

### `BroadCategoryType` [CODE]

An enum of broad categories. Today it has one constant: `FROZEN_SHAPES`.

### `Channel` [CODE]

`AG`, `HUE`, `OSTDOT`: the three decided channels. Used by `RunState`,
`Proposal` and the nested-run support.

## 4.6 Two levels of "type"

A beginner often confuses these two ideas of type, so say them aloud:

- **Java type**: `String`, `int`, `AGAbstractPattern`. Checked by the Java
  compiler.
- **Schema type**: `StratgType.ASSIGN_ANCHOR_HUES`, `ParamKind.NAMED_KEY`.
  Values of an enum that the program checks itself.

The compiler cannot check "this `StratgSpec` carries a 555 spec". The
schema types exist so the program can check that for itself.

## 4.7 Where checks happen, by moment

| When | Check | Where |
|---|---|---|
| bind time (dialog or cook) | declared, kind-compatible | `StratgSpec.bind`, `checkDeclared` |
| adding to a goal | phase-confined | `PartialGoalSpec.addStratgSpec` |
| cook time | table and name keys valid | `FrozenShapesCategory.cook`: `AGHuePatterns.get`, `FrozenSets.get` |
| just before row run time | fully specified | `ColorChangeEngine.run` throws on an open stratgSpec |
| row run time | ranges, XOR rules | inside `execute` of 594, 031, and others |

## 4.8 Extending a schema: the safe order

To add a new stratg or a new kind of param, you extend the schema first and
then the behavior. The order used for 594 (Chapter 7) is:

1. If a new kind of value is needed, add a `ParamKind`.
2. Add the `StratgParam` names.
3. Teach `StratgSpec` to bind/read the new value type.
4. Add the `StratgType` constant declaring the params.
5. Add the executable class and register it in `StratgResolver`.

Skipping a step fails loudly (undeclared param, unregistered type), which is
the schema doing its job.

## 4.9 Stable external ids

`StratgType.externalId`, `PartialGoalType.externalId` and
`BroadCategoryType.externalId` are chosen to stay the same over time, because
a spec may be saved and loaded later. **Java enum names may be refactored;
external ids should not.**

## 4.10 What a schema cannot do for you

A schema describes **shape**, not **meaning**. The schema says 594 needs an
`AGAbstractPattern` and an int. It cannot say "this int is a user-facing hue,
not a code-facing one". That meaning lives in comments, tests and this
document's vocabulary (Section 2.3). A great many bugs in this area are
meaning bugs, not shape bugs.

---

# 5. The flow: what happens at each of the four moments

This chapter follows one VariationGoal from the user's choices to the
finished palettes. Each section says what is **in the code today** [CODE]
and what is **agreed but not yet coded** [DECIDED] or **proposed**
[PROPOSED].

## 5.1 The whole flow in one picture

```
 DIALOG TIME
   user picks species + params
        |
        v
   BroadCategorySpec  (sparse: user choices bound, row details open)
        |
        v
 COOK TIME
   cook(BroadCategorySpec)
     - validates the category type
     - extracts the user's bindings
     - checks named/table keys exist
     - builds 12 ArtisticGoalSpecs (every required param now bound)
        |
        v
   List<ArtisticGoalSpec>     (12 rows, fully specified)
        |
        v
 DRIVER TIME
   VariationDriver.run(rows, facts)
     - row 1 first, with no base       -> result 1 becomes the base
     - rows 2..12, each with the base  -> results 2..12
        |
        v   one row at a time
 ROW RUN TIME
   ColorChangeEngine
     - flatten the row's StratgSpecs, sort by id (highest first)
     - for each: StratgResolver -> Stratg.execute(ctx, spec)
     - materialize a VariationResult
        |
        v
   List<VariationResult>      (12 immutable results)
```

## 5.2 Dialog time

**What happens.** The user makes choices. The choices are recorded in a
`BroadCategorySpec`: a `BroadCategoryType` plus a list of
`PartialGoalSpec`s, each holding `StratgSpec`s. The comment on
`BroadCategorySpec` calls it "the code-level realization of the user's
'variation goal' — the completed dialog state". User choices live inside the
member `StratgSpec`s **as bound params**; params the user does not choose
stay **open** for the cook. [CODE]

**What the dialog binds today.** For FrozenShapes the cook looks for:

- `AGHUE_PATTERN` on the 555 spec
- `FROZEN_SET` **or** `FROZEN_SHAPES` on the 031 spec (exactly one)
- optionally `VALUE_RANGE` on the 255 spec (default
  `VariationConstants.VALUE_RANGE`)

**An important status note.** In the source inspected, the code path that
actually runs a cycle,
`VariationPaletteExtractor.runCleanCycle(String agHuePattern, int frozenSet,
RMatrixFacts)` and its `Set<Integer>` overload, takes **raw arguments**, not a
`BroadCategorySpec`. It calls `new FrozenShapesCategory().cook(agHuePattern,
frozenSet)` and then `new VariationDriver().run(rows, facts)`. The
`cook(BroadCategorySpec)` overload exists and works, but is not yet the only
path. [CODE] The agreed direction is that `runCleanCycle(BroadCategorySpec,
RMatrixFacts)` becomes the one path and the raw-argument overloads are
deleted, so that the cook is the only seam. [DECIDED]

**The species dialog and chooser (short box).** The user reaches a
VariationGoal through a window opened from a menu in `CreateSmartPicFrame`
(package `com.csurf.variationmodule.view`): a species chooser, then a
species-specific dialog. These UI classes are outside the scope of this
document. What matters here is only their output: a `BroadCategorySpec`
that records the user's choices. [PROPOSED menu item; the chooser window is
not described further here]

## 5.3 Cook time

**What happens.** The cook turns the one sparse `BroadCategorySpec` into 12
fully specified `ArtisticGoalSpec`s. Today the cook is
`FrozenShapesCategory`. Its class comment says it plainly: "specs only, it
runs nothing". [CODE]

**The steps in `cook(BroadCategorySpec)`:**

1. Reject anything that is not a `FROZEN_SHAPES` spec.
2. Loop over the partials and their `StratgSpec`s and **extract** the user's
   bindings, keyed on `getStratgType()`.
3. Require an anchorPattern name; require **exactly one** of
   `FROZEN_SET` or `FROZEN_SHAPES`.
4. **Validate keys early**: `AGHuePatterns.get(name)` and
   `FrozenSets.get(index)` throw immediately if the key is unknown.
5. Build 12 rows from a fixed **recipe table**.

**The recipe table (today).** One `RecipeRow` per row says which AG stratg
to use, with which levels, which control level for 555, and whether the row
carries the freeze goal:

| Row | AG stratg | Levels | Freeze (031) |
|---|---|---|---|
| 1 | 921 | 4 | **no** (bootstrap row) |
| 2 to 4 | 921 | 2, 3, 1 | yes |
| 5 to 12 | 920 | (1,2) (2,3) (3,4) (4,1) (1,3) (2,4) (3,1) (4,2) | yes |

Every row also carries 555 (bound to the dialog's anchorPattern name) and
255 (bound to the value range).

**How one row is built (`buildRow`).** It creates one `PartialGoalSpec` per
phase and one `StratgSpec` per stratg, binding as it goes. A shortened
version of what it does:

```java
StratgSpec ag = new StratgSpec(row.agType);
ag.bind(StratgParam.CONTROL_LEVEL, row.first);   // by value (921 rows; 920 rows bind two pref levels)
goals.add(new PartialGoalSpec(PartialGoalType.PG2).addStratgSpec(ag));

goals.add(new PartialGoalSpec(PartialGoalType.PG3).addStratgSpec(
        new StratgSpec(StratgType.ASSIGN_ANCHOR_HUES)
                .bind(StratgParam.CONTROL_LEVEL, row.hueControl)
                .bind(StratgParam.AGHUE_PATTERN, agHuePattern)));  // by name
```

Notice two things. First, `PartialGoalSpec.addStratgSpec` refuses a
`StratgSpec` of the wrong phase (Section 4.4). Second, the recipe's
**dialog** choices (the anchorPattern name) are bound identically into all
12 rows, while the **recipe** choices (the levels) differ per row.

**Where this is going.** [DECIDED] Every species gets its own cook behind a
common interface (`VariationGoalCook`, Chapter 9). The cook's output becomes
a `VariationCycleSpec`: the 12 `ArtisticGoalSpec`s **plus** a declared
`CycleKind`, instead of today's bare `List<ArtisticGoalSpec>`.

## 5.4 Driver time

**What happens.** `VariationDriver.run(artGoalSpecList, RMatrixFacts)` runs the
12 rows **in order**. [CODE]

- Row 1 runs with **no base**. Its result is promoted to the shared base.
- Rows 2 to 12 each run with that base, so freeze-flagged drawObjs
  reinstate the row-1 coloring when read.

**The driver also verifies** the cycle by looking at the specs (today it
inspects whether a row carries a `FREEZE_SHAPES` stratg): row 1 must carry
none, and every later row must carry one. Violations throw
`IllegalArgumentException`. This inspecting of contents is called
**content-sniffing**, and the `CycleKind` proposal replaces it (Section 9.2).

**Why "driver time" is separate from "row run time".** The driver decides
**what each row is given** (the base). The engine decides **what happens
inside** one row. Between rows, only the driver is in charge.

## 5.5 Row run time

**What happens.** `ColorChangeEngine` executes **one** `ArtisticGoalSpec`.
[CODE]

1. **Flatten**: collect all `StratgSpec`s from all the row's
   `PartialGoalSpec`s into one list. (The partial grouping is provenance
   only; it does not control order.)
2. **Sort** by `StratgType.getId()`, **highest id first**.
3. **Check**: every `StratgSpec` must be fully specified; otherwise the
   engine throws "refuses the open stratgSpec".
4. **Build the surroundings**: a `NestedRunner` and a `StratgContext`,
   bound to the **same** live `RunState` and the same `Inputs`.
5. **Execute** each `StratgSpec` in order:
   `StratgResolver.resolve(type).execute(ctx, stratgSpec)`.
6. **Materialize**: `state.materialize(spec)` produces the immutable
   `VariationResult`, running the completeness check that names any missing
   drawObj and channel.

**Execution order.** Because ids sort high to low, a row's stratgs run like
this:

```
   921 / 920     AG assignments        (phase AG)
      |
   594           synthetic hues        (phase HUE)   \  a row uses 594
      |                                              /  OR 555, never both
   555           hues from a named anchorPattern (phase HUE)
      |
   255           ostDots               (phase COLOR)
      |
   031           freeze flags          (phase OVERRIDE)  <- always LAST
```

Two consequences matter later:

- AG and hue stratgs run **before** freeze, so they cannot see the frozen
  flags of the current row.
- 594 runs **before** 555 because 594's id is higher. A row binds one or the
  other, not both. (A comment in `StratgType` records this.)

**What a stratg sees.** `Stratg.execute(StratgContext ctx, StratgSpec
params)`. Everything a stratg may touch is either a **param** (in the spec)
or reachable through the **context**:

| Through | What |
|---|---|
| `params` (the `StratgSpec`) | its bound params |
| `ctx.facts()` | read-only per-drawObj facts (`RMatrixFacts`) |
| `ctx.runState()` | the `RunState` it writes decisions into |
| `ctx.inputs()` | run-level inputs (today: the optional base) |
| `ctx.nested()` | a runner for running an inner stratg and getting a `Proposal` |

## 5.6 Which classes appear at which moment

| Class | Dialog | Cook | Driver | Row run |
|---|---|---|---|---|
| `BroadCategorySpec` | **created, filled** | **read** | | |
| `PartialGoalSpec` | created | read, **created** (per row) | | read |
| `StratgSpec` | created, partly bound | read, **created and bound** (per row) | | **read** |
| `ArtisticGoalSpec` | | **created** | read (validated) | **read** |
| `StratgType`, `StratgParam`, `ParamKind` | consulted | consulted | consulted | consulted |
| `VariationDriver` | | | **runs** | |
| `Inputs` | | | base handed to the engine | **created from the base**, read |
| `ColorChangeEngine` | | | called | **runs** |
| `Stratg` implementations | | | | **execute** |
| `RunState` | | | | **written** |
| `VariationResult` | | | **collected** (row 1 becomes the base) | **created** |

## 5.7 One row, concretely: recipe row 5

After cooking, row 5 (an alternate-pools row) contains, in authoring order:

```
 PG2  { 920 { firstPrefLevel=1, secondPrefLevel=2 } }
 PG3  { 555 { controlLevel=2, agHuePattern=<dialog's name> } }
 PG4  { 255 { controlLevel=1, valueRange=<value range> } }
 PG1A { 031 { frozenSet=<index>  OR  frozenShapes=<set> } }
```

At row run time the engine flattens and sorts these to 920, 555, 255, 031
and executes them in that order against a fresh `RunState`.

---

# 6. Class cards

Each card has the same fields, in the same order, so that you learn to read
them quickly:

- **Meaning**: what it is, in one plain sentence.
- **Role**: which role group (Chapter 1) it belongs to.
- **Lifecycle**: who creates it and when; who reads it and when.
- **Connections**: the two or three classes it directly touches.
- **594 touchpoint**: what changed in it when the 594 stratg was added
  (Chapter 7), or "not touched".
- **Common confusion**: the usual mistake.
- **Design pattern**: which design pattern it shows (explained in
  Chapter 10; the numbers P1 to P15 refer to that chapter).

All cards are tagged [CODE] unless stated. Record-keeping classes (`RunState`
and its relatives, `Proposal`, `VariationResult`) have their own chapter
(Chapter 8) and a lighter treatment.

All classes below are in
`com.csurf.variationmodule.varyengine.model` unless a different package is
named.

---

## 6.1 Description classes (the specs)

### `BroadCategorySpec` [CODE]

- **Meaning:** the completed dialog state: a `BroadCategoryType` plus a list
  of `PartialGoalSpec`s. A sparse template.
- **Role:** Description.
- **Lifecycle:** created and filled at **dialog time**; read at **cook
  time**. It is **mutable** while being filled (`addPartialGoalSpec`).
  `copyForCooking()` makes a deep copy, so cooking cannot disturb the
  original.
- **Connections:** `BroadCategoryType` (what kind), `PartialGoalSpec` (its
  parts), the cook (its reader).
- **594 touchpoint:** not touched. A future species that uses 594 would
  carry a 594 `StratgSpec` inside one of its `PartialGoalSpec`s.
- **Common confusion:** it is **one** object per dialog, not one per row. It
  is **not** a list of 12 recipes; that is what the cook produces.
- **Design pattern:** sparse template with defensive copy (P6);
  containment hierarchy (P14).

### `PartialGoalSpec` [CODE]

- **Meaning:** a slice of a goal for **one phase** (AG, HUE, COLOR or
  OVERRIDE): a `PartialGoalType` plus one or more `StratgSpec`s.
- **Role:** Description.
- **Lifecycle:** created at dialog time (inside a `BroadCategorySpec`) and
  again by the cook (inside each row's `ArtisticGoalSpec`). Read by the engine
  when flattening.
- **Connections:** `PartialGoalType` (carries the phase), `StratgSpec`
  (members), `BroadCategorySpec` and `ArtisticGoalSpec` (its two possible
  parents).
- **594 touchpoint:** none in code. 594 is a HUE-phase stratg, so it fits a
  PG3 `PartialGoalSpec` with no change.
- **Common confusion:** the order of its stratgs is **authoring order
  (provenance)**, not execution order. Execution order is by stratg id.
- **Design pattern:** containment hierarchy (P14); fail-fast validation
  (`addStratgSpec` rejects a wrong-phase stratg) (P8).

### `ArtisticGoalSpec` [CODE]

- **Meaning:** the goal for **one variation (one row)**: an ordered, non-empty
  list of fully specified `PartialGoalSpec`s, plus `recipeRow` provenance.
- **Role:** Description.
- **Lifecycle:** created by the cook at **cook time** (12 of them); checked at
  **driver time**; read at **row run time**. A `VariationResult` keeps it as
  provenance.
- **Connections:** `PartialGoalSpec`, `VariationResult`,
  `ColorChangeEngine`.
- **594 touchpoint:** none in code. A row recipe simply contains a 594
  `StratgSpec` instead of a 555 one.
- **Common confusion:** it is **not** a species. One species produces twelve
  `ArtisticGoalSpec`s. Also, `recipeRow` is excluded from `equals`: two specs
  describing the same goals are equal regardless of provenance.
- **Design pattern:** immutable list of parts (P1, partially: the list is
  immutable, the parts are not); containment hierarchy (P14).

### `StratgSpec` [CODE]

- **Meaning:** one stratg (`StratgType`) plus a map of bound params. This is
  where bindings live.
- **Role:** Description (the smallest spec).
- **Lifecycle:** created at dialog time (partly bound) and at cook time
  (bound per row). **Read** at row run time through typed getters
  (`getIntParam`, `getStringParam`, `getDoubleParam`, `getIntSetParam`,
  `getAbstractPatternParam`).
- **Connections:** `StratgType` (its schema), `StratgParam` (its keys),
  `ParamKind` (its value kinds), `Stratg` (its reader).
- **594 touchpoint:** added a `bind(StratgParam, AGAbstractPattern)` overload
  and `getAbstractPatternParam(...)`.
- **Common confusion:** `StratgSpec` is **data**, not behavior. It does not
  execute anything. `Stratg` executes.
- **Design pattern:** typed parameter bag with fail-fast validation (P5, P8);
  immutable bound values (P1).

---

## 6.2 Schema classes

### `StratgType` [CODE]

- **Meaning:** the registry of stratg kinds: id, external id, phase, and the
  required/optional param sets.
- **Role:** Schema.
- **Lifecycle:** compile-time constants; read whenever a spec is created,
  validated, sorted or resolved.
- **Connections:** `StratgParam`, `Phase`, `StratgSpec`, `StratgResolver`.
- **594 touchpoint:** added `ASSIGN_SYNTHETIC_AG_HUES(594, "594", Phase.HUE,
  required ABSTRACT_PATTERN and FIRST_ANCHOR_HUE)`.
- **Common confusion:** the **id** sorts execution (high to low) and the
  `externalId` is the stable saved form. They look alike ("031" versus 31)
  but play different roles.
- **Design pattern:** enum with data (P4).

### `StratgParam` [CODE]

- **Meaning:** the named param keys. Each carries an external name and a
  `ParamKind`.
- **Role:** Schema.
- **Lifecycle:** compile-time constants.
- **Connections:** `StratgType` (declares which it uses), `ParamKind`,
  `StratgSpec` (binds them).
- **594 touchpoint:** added `ABSTRACT_PATTERN` (kind `AG_ABSTRACT_PATTERN`)
  and `FIRST_ANCHOR_HUE` (kind `INT`, documented as a user-facing 1 to 36).
- **Common confusion:** one `StratgParam` can be used by several
  `StratgType`s. Whether it is required depends on the type, not the param.
- **Design pattern:** enum with data (P4).

### `ParamKind` [CODE]

- **Meaning:** a tag for how a value is represented: `INT`, `DOUBLE`,
  `TABLE_KEY`, `NAMED_KEY`, `SHAPE_SET`, `AG_ABSTRACT_PATTERN`.
- **Role:** Schema.
- **Lifecycle:** compile-time constants; consulted by `StratgSpec.bind`.
- **Connections:** `StratgParam`, `StratgSpec`.
- **594 touchpoint:** added `AG_ABSTRACT_PATTERN`.
- **Common confusion:** it is **descriptive** metadata, not a type system
  (Section 4.4).
- **Design pattern:** enum with data (P4).

### `PartialGoalType`, `Phase`, `BroadCategoryType`, `Channel` [CODE]

- **Meaning:** small enums. `Phase` = stage of a row; `PartialGoalType` =
  named slice with a phase; `BroadCategoryType` = the category identifier
  (today only `FROZEN_SHAPES`); `Channel` = AG, HUE or OSTDOT.
- **Role:** Schema.
- **Lifecycle:** compile-time constants.
- **Connections:** `PartialGoalSpec` (uses `PartialGoalType`),
  `StratgType` (uses `Phase`), `BroadCategorySpec` (uses
  `BroadCategoryType`), `RunState` and `Proposal` (use `Channel`).
- **594 touchpoint:** not touched (594 is `Phase.HUE`, which already
  existed).
- **Common confusion:** `PartialGoalType` PG2/PG3/PG4/PG1A are legacy names
  that map onto phases AG/HUE/COLOR/OVERRIDE. `BroadCategoryType` is **not**
  the species identity; the proposed `VariationGoal` is (Chapter 9).
- **Design pattern:** enum with data (P4).

---

## 6.3 Behavior classes

### The cook: `FrozenShapesCategory` [CODE]

- **Meaning:** the code that turns a `BroadCategorySpec` into 12 fully
  specified `ArtisticGoalSpec`s. It is today's only cook and implements what
  is to be renamed the Quadratic species.
- **Role:** Behavior (builder of specs). It **runs nothing**.
- **Lifecycle:** used at cook time. It is stateless apart from the row
  count.
- **Connections:** reads `BroadCategorySpec`; builds `ArtisticGoalSpec`,
  `PartialGoalSpec`, `StratgSpec`; validates against `AGHuePatterns` and
  `FrozenSets`; its output goes to `VariationDriver`.
- **594 touchpoint:** not touched (it still binds 555, not 594).
- **Common confusion:** the **recipe table** inside it is species-specific
  data. Another species would have a different table (and a different cook).
- **Design pattern:** factory (P12); fail-fast validation (P8).

### `VariationPaletteExtractor` [CODE, package `...varyengine.controller`]

- **Meaning:** the controller-side entry that runs a cycle
  (`runCleanCycle`) and converts the results to palettes
  (`extract12VariationPalettes`).
- **Role:** Behavior (glue between UI-side code and the engine).
- **Lifecycle:** one instance per variation display window.
- **Connections:** `FrozenShapesCategory`, `VariationDriver`,
  `VariationResult`.
- **594 touchpoint:** not touched.
- **Common confusion:** its `runCleanCycle` overloads take raw arguments
  today, not a `BroadCategorySpec` (Section 5.2).
- **Design pattern:** facade-like coordination (not a formal design
  pattern in the code).

### `VariationDriver` [CODE]

- **Meaning:** sequences the 12 rows, supplies the bootstrap base, and
  verifies the cycle.
- **Role:** Behavior.
- **Lifecycle:** driver time.
- **Connections:** `ArtisticGoalSpec` (input), `ColorChangeEngine`,
  `VariationResult` (output).
- **594 touchpoint:** not touched.
- **Common confusion:** today it **hard-codes** the bootstrap-then-freeze
  behavior by content-sniffing. It therefore cannot run a cycle that has no
  bootstrap row but freezes every row. The proposed `CycleKind` fixes this
  (Section 9.2).
- **Design pattern:** none in particular (a sequencer). Its planned
  replacement of content-sniffing by a declared kind is P4 and P8.

### `ColorChangeEngine` [CODE]

- **Meaning:** executes **one** `ArtisticGoalSpec` and materializes a
  `VariationResult`.
- **Role:** Behavior.
- **Lifecycle:** row run time.
- **Connections:** `ArtisticGoalSpec`, `StratgResolver`, `StratgContext`,
  `Inputs`, `VariationRunState`, `VariationResult`.
- **594 touchpoint:** not touched.
- **Common confusion:** it sorts by **stratg id descending**; the order of the
  partials in the spec is irrelevant.
- **Design pattern:** none in particular (an interpreter-style loop over
  specs).

### `Stratg` (interface) [CODE]

- **Meaning:** the executable contract: `type()` and `execute(ctx, spec)`.
  It writes **decisions**, never commits, through `RunState`. It is
  stateless and deterministic.
- **Role:** Behavior.
- **Lifecycle:** implementations are singletons held by `StratgResolver`.
- **Connections:** `StratgSpec` (its params), `StratgContext`, `RunState`.
- **594 touchpoint:** a new implementation, `SyntheticAGHuePatternAssigner`.
- **Common confusion:** `Stratg` (behavior) versus `StratgSpec` (data) versus
  `StratgType` (schema). Three different things with nearly the same name.
- **Design pattern:** strategy (P3).

### `StratgResolver` [CODE, package `...model.stratgs`]

- **Meaning:** maps each `StratgType` to its executable instance. It throws
  for an unregistered type.
- **Role:** Behavior (registry).
- **Lifecycle:** static; consulted every time the engine executes a stratg.
- **Connections:** `StratgType`, `Stratg`.
- **594 touchpoint:** registered `SyntheticAGHuePatternAssigner` for the 594
  type.
- **Common confusion:** adding a `StratgType` constant without registering an
  executable fails at the first execution, not at compile time.
- **Design pattern:** registry / lookup (P3).

### `AssignAnchorHuesStratg` (555) [CODE, package `...model.stratgs`]

- **Meaning:** reads each drawObj's decided AG, looks up the named
  `AGHuePattern`, and writes the hue for that AG into the HUE channel. It
  skips drawObjs whose AG is undecided.
- **Role:** Behavior (an executable).
- **Lifecycle:** row run time.
- **Connections:** `AGHuePatterns` (resolves its name), `RunState`.
- **594 touchpoint:** the model for 594's execute behavior.
- **Common confusion:** 555 **materializes** hues from an AG assignment; it
  does not decide the AG assignment (that is 921/920).
- **Design pattern:** strategy (P3).

### `SyntheticAGHuePatternAssigner` (594) [CODE, package `...model.stratgs`]

- **Meaning:** rotates the bound `AGAbstractPattern` to the bound AG1 hue
  (user-facing 1 to 36), producing an `AnchorHueSet`, and writes the hue for
  each decided AG. It skips undecided AGs like 555.
- **Role:** Behavior (an executable). HUE phase.
- **Lifecycle:** row run time.
- **Connections:** `AGAbstractPattern`, `AnchorHueSet`, `HueNumGUI`,
  `RunState`.
- **594 touchpoint:** it **is** the 594 stratg.
- **Common confusion:** it needs **no catalog name** for its anchorPattern:
  the recipe (abstract anchorPattern plus AG1 hue) is bound by value and the
  hues are synthesized on the spot.
- **Design pattern:** strategy (P3); immutable value input (P1).

### `FreezeShapesStratg` (031) [CODE, package `...model.stratgs`]

- **Meaning:** marks the named drawObjs as frozen, from either the
  `FROZEN_SET` table key or an explicit `FROZEN_SHAPES` set. Exactly one must
  be bound.
- **Role:** Behavior (an executable). OVERRIDE phase.
- **Lifecycle:** row run time; always executes last.
- **Connections:** `FrozenSets`, `RunState.setFrozen`.
- **594 touchpoint:** none.
- **Common confusion:** it writes a **flag**, not a channel value. The flag
  is why a freeze stratg is **not nestable** (a nested run cannot harvest
  flags).
- **Design pattern:** strategy (P3).

### `NestedRunner` (interface) [CODE]

- **Meaning:** lets one stratg run an inner stratg and get back only that
  inner stratg's writes as an immutable `Proposal`.
- **Role:** Behavior (service).
- **Lifecycle:** reached through `ctx.nested()` at row run time.
- **Connections:** `StratgSpec` (the inner one), `Seed`, `Proposal`.
- **594 touchpoint:** none. (594 needs no nesting; the recipe is bound by
  value.)
- **Common confusion:** the inner stratg runs on a **scratch** state, not the
  live one.
- **Design pattern:** a narrow service interface (P13).

---

## 6.4 Environment classes

### `StratgContext` [CODE]

- **Meaning:** everything a stratg may touch **that is not params**: facts,
  run state, inputs, nested runner.
- **Role:** Environment.
- **Lifecycle:** created by the engine per row (`BasicStratgContext`).
- **Connections:** `RMatrixFacts`, `RunState`, `Inputs`, `NestedRunner`.
- **594 touchpoint:** none.
- **Common confusion:** the class comment warns that a context "can become a
  kitchen sink", so new inputs are added only deliberately.
- **Design pattern:** context object (P9).

### `Inputs` [CODE]

- **Meaning:** the run-level inputs carried by the context. Today **only**
  the optional shared base (`Optional<VariationResult> base()`).
- **Role:** Environment.
- **Lifecycle:** created by `ColorChangeEngine` (`Inputs.noBase()` or
  `Inputs.withBase(base)`), read by stratgs.
- **Connections:** `StratgContext`, `VariationResult`.
- **594 touchpoint:** none.
- **Common confusion:** today's `Inputs` has no place for a Template palette.
  A role-keyed replacement is decided (Chapter 9).
- **Design pattern:** context object (P9).

### `RMatrixFacts` (interface) and its adapter [CODE]

- **Meaning:** the read-only per-drawObj authored facts (`defaultAG`,
  `agPref`, `valueTarget`, shape count and ids). A concrete adapter,
  `SmartPicRMatrixFacts`, exposes them from `ShapeColorPrefs`.
- **Role:** Environment.
- **Lifecycle:** created before the driver runs; read-only throughout.
- **Connections:** `StratgContext`, `VariationDriver`.
- **594 touchpoint:** none.
- **Common confusion:** facts are **authored** data. Stratgs never modify
  them.
- **Design pattern:** adapter (P11).

---

## 6.5 Referenced values

### `AGHuePattern`, `AGHuePatterns`, `AnchorHueSet` [CODE]

- **Meaning:** `AnchorHueSet` = four user-facing hues (AG1 to AG4).
  `AGHuePattern` = a named `AnchorHueSet`. `AGHuePatterns` = the catalog that
  resolves a name to an `AGHuePattern`.
- **Role:** Referenced values.
- **Lifecycle:** the catalog entries are fixed; looked up at cook time (key
  check) and row run time (555).
- **Connections:** `StratgParam.AGHUE_PATTERN` (NAMED_KEY), 555, 594.
- **594 touchpoint:** 594 produces an `AnchorHueSet` directly with no catalog
  lookup.
- **Common confusion:** these are anchorPatterns, **not** hue patterns
  (Section 2.3).
- **Design pattern:** immutable value object (P1); registry (P3).

### `AGAbstractPattern` [CODE]

- **Meaning:** four code-facing offsets (0 to 35; first is 0; duplicates
  allowed), a cookie-cutter to be **rotated** to an AG1 hue. `rotateTo(HueNumGUI)`
  returns an `AnchorHueSet`.
- **Role:** Referenced value, bound **by value**.
- **Lifecycle:** created at dialog or cook time; read at row run time.
- **Connections:** `StratgSpec` (`bind`), 594, `HueNumGUI`, `AnchorHueSet`.
- **594 touchpoint:** created for 594.
- **Common confusion:** its offsets are **code-facing 0 to 35**; the AG1 hue
  that rotates it is **user-facing 1 to 36**.
- **Design pattern:** immutable value object (P1).

### `FrozenSets` [CODE]

- **Meaning:** a fixed table of frozen sets, indexed by an int
  (`FROZEN_SET`, a `TABLE_KEY`).
- **Role:** Referenced value (table).
- **Lifecycle:** read at cook time (key check) and row run time (031).
- **Connections:** `FreezeShapesStratg`, `FrozenShapesCategory`.
- **594 touchpoint:** none.
- **Common confusion:** the user-selected alternative is the explicit
  `FROZEN_SHAPES` set. Both lead to the same 031 stratg.
- **Design pattern:** lookup table (P3, as a registry of fixed entries).

---

# 7. Worked example: how the 594 stratg was added

Stratg 594 (`SyntheticAGHuePatternAssigner`) was the most recent addition to
the schema. It is a good example because it needed **a new kind of param
value**, which forced a change at **every layer of the schema**. It is also a
good example of what did **not** need to change.

## 7.1 What 594 does

555 gets its four hues from a **named** `AGHuePattern` found in a catalog.
594 needs no catalog entry. Its recipe is a pair:

- an `AGAbstractPattern`: four code-facing offsets (a rotatable
  cookie-cutter, first offset 0)
- an AG1 hue: the user-facing hueNum (1 to 36) where AG1 is placed

At row run time 594 **rotates** the cookie-cutter to the AG1 hue,
producing an `AnchorHueSet`, and writes the hue of each decided AG into the
HUE channel.

Example: offsets `(0, 18, 15, 21)` placed with AG1 at hueNum 1 produce the
`AnchorHueSet` `(1, 19, 16, 22)`.

## 7.2 The decision behind it (D1)

The design discussion considered a separate "930 stratg" that would **create**
an anchorPattern and pass it to 555. The decision (D1) was **not** to do
that. Instead, **the row's `StratgSpec` carries the recipe** (the pair), and one
full stratg, 594, synthesizes the hues itself. Consequences:

- no special carrier for a run-time anchorPattern is needed
- no nested-stratg rules are needed
- the recipe is visible in the spec (a spec you can print and read)

## 7.3 The change, layer by layer

The order below is the "safe order" of Section 4.8.

### Step 1: a new value kind: `ParamKind`

```java
/** An immutable AGAbstractPattern, bound by value (no name or catalog key). */
AG_ABSTRACT_PATTERN
```

Why: no existing kind fits "an object bound by value". `NAMED_KEY` would
need a catalog name, which an abstract anchorPattern does not have.

### Step 2: two new param names: `StratgParam`

```java
ABSTRACT_PATTERN("abstractPattern", ParamKind.AG_ABSTRACT_PATTERN),
FIRST_ANCHOR_HUE("firstAnchorHue", ParamKind.INT)   // user-facing hueNum 1-36
```

The comment on `FIRST_ANCHOR_HUE` records the **meaning** that the schema
cannot express (Section 4.10).

### Step 3: teach `StratgSpec` to store and read the value

```java
public StratgSpec bind(StratgParam param, AGAbstractPattern value) { ... }
public AGAbstractPattern getAbstractPatternParam(StratgParam param) { ... }
```

`bind` follows the same fail-fast checks as its siblings: the param must be
declared by the type and its kind must be `AG_ABSTRACT_PATTERN`. The value
is immutable, so the "bound values never change" rule (Section 3.8) holds.

### Step 4: declare the stratg: `StratgType`

```java
ASSIGN_SYNTHETIC_AG_HUES(594, "594", Phase.HUE,
        EnumSet.of(StratgParam.ABSTRACT_PATTERN, StratgParam.FIRST_ANCHOR_HUE),
        EnumSet.noneOf(StratgParam.class)),
```

Read it as: "stratg 594 is a HUE-phase stratg that requires both params".
Because its id (594) is higher than 555's, it executes before 555. A row
binds one of them, never both.

### Step 5: the executable: `SyntheticAGHuePatternAssigner`

An abridged view of its `execute`:

```java
int firstAnchorHue = params.getIntParam(StratgParam.FIRST_ANCHOR_HUE);
if (firstAnchorHue < 1 || firstAnchorHue > 36) throw new IllegalArgumentException(...);
AnchorHueSet hueSet = params.getAbstractPatternParam(StratgParam.ABSTRACT_PATTERN)
        .rotateTo(HueNumGUI.getHueNumGUIInstance(firstAnchorHue));
...
if (ag.isPresent()) state.setHue(shape, hueSet.anchorHueForAG(ag.get()));
```

Note the **range check lives here**, in `execute`, not in the schema: the
light schema cannot express a numeric range (Section 4.4).

### Step 6: register it: `StratgResolver`

```java
EXECUTABLES.put(StratgType.ASSIGN_SYNTHETIC_AG_HUES, new SyntheticAGHuePatternAssigner());
```

Without this step the engine would throw "unregistered type" at the first
execution.

## 7.4 What was **not** changed (and why)

| Class | Why it did not need to change |
|---|---|
| `PartialGoalSpec` | 594 is HUE phase. A PG3 `PartialGoalSpec` already accepts it. |
| `ArtisticGoalSpec` | It holds `PartialGoalSpec`s and does not care which stratgs they hold. |
| `ColorChangeEngine` | It flattens, sorts by id, resolves and executes. A new id just takes its place in the order. |
| `StratgContext`, `Inputs` | 594 needs nothing beyond its params and `RunState`. |
| `VariationDriver` | Not involved. |
| `BroadCategorySpec`, `BroadCategoryType` | A species that uses 594 does not exist yet. |

This is what a good schema buys you: **extending the vocabulary touched the
schema classes and the one new executable, and nothing else.**

## 7.5 Using 594 in a spec (what a future cook would write)

```java
new PartialGoalSpec(PartialGoalType.PG3).addStratgSpec(
        new StratgSpec(StratgType.ASSIGN_SYNTHETIC_AG_HUES)
                .bind(StratgParam.ABSTRACT_PATTERN, new AGAbstractPattern(0, 18, 15, 21))
                .bind(StratgParam.FIRST_ANCHOR_HUE, 1));
```

Both bindings are **by value** (Section 3.6): the spec is self-contained.

## 7.6 What 594 does **not** yet have

594 exists as a stratg only. No species uses it yet. What would make it
useful is described in Chapter 9: a species cook that binds the pair, a
dialog that produces the pair, and the catalog that lets the user choose
the species.

## 7.7 The tests

- `AGAbstractPatternTest`: validation, rotation and wraparound, equality,
  formatting.
- `SyntheticAGHuePatternAssignerTest`: params, by-value binding and copy
  behavior, resolver registration, hue mapping, wraparound, skipping an
  undecided AG, range failures, and equivalence with 555 for a named set.

Reading tests is a good way to learn a stratg: each test names one fact about
its behavior.

---

# 8. Decisions and results: `RunState`, `Proposal`, `VariationResult`

## 8.1 Specs say what to do. These classes record what was decided.

Chapters 1 to 7 are about **descriptions of intended work** (the specs).
This chapter covers the classes that record **what the work decided**. The
two groups are connected: a finished record keeps a reference back to the
spec that produced it.

```
   SPEC (intention)         RECORD (decision)

   ArtisticGoalSpec   --->  RunState          (evolving, mutable,
   (what to do)             decided layer      one row, live)
                                |
                                |  a nested run records only
                                |  what the inner stratg wrote
                                v
                            Proposal           (immutable partial snapshot
                                                of writes)
                                |
                                |  at the end of the row:
                                v
                            VariationResult    (immutable, finished,
                                                keeps the ArtisticGoalSpec)
```

All three hold the same kind of information: **a value for a (drawObj id,
channel) pair**, where the channel is AG, HUE or OSTDOT.

## 8.2 `RunState`: the evolving record of one row [CODE]

`RunState` is a narrow interface: "the seam stratgs write through". It has:

- **decided-layer reads**: `ag(shape)`, `hue(shape)`, `ostDot(shape)`. Each
  returns an `Optional`. An **empty** `Optional` means **undecided**: no
  stratg has written this slot yet.
- **override layer**: `frozen(shape)` and the `effective...` reads. The
  effective value is the reference (base) value when the drawObj is
  frozen, otherwise the decided value.
- **writes**: `setAG`, `setHue`, `setOstDot`, `setFrozen`. These record
  **decisions**; a stratg never "commits".
- **nested support**: `newScratch(Seed)` creates a throwaway state, and
  `apply(Proposal, scope, channels, coverage)` writes a proposal into this
  state.

Implementations in the source:

| Class | Role |
|---|---|
| `VariationRunState` | the live state for one row. Created in two flavors: `noBase(n)` and `withBase(n, base)`. It also **materializes** the finished `VariationResult`. |
| `RecordingRunState` | wraps another `RunState` and logs the writes (used for nested runs). |
| scratch states | throwaway copies for nested runs, created by `newScratch`. |

The package also contains `ShapeRunState`, `Seed` and `PureCore`, which support
the run-state and nested-run machinery. This document does not describe them
in detail.

**Why `Optional` for undecided?** An empty `Optional` makes "no one decided
this" a normal, visible state. A stratg that depends on an AG assignment can
check for it and skip that drawObj; that is exactly what 555 and 594 do.

**Decided versus effective, once more.** A frozen drawObj's **decided**
values are still recorded; its **effective** color is the reference
coloring's. The `VariationResult` keeps both (Section 8.4).

## 8.3 `Proposal`: a partial snapshot of writes [CODE]

`Proposal` is "an immutable partial map (drawObj id, channel) to value
holding only the entries an inner Stratg actually wrote". Its design rules:

- **Absent means not written**, never a value. The typed accessors
  `ag(shape)`, `hue(shape)`, `ostDot(shape)` return `Optional`.
- **Decided channels only**: AG, HUE, OSTDOT. There is **no flags channel**,
  so a freeze stratg cannot be nested.
- **Values**: `Integer` for AG, `HueNumGUI` for HUE, `ColorPtOstDot` for
  OSTDOT.
- It has useful questions to ask: `has`, `covers(shapes, channels)`,
  `writtenChannels()`, `writtenShapes(channel)`, `isEmpty()`, `size()`.
- It is built with a **builder** (`Proposal.builder().hue(...).build()`), then
  never changes.

How it is used: `NestedRunner.run(inner, seed)` runs the inner stratg on a
scratch state and returns **only what it wrote** as a `Proposal`.
`RunState.apply(proposal, scope, channels, coverage)` then writes it into the
outer state. `Coverage.REQUIRE_FULL` (the default) fails if the proposal
lacks any in-scope (drawObj, channel) entry; `Coverage.ALLOW_PARTIAL` applies
what is there. In both cases an absent entry is **never** written as
"undecided".

Today 594 does not use nesting. `Proposal` is part of the infrastructure that
makes nested stratgs possible.

## 8.4 `VariationResult`: the finished record [CODE]

`VariationResult` is the immutable result of one row. It holds:

- **effectiveColors**: the final effective ostDot for each drawObj (for
  frozen drawObjs, the reference value).
- **decided provenance**: the decided AG, hue and ostDot maps, even for
  frozen drawObjs.
- **frozenShapes**: the freeze flags at materialization time.
- **artGoalSpec**: the `ArtisticGoalSpec` that produced it ("recipe
  identity for provenance").

Because it is already immutable, a `VariationResult` can become the **next
cycle's base** without copying. The bootstrap base is exactly the row-1
`VariationResult`.

## 8.5 The "evolving spec" perspective

It is useful, though a stretch, to see the record classes as an **ongoing
spec of the color decisions** that a species is making. Look at it from the
viewpoint of one drawObj:

```
 ArtisticGoalSpec says:   "assign AG with level 2, then hues from X,
                           then ostDots, then freeze drawObjs A, B"
        |
        v  executing, in id order
 RunState records, drawObj by drawObj, channel by channel:
        AG   : decided (e.g. 3)
        HUE  : decided (e.g. hueNum 19)
        OSTDOT: decided (a ColorPtOstDot)
        frozen flag : set or not set
        |
        v  at the end of the row
 VariationResult keeps:
        effective color, the decided values, the flags, and
        a pointer back to the ArtisticGoalSpec
```

Where the analogy holds:

- Both a spec and a `RunState` are **per-drawObj, per-channel descriptions**
  of color decisions.
- A `Proposal` is a **partial** description (a "what an inner stratg would
  decide"), the way a sparse `BroadCategorySpec` is a partial description of
  the user's intention.
- A `VariationResult` is the **completed description**, and it carries its
  own recipe.

Where the analogy breaks (so do not push it):

- Specs are **inputs** to execution and are not altered by it. `RunState`
  is **mutated** during execution.
- Specs are **serializable and cookable**; `RunState` is a live working area.
- The word "spec" in the code is reserved for the classes named `...Spec`.
  A `Proposal` or `RunState` is **not** a spec; it is a record.

So the clean statement is: **specs say what to decide, records say what has
been decided, and a `VariationResult` links the two.**

## 8.6 Summary table

| Class | Mutable? | Holds | Created by | Lifetime |
|---|---|---|---|---|
| `RunState` (`VariationRunState`) | yes | decided and override layers | engine, per row | one row |
| `Proposal` | no | partial (drawObj, channel) values | `NestedRunner` | one nested call |
| `VariationResult` | no | effective and decided values, flags, `ArtisticGoalSpec` | `VariationRunState.materialize` | kept; may become the base |

---

# 9. Proposed classes and how a future species plugs in

**Everything in this chapter is [DECIDED] or [PROPOSED]. None of it is coded
yet**, except where a sentence says otherwise. Names are working names, and
details may change.

## 9.1 Overview of the proposed classes

| Class | Status | One-line meaning | Section |
|---|---|---|---|
| `CycleKind` | decided (owner and shape agreed) | a declared contract for how a cycle's rows run | 9.2 |
| `VariationCycleSpec` | decided | the cook's output: 12 `ArtisticGoalSpec`s plus a `CycleKind` | 9.3 |
| `VariationGoal` (enum), `variationGoalId` | decided | the species identity, carried inside `BroadCategorySpec` | 9.4 |
| the catalog | decided | the registry of species; the single extension point | 9.4 |
| `VariationGoalCook` (+ per-family abstract base) | decided | the cook interface; one implementation per species | 9.4 |
| role-keyed read-only `Inputs` (D2) | decided | one inputs object that can hold several named reference inputs | 9.5 |
| reference-coloring interface, Template-palette adapter | decided, name open | a small read-only view of a coloring | 9.5 |
| freeze reference role param on 031 (D3) | decided, name/kind open | tells 031 which input to read the frozen colors from | 9.6 |
| `HuepatternAnalyzer`, `AnchorPatternLevel`, `HuePattern` | proposed | dialog-time analysis of the Template's hue pattern | 9.7 |
| `RecipeRow` per-row treatment | proposed | what each row does to the dialog AGHuePattern | 9.8 |

## 9.2 `CycleKind`: the declared contract for a cycle

### What problem it solves

Today `VariationDriver` **sniffs the contents** of the specs to decide how a
cycle behaves (Section 5.4). Content-sniffing couples the driver to recipe
internals and a malformed recipe can silently produce wrong output. The
agreed fix: the **cook declares** the cycle's kind and the **driver
verifies** that the rows obey it. A mislabeled or malformed cycle then fails
loudly at the start.

### History: the old two-value version

The first design had two kinds, tied to the two families then known:

- `BOOTSTRAP_THEN_FREEZE` (the FrozenShapes family): row 1 runs with no base
  and no freeze; rows 2 to 12 run against row 1's result and carry a freeze.
- `INDEPENDENT` (the AGPattern family): no shared base; each row executes
  standalone.

That version is **history only**. It had two flaws that the
`FrozenShapesCookTuneUp` sketch exposed:

1. "Has a bootstrap row" and "has a freeze" are **independent properties**.
   A species can freeze every row with no bootstrap row at all.
2. Tying a kind to a **family** was wrong. A family is a grouping from the
   user's mental model, not an execution contract. Two FrozenShapes species
   need different kinds.

### The three proposed kinds [PROPOSED]

| Kind | Bootstrap row? | Freeze (031) on | Later rows get the bootstrap base? |
|---|---|---|---|
| `BOOTSTRAP_THEN_FREEZE` | yes (row 1) | rows 2 to 12 | yes |
| `INDEPENDENT` | no | no row | no |
| `INDEPENDENT_FREEZE` (new) | no | **all 12 rows** | no |

### Where each known species would fall

| Species | Kind | Status of the species |
|---|---|---|
| `FrozenShapesCookQuadraticVariety` (today's cook, renamed) | `BOOTSTRAP_THEN_FREEZE` | exists as the current cook |
| `FrozenShapesCookTuneUp` | `INDEPENDENT_FREEZE` | sketched |
| `FrozenShapesCookFineTuneKeepEV` | `INDEPENDENT_FREEZE` | outline only |
| `FineTuneCookKeepEV` | `INDEPENDENT` | outline only |
| AGPattern species (for example `AGPatternCookComplemVariety`) | `INDEPENDENT` | partly illustrated |

The species table above is for orientation only. The species themselves are
not fully defined yet.

### Who owns it (decided)

Three jobs hide inside the word "owner":

| Job | Who | Why |
|---|---|---|
| **Define** (the enum and what each constant means) | `CycleKind` itself, a standalone enum in the same package as the other model classes | a neutral type; neither cook nor driver depends on the other |
| **Choose** (this cycle is kind X) | each **species' cook**, once per cycle, through `VariationCycleSpec` | the kind belongs to the species, not the family |
| **Interpret and verify** | `VariationDriver`, by reading data carried by the constant | one general driver with no per-kind branches |

The enum **carries its own contract data**: each constant holds fields
such as "has a bootstrap row" and "freeze rule" (the field names are
illustrative; they are not decided). This is the same design pattern as
`StratgType`, whose constants carry phase and param rules (P4).

**Rejected owners, in one line each:**

- *The family:* family membership must not dictate execution; the table above
  shows one family needing two kinds.
- *The species catalog entry:* it would duplicate what the cook produces and
  could disagree with it.
- *The driver:* the cook would depend on a vocabulary owned by the thing that
  consumes its output.

### Two things `CycleKind` is **not**

- It does **not** say which **reference inputs** rows receive. That is
  `Inputs` (Section 9.5). Kind says how rows run; inputs say what they read.
  A species can use a Template palette **and** a bootstrap base.
- It does **not** by itself make `INDEPENDENT_FREEZE` runnable. Today a
  frozen drawObj read fails when no base exists ("Frozen-flag writes without
  a base would fail at read time", per the `ColorChangeEngine` comment).
  Making `INDEPENDENT_FREEZE` work needs the D2 change in Section 9.5.

## 9.3 `VariationCycleSpec`

The cook's declared output: `VariationCycleSpec { CycleKind kind,
List<ArtisticGoalSpec> specs }`. It replaces today's bare
`List<ArtisticGoalSpec>`. The driver dispatches on `kind` and verifies the
rows.

## 9.4 Species identity, the catalog, and the cook interface

- **`VariationGoal`** (an enum) and the field **`variationGoalId`** inside
  `BroadCategorySpec` identify the species. The spec is self-describing: one
  object carries both the user's selection and its params.
- **The catalog** is the single place a new species is registered. The
  agreed minimum entry is `{variationGoalId, displayName, familyId, cook}`.
- **`VariationGoalCook`** is the interface:
  `VariationCycleSpec cook(BroadCategorySpec)`.
- A **per-family abstract base class** is planned to own param extraction and
  validation and shared row builders; species subclass it and supply the
  recipe table. That is the template method design pattern (P15), and the
  details are open.

Note that the existing `BroadCategoryType` is **not** the species identity: it
has one constant (`FROZEN_SHAPES`) while many species will exist.

## 9.5 Role-keyed `Inputs` (D2)

**The need.** `FrozenShapesCookTuneUp` needs the **Template palette** in every
row. Today's `Inputs` can carry only one thing: the optional bootstrap base.
Squeezing the Template palette into `Inputs.base` was rejected, because it
would block species that need **both** a Template palette and a bootstrap base.

**The decision (D2).** The Template palette arrives through a **role-keyed,
read-only** `Inputs`: a map from a named role (for example "Template
palette", "bootstrap base") to a read-only coloring. The rest of the decision:

- one engine entry point taking an `Inputs`, replacing the two
  `ColorChangeEngine.execute` overloads
- a small read-only **reference-coloring interface**; `VariationResult` already
  has `ostDot`, `ag` and `hue` by drawObj id, so it fits, and a
  **Template-palette adapter** would implement it too
- `VariationRunState` built from "reference given" rather than "base given"
- the driver's validation becomes **per cycle kind**
- `FrozenShapesCategory.buildRow` changes for this species: row 1 gets a
  freeze

**Rejected:** carrying colors by value in 031; Template palette as
`Inputs.base`; Template palette in `RMatrixFacts`.

## 9.6 The freeze reference role on 031 (D3)

Stratg 031 gets a param naming the **role** of the input whose colors the
frozen drawObjs keep. Its name and kind are **not yet defined**. For
`FrozenShapesCookTuneUp` the role is the Template palette. For
`FrozenShapesCookQuadraticVariety`, which today freezes against the bootstrap
base, the corresponding role would be the bootstrap base (this follows from the
current behavior; no species has been specified against the new param yet).

## 9.7 Dialog-time analysis (`FrozenShapesCookTuneUp` only)

These three classes belong to the `FrozenShapesCookTuneUp` sketch and are
**proposed**. Their internal workings are out of scope here.

- `HuePattern`: represents the hue pattern of **any subset** of drawObjs
  (probably three instances: all drawObjs, the frozen set, the unfrozen
  remainder).
- `AnchorPatternLevel`: records the user's "color direction" radio-button
  choice (analogous, complementary or triadic hues for the unfrozen
  remainder) and knows the archetype anchorPatterns per level.
- `HuepatternAnalyzer` (probably a stateless service): decides the best-fit
  anchorPattern for the Template palette's hue pattern, given the frozen set,
  the Template palette and the color direction.

Their output, delivered at the **end of dialog time**, is the pair
`(AGAbstractPattern, AG1 hueNum)`. That is the same pair that stratg 594
takes as its two params.

## 9.8 Per-row treatment (`RecipeRow`)

In the AGPattern species the cook creates, from the dialog's pair, a **dialog
AGHuePattern**. ("Dialog AGHuePattern" is the agreed name for the
`AGHuePattern` the cook creates from the dialog's pair.) The cook then
varies it row by row: each row's recipe says what **treatment** that row
applies. Each row therefore binds its **own** pair
`(AGAbstractPattern, AG1 hueNum)` into its 594 `StratgSpec`.

Example, with the dialog AGHuePattern `(1, 19, 16, 22)`: row 1 may use it
unchanged; row 2 may use `(1, 19, 16, 19)`; row 3 `(1, 19, 22, 22)`; row 4
`(1, 19, 16, 16)`. The set of treatments is a fixed, describable set per
species. The remaining row recipes for these species are not defined yet.

## 9.9 A future species end to end: `FrozenShapesCookTuneUp` [PROPOSED]

This is a **sketch**, shown to illustrate how the classes fit together. It
is not a finished design.

```
 DIALOG TIME
   user has a SmartPic, picks the species, picks a saved Template
   (supplies the Template palette), selects the frozen drawObjs,
   answers the color-direction question
        |
        v   HuepatternAnalyzer + AnchorPatternLevel + HuePattern
   best-fit result = (AGAbstractPattern, AG1 hueNum)
   -> stored in a BroadCategorySpec (variationGoalId = this species)
        |
        v
 COOK TIME   (this species' VariationGoalCook)
   - builds 12 ArtisticGoalSpecs; every row binds the SAME pair into
     its 594 StratgSpec (all 12 rows use the dialog AGHuePattern unchanged)
   - every row carries 031 with the freeze reference role = Template palette
   - declares CycleKind = INDEPENDENT_FREEZE
   -> VariationCycleSpec
        |
        v
 DRIVER TIME
   - verifies INDEPENDENT_FREEZE (no bootstrap row, every row has 031)
   - builds a role-keyed Inputs holding the Template palette
   - runs the 12 rows independently
        |
        v
 ROW RUN TIME
   - 594 synthesizes the hues; 255 decides ostDots; 031 freezes last
   - frozen drawObjs keep their Template palette colors in every row
```

Features of this species that are **decided**: rows are independent; the pair
is fixed at the end of dialog time; row 1 is a **congruity row** (its recipe
seeks maximal congruity with the Template palette) and is **not** a bootstrap
base; the Template palette is not assumed to equal the SmartPic's current
colors.

What is **not yet decided** for this species: the exact recipes of rows 1 to
12 beyond the above, the AG of frozen drawObjs (assumed undefined and not read;
a later discussion), what `BroadCategorySpec` stores beyond the pair, and
whether the user can see or edit the analysis result.

## 9.10 Checklist for adding any new species (the aim, once all this exists)

1. Decide the species' **kind** (`CycleKind`).
2. Decide which **stratgs** the rows use; add any new `StratgType` and
   `StratgParam` with the safe order of Section 4.8.
3. Decide what the **dialog** must bind and add a species dialog.
4. Write the **cook**: extract, validate, build 12 rows, declare the kind.
5. Add a **`VariationGoal`** constant and register the species in the
   **catalog**.
6. Add tests: the cook's rows, the stratgs involved, and the driver's
   verification for the kind.

---

# 10. Design patterns in the spec classes

## 10.1 What a design pattern is

A **design pattern** is a named, reusable solution to a problem that keeps
coming up in program design. It is not a class you copy. It is an idea with a
name, so that programmers can say "this is a registry" and others know what
is meant.

Do not confuse it with the other uses of the word in this project:
**anchorPattern** and **hue pattern** are color ideas, and a "code-flow
pattern" is a way code is organized. In this chapter "design pattern" always
means the programming idea.

Each entry below has four parts: the general idea, where it is in this code,
why it helps here, and the trade-off. The numbers P1 to P15 are the ones used
by the class cards in Chapter 6.

The names are used loosely by working programmers, and a class may fit a
design pattern only partly. Where it fits only partly, that is said.

---

## P1. Immutable value object

- **Idea:** an object whose state never changes after construction, and which
  is equal to another if its values are equal.
- **Here:** `AGAbstractPattern`, `AnchorHueSet`, `AGHuePattern`, `Proposal`,
  `VariationResult`, and every value bound into a `StratgSpec`.
- **Why here:** the same spec may be used at several moments and places
  (Section 3.8). If values could change, one place could silently alter
  another's recipe. Immutable objects can be shared and "copied" freely.
- **Trade-off:** a change means creating a new object. `ArtisticGoalSpec`
  fits only partly: its list is immutable, but the `PartialGoalSpec`s inside it
  are not.

## P2. Builder

- **Idea:** assemble a complex object step by step with a helper, then produce
  the finished object in one `build()` call.
- **Here:** `Proposal.Builder` (`Proposal.builder().hue(...).build()`).
  `build()` copies the entries into unmodifiable maps.
- **Why here:** a `Proposal` has many optional entries and must be immutable.
  A builder lets the entries be added one by one and then locks the result.
- **Trade-off:** an extra class. Note that the fluent chaining of
  `StratgSpec.bind(...)` is **not** a builder; `StratgSpec` itself is
  mutable and `bind` returns `this`.

## P3. Strategy and registry (lookup)

- **Idea (strategy):** several interchangeable behaviors behind one interface,
  chosen at the point of use. **Idea (registry):** a lookup that maps a key to
  an object.
- **Here:** `Stratg` is the strategy interface; 921, 920, 555, 594, 255 and
  031 are the strategies. `StratgResolver` is the registry mapping a
  `StratgType` to its instance. `AGHuePatterns` (name to `AGHuePattern`) and
  `FrozenSets` (index to frozen set) are lookup tables of the same kind.
- **Why here:** the engine does not know which stratgs exist. It sorts specs,
  asks the registry for the behavior and calls `execute`. A new stratg is
  added without changing the engine (Chapter 7).
- **Trade-off:** one indirection; a type with no registered behavior fails only
  when it is run.

## P4. Enum with data

- **Idea:** a Java `enum` whose constants carry fields and are used as a typed
  registry, not just a list of names.
- **Here:** `StratgType` (id, phase, param rules), `StratgParam` (name, kind),
  `PartialGoalType` (phase), `BroadCategoryType` (external id). The proposed
  `CycleKind` and `VariationGoal` follow the same design pattern.
- **Why here:** the constants are fixed at compile time, comparison is by
  `==`, `EnumSet` and `EnumMap` are fast, and the data lives next to the name.
  This is how the light schema (Chapter 4) is written down.
- **Trade-off:** adding a constant means editing the enum and recompiling,
  which is exactly the controlled-extension property wanted.

## P5. Typed parameter bag

- **Idea:** a named collection of values, where each name has a declared kind.
- **Here:** `StratgSpec` (a map from `StratgParam` to value, with typed
  getters such as `getIntParam`).
- **Why here:** different stratgs need different params. A bag avoids a new
  constructor for every stratg, and the declared kinds keep it checkable.
- **Trade-off:** checks happen at run time (bind time), not compile time. A
  wrong param name is an exception, not a compiler error.

## P6. Sparse template with defensive copy

- **Idea:** a half-filled object that later code completes, and a copy
  operation so the completion cannot disturb the original.
- **Here:** `BroadCategorySpec` (user choices bound, row details open) and
  its `copyForCooking()`, which copies the member goals and their
  `StratgSpec`s.
- **Why here:** the cook should never alter the user's recorded choices.
- **Trade-off:** the copy costs a little; the object must be mutable while it
  is being filled.

## P7. `Optional` instead of null

- **Idea:** make "no value" an explicit, visible case.
- **Here:** `RunState.ag/hue/ostDot` (empty means undecided), `Proposal`
  accessors (empty means not written), `Inputs.base()` (empty means no base).
- **Why here:** "undecided", "not written" and "no base" are ordinary states in
  this engine. They must not look like values.
- **Trade-off:** callers must handle the empty case. That is the point.

## P8. Fail fast

- **Idea:** report a mistake at the earliest point, not later.
- **Here:** `bind` rejects an undeclared param or the wrong value kind;
  `addStratgSpec` rejects a wrong-phase stratg; the cook checks names and
  table keys with `AGHuePatterns.get` and `FrozenSets.get`; the engine
  refuses an open `StratgSpec`; the driver rejects a malformed cycle.
- **Why here:** a mistake found at cook time names the problem. The same
  mistake found in row 9 is a mystery.
- **Trade-off:** more checking code; the checks must be kept in step with the
  schema.

## P9. Context object

- **Idea:** pass a single object that bundles the surroundings a function may
  use, instead of a growing list of arguments.
- **Here:** `StratgContext` (facts, run state, inputs, nested runner) and
  `Inputs`. The code comments say so: "the context object pattern keeps the
  extension point open without new signatures".
- **Why here:** `Stratg.execute(ctx, params)` keeps one stable signature even
  as new inputs are added.
- **Trade-off:** a context can become a **kitchen sink**, so inputs are added
  only deliberately (the class comment warns of this).

## P10. Decorator

- **Idea:** wrap an object in another with the same interface, adding
  behavior around the calls.
- **Here:** `RecordingRunState` wraps a `RunState` and records the writes
  (used so a nested run's writes can be harvested into a `Proposal`).
- **Why here:** the recorded behavior is added without changing any stratg.
- **Trade-off:** the wrapper must forward every call correctly.

## P11. Adapter

- **Idea:** make one interface look like another.
- **Here:** `SmartPicRMatrixFacts` exposes the per-drawObj authored data
  (held in `ShapeColorPrefs`) through the `RMatrixFacts` interface. A planned
  Template-palette adapter would expose a Template palette as a read-only
  coloring.
- **Why here:** the engine depends on a small interface, not on the app's
  larger data classes.
- **Trade-off:** one more class to maintain per source of facts.

## P12. Factory

- **Idea:** a class whose job is to build other objects.
- **Here:** the cook (`FrozenShapesCategory`). Its class comment calls the
  category "a factory that produces ... fully-specified `ArtisticGoalSpec`s".
- **Why here:** it separates building the recipes from running them; the cook
  "runs nothing".
- **Trade-off:** the cook must know the recipe table; each species needs its
  own.

## P13. Narrow interface

- **Idea:** give a client only the few operations it needs.
- **Here:** `RunState` ("the narrow seam Stratgs write through") and
  `NestedRunner` (one method, `run`).
- **Why here:** a stratg can write decisions but cannot commit or reach other
  internals. It keeps stratgs simple and testable.
- **Trade-off:** adding a capability means widening the interface
  deliberately.

## P14. Containment hierarchy (a loose cousin of Composite)

- **Idea:** objects that contain other objects, forming a tree.
- **Here:** `BroadCategorySpec` contains `PartialGoalSpec`s, which contain
  `StratgSpec`s. `ArtisticGoalSpec` also contains `PartialGoalSpec`s.
- **Why here:** the user's goal is naturally layered: category, slice, stratg.
- **Trade-off, and an important distinction:** this is **not** the classic
  Composite design pattern, because the levels have different classes and
  different methods rather than one shared interface. "Containment hierarchy"
  is the accurate description.

## P15. Template method [PROPOSED]

- **Idea:** a base class fixes the order of the steps of a procedure and lets
  subclasses fill in some of the steps.
- **Here (planned):** a per-family abstract base for cooks owns extraction,
  validation and shared row building, and species subclasses supply the recipe
  table.
- **Why here:** all cooks in a family share the same checks and structure;
  only the recipe differs.
- **Trade-off:** inheritance couples species to the base. The agreed
  position is that families are mental-model groupings and that the
  family's execution contract stays weak, so any base class must stay thin.

## 10.2 How several design patterns combine

```
   StratgType (P4) --declares--> StratgParam (P4) --has--> ParamKind (P4)
        |                              ^
        | schema for                   | keys
        v                              |
   StratgSpec (P5, P8) ---------- holds values (P1)
        |
        | resolved by type
        v
   StratgResolver (P3) ---> Stratg executable (P3)
                                 |
                        uses     v
                     StratgContext (P9) --> RunState (P13, P7)
```

## 10.3 Warning signs the code itself names

- **Context becoming a kitchen sink** (`StratgContext`): handled by adding
  inputs only deliberately.
- **Content-sniffing** (today's `VariationDriver`): deriving behavior from the
  contents of objects it does not own. The proposed `CycleKind` replaces it.
- **Meaning not captured by the type** (hueNum conventions): handled only by
  comments, tests and vocabulary.

---

# 11. Pitfalls and FAQ

## 11.1 Look-alike names

| Looks like | But | Because |
|---|---|---|
| `Stratg`, `StratgSpec`, `StratgType` | different things | behavior, data and schema |
| `BroadCategorySpec`, `ArtisticGoalSpec` | different roles | one sparse template for the dialog versus one finished recipe per row |
| `BroadCategoryType`, `VariationGoal` | different roles | a category identifier versus the species identity (proposed) |
| hue pattern, anchorPattern | different ideas | occupied hues versus four AG central hues |
| `AGHuePattern`, `AGAbstractPattern` | different classes | a named `AnchorHueSet` versus rotatable offsets |
| Template palette, bootstrap base | different inputs | a saved Template's palette versus the row-1 result |
| bootstrap base, congruity row | different ideas | a result consumed by later rows versus a row whose recipe seeks congruity |
| user-facing hueNum, code-facing hueNum | 1 to 36 versus 0 to 35 | `FIRST_ANCHOR_HUE` is user-facing, `AGAbstractPattern` offsets are code-facing |
| `id`, `externalId` | order versus stable saved form | the id sorts; the external id is saved |

## 11.2 Common mistakes

1. **Reading the order of stratgs in a `PartialGoalSpec` as the execution
   order.** Execution order is by stratg id, highest first.
2. **Assuming "fully specified" means "valid".** It means only that required
   params are bound.
3. **Binding a name that does not exist.** It fails at cook time, not row run
   time. That is intended.
4. **Putting both 594 and 555 into a row.** A row binds one or the other.
5. **Assuming AG and hue stratgs can see the frozen flags of the current row.**
   They run before 031.
6. **Assuming the Template palette equals the SmartPic's current colors.**
   Often true, never assumed.
7. **Assuming a family implies an anchorPattern.** FrozenShapes is defined only
   by having a frozen set. A palette-based FrozenShapes species uses no
   anchorPattern.
8. **Assuming a species consumes the bootstrap base.** It consumes it only if
   its kind and recipe say so.
9. **Adding a `StratgType` without registering an executable.** It fails at
   the first execution.
10. **Using a user-facing hue where a code-facing hue is expected, or the other
    way round.** A user-facing 0 does not exist.
11. **Calling a moment "run-time".** Say dialog time, cook time, driver time
    or row run time.

## 11.3 FAQ

**Why is a spec a data object and not a method call?** So the recipe can be
built, inspected, copied, compared, tested and (in principle) saved before any
color is computed (Section 3.3).

**Why are `BroadCategorySpec` and `StratgSpec` mutable if immutability is
good?** They are filled in step by step. Values placed **into** them are
immutable, and `copyForCooking()` protects the original.

**Where do I add a new param?** Follow the safe order of Section 4.8.

**Why does 594 need no catalog entry?** Its recipe is bound by value (the
`AGAbstractPattern` and the AG1 hue), so nothing needs to be looked up.

**Why is the freeze stratg last?** Freeze reinstates reference colors on top of
what the other stratgs decided; it is an override. Stratgs that run before it
cannot see its flags.

**Can a stratg run another stratg?** Yes, through `ctx.nested()`, which returns
only what the inner stratg wrote, as a `Proposal`. Freeze cannot be nested
because flags are not harvestable.

**What is a "species" in code today?** Today there is one cook
(`FrozenShapesCategory`) and one `BroadCategoryType`. A species as a first-class
object (`VariationGoal`, catalog, `VariationGoalCook`) is proposed.

**Is `INDEPENDENT_FREEZE` coded?** No. It is proposed. Section 9.2 explains
what else it needs.

---

# 12. Status appendix

## 12.1 What exists today

| Item | Status |
|---|---|
| `BroadCategorySpec`, `PartialGoalSpec`, `ArtisticGoalSpec`, `StratgSpec` | [CODE] |
| `BroadCategoryType` (one constant), `PartialGoalType`, `Phase`, `Channel`, `StratgType`, `StratgParam`, `ParamKind` | [CODE] |
| `Stratg`, `StratgResolver`, stratgs 921, 920, 555, 255, 031 | [CODE] |
| stratg 594 (`SyntheticAGHuePatternAssigner`), `AGAbstractPattern`, new param kind and params | [CODE] |
| `FrozenShapesCategory` (the one cook), `VariationDriver`, `ColorChangeEngine` | [CODE] |
| `StratgContext`, `Inputs` (base only), `NestedRunner`, `RMatrixFacts` | [CODE] |
| `RunState`, `VariationRunState`, `RecordingRunState`, `Proposal`, `VariationResult` | [CODE] |
| `VariationPaletteExtractor.runCleanCycle` with raw arguments | [CODE] |

## 12.2 Agreed but not coded [DECIDED]

| Item | Notes |
|---|---|
| `VariationCycleSpec` and `CycleKind` | three kinds; enum carries its own contract data; kind chosen by the species' cook; driver verifies |
| `INDEPENDENT_FREEZE` | name accepted |
| `VariationGoal`, `variationGoalId`, the catalog | minimum entry `{variationGoalId, displayName, familyId, cook}` |
| `VariationGoalCook` and the per-family abstract base | details open |
| `runCleanCycle(BroadCategorySpec, RMatrixFacts)` as the one path | raw-argument overloads to be deleted |
| role-keyed read-only `Inputs` (D2) | needed for the Template palette |
| freeze reference role as a param of 031 (D3) | name and kind open |
| row `StratgSpec` carries the pair `(AGAbstractPattern, AG1 hueNum)` (D1) | implemented as 594 |

## 12.3 Proposed or sketched only [PROPOSED]

| Item | Notes |
|---|---|
| `HuepatternAnalyzer`, `AnchorPatternLevel`, `HuePattern` | for `FrozenShapesCookTuneUp`; internals out of scope |
| per-row treatment (`RecipeRow`) for AGPattern species | row recipes not defined beyond examples |
| species such as `FrozenShapesCookTuneUp`, `FrozenShapesCookFineTuneKeepEV`, `FineTuneCookKeepEV`, `HopskotchPalettesCook`, the AGPattern species | unevenly defined; a species taxonomy document is deliberately postponed |
| species chooser window and dialog | outside this document |

## 12.4 Open questions that touch this document

- name and kind of the 031 freeze reference role param
- the interface name for read-only reference colorings
- the mechanism for passing a cook-time object (deferred)
- the exact field names of the `CycleKind` contract data
- the AG of frozen drawObjs (assumed undefined; later discussion)
- what `BroadCategorySpec` stores for species that use the dialog's pair
- whether the user can see or edit the analyzer's result

## 12.5 Wording in older documents that this document supersedes

The design document `112926_v0M_SWE-2_VariationGoal_architecture_Design_prelim1`
describes a family as "a contract (`CycleKind`) + a uniform input
vocabulary", and the design documents describe `CycleKind` as two values tied
to families. Both are superseded by Section 9.2: the kind belongs to the
species, there are three kinds, and a family is a mental-model grouping.

---

# 13. Glossary

Terms are in alphabetical order. A term in **bold** inside an entry has its own
entry.

- **AG**: one of four groups numbered 1 to 4 in an anchorPattern.
- **AG assignment**: the mapping from each drawObj to an **AG** number 1 to 4,
  held in the AG channel of **RunState**.
- **AG central hue**: the hueNum at which an **anchorPattern** places an AG.
- **AGAbstractPattern**: four code-facing offsets (0 to 35; first is 0),
  rotated to an AG1 hue to produce an **AnchorHueSet**.
- **AGHuePattern**: a named **AnchorHueSet**; the name is its identity.
- **AnchorHueSet**: exactly four user-facing hueNums (1 to 36), AG1 to AG4.
- **anchorPattern**: exactly four hueNums (duplicates allowed): the central hues
  of AG1 to AG4. A way of creating or analyzing a **hue pattern**.
- **ArtisticGoalSpec**: the goal for one variation (one row). Not a species.
- **base, bootstrap base**: a row-1 **VariationResult** consumed by later rows.
- **bind**: connect a param name to a value or key inside a spec.
- **bound / open**: a param with a value in the spec / a declared param with no
  value yet.
- **BroadCategorySpec**: the sparse template holding the user's dialog choices.
- **BroadCategoryType**: the category identifier (today only `FROZEN_SHAPES`).
- **catalog**: the registry of species (proposed).
- **Channel**: AG, HUE or OSTDOT, the three decided channels.
- **code-facing hueNum**: 0 to 35, used in circular arithmetic and in
  **AGAbstractPattern** offsets.
- **congruity row**: a row whose recipe seeks maximal congruity with the
  **Template palette**; not a **bootstrap base**.
- **context object**: `StratgContext`, bundling what a stratg may touch besides
  its params.
- **cook**: the code that turns a **BroadCategorySpec** into 12
  **ArtisticGoalSpec**s; also the class implementing a species.
- **cook time**: the moment the cook builds the 12 row recipes.
- **CycleKind**: the declared contract for how a cycle's rows run (proposed:
  `BOOTSTRAP_THEN_FREEZE`, `INDEPENDENT`, `INDEPENDENT_FREEZE`).
- **decided / effective**: the value stratgs wrote / the value after applying
  the freeze override.
- **declared**: a param that a **StratgType** lists as required or optional.
- **dialog AGHuePattern**: the **AGHuePattern** the cook creates from the
  dialog's pair `(AGAbstractPattern, AG1 hueNum)`.
- **dialog time**: the moment the user's choices are recorded.
- **drawObj id**: the per-drawObj index (the code often says "shape").
- **driver time**: the moment the driver sequences the 12 rows.
- **executable**: a registered **Stratg** implementation.
- **fail fast**: report a mistake at the earliest point.
- **family**: a grouping of species following the user's mental model; not a
  class hierarchy and not an execution contract.
- **frozen / override**: drawObjs whose colors come from a reference coloring
  (stratg 031).
- **fully specified**: every required param of a **StratgSpec** is bound.
- **hue pattern**: the collection of occupied hues (1 to 36 members).
- **immutable**: cannot change after construction.
- **Inputs**: the run-level inputs in the context; today only the optional base.
- **KeepEV**: keep equal RGB luminance (in species names).
- **ParamKind**: the value-kind tag of a **StratgParam**.
- **PartialGoalSpec**: a slice of a goal for one phase; holds **StratgSpec**s.
- **PartialGoalType**: PG2 (AG), PG3 (HUE), PG4 (COLOR), PG1A (OVERRIDE).
- **Phase**: the stage of a row: PRE, AG, HUE, COLOR, OVERRIDE, POST.
- **Proposal**: an immutable partial map of (drawObj id, channel) to value,
  holding only what an inner stratg wrote.
- **record**: a class that holds what was decided (**RunState**, **Proposal**,
  **VariationResult**), as opposed to a **spec**.
- **resolve**: turn a key (name, table index, or **StratgType**) into the
  thing it names.
- **RMatrixFacts**: read-only authored per-drawObj facts.
- **row run time**: the moment the engine executes one row's stratgs.
- **RunState**: the narrow interface stratgs write decisions through.
- **schema**: a description of the shape data may have; here a light schema of
  enums and sets.
- **spec**: a data object that describes work without doing it; always name its
  class.
- **species**: one selectable **VariationGoal**.
- **spread**: a future mechanism letting a drawObj's hue lie near its AG's
  central hue.
- **Stratg**: an executable unit of color decisions, identified by a numeric id.
- **StratgParam**: a named param key with a **ParamKind**.
- **StratgSpec**: one stratg plus its bound params.
- **StratgType**: the schema entry for a stratg: id, phase and param rules.
- **Template**: a saved, named palette arrangement for a SmartPic.
- **Template palette**: the palette of the chosen **Template**; not assumed to
  equal the SmartPic's current colors.
- **user-facing hueNum**: 1 to 36, as the user sees it.
- **VariationCycleSpec**: the cook's output: 12 **ArtisticGoalSpec**s plus a
  **CycleKind** (proposed).
- **VariationGoal**: what the user selects; one species.
- **VariationResult**: the immutable result of one row, keeping its
  **ArtisticGoalSpec**.
