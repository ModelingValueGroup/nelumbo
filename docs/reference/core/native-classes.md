# Native classes — the catalogue

> **Level:** Java core. Always present, nothing to import.

Every pattern in the standard library that needs Java backing is bound to a class under `src/main/java/org/modelingvalue/nelumbo/`. This page catalogues the shipped native classes, grouped by structural role, with a note on what each one does and how it returns its results.

Read this alongside [`native-api.md`](native-api.md) (which describes the API surface) and [`../guides/native-cookbook.md`](../../guides/native-cookbook.md) (which walks through implementing new ones). This page is the "what's already there" reference.

---

## Package layout

```text
org.modelingvalue.nelumbo.*           base classes and engine
    Node                              base class for AST nodes (values)
    Predicate           (in .logic)   base class for Boolean-producing natives
    CompoundPredicate   (in .logic)   predicate holding sub-predicates
    BinaryPredicate     (in .logic)   two-argument predicate with reduction logic
    Quantifier          (in .logic)   base for E[] and A[]
    InferContext, InferResult         context and result types for infer()

org.modelingvalue.nelumbo.lang        top-level statement forms declared by lang.nl
    Import, Type, Variable, Functor, Transform, Namespace, Parenthesized

org.modelingvalue.nelumbo.patterns    pattern meta-grammar declared by lang.nl
    TokenTextPattern, AlternationPattern, RepetitionPattern,
    OptionalPattern, SequencePattern, NodeTypePattern

org.modelingvalue.nelumbo.logic       Boolean, connectives, quantifiers, equality,
                                       plus the fact/<=>/? statement forms
    NBoolean, Not, And, Or, NIs, Equal, Lambda, ExistentialQuantifier,
    UniversalQuantifier, Fact, Rule, Query

org.modelingvalue.nelumbo.integers    integer arithmetic
    NInteger, Integers

org.modelingvalue.nelumbo.rationals   exact rational arithmetic
    Rational, Rationals

org.modelingvalue.nelumbo.strings     string operations
    NString, Strings

org.modelingvalue.nelumbo.collections container literals + set-builder + operations
    NSet, NList, BuildSet, Collections

org.modelingvalue.nelumbo.datetime    ISO 8601 dates, times, date-times, durations
    NDate, NTime, NDateTime, NPeriod, Add, Multiply,
    GreaterThan, IsoDuration
```

The `lang` and `patterns` packages are the natives that back the patterns declared in `lang.nl`. They implement the bootstrap layer — without them, the hand-coded parser could read `lang.nl` but no `@`-bound class would exist to handle the patterns it declares.

---

## Roles

Shipped natives fall into five structural roles. Reading this classification first makes the per-class notes below easier to follow.

| Role | Base class | What it does | Example |
|---|---|---|---|
| **Constant / literal** | `Node` (or `Predicate` for `NBoolean`) | Parses a source literal into a value object | `NInteger`, `NString`, `Rational`, `NBoolean` |
| **Three-arg functional relation** | `Predicate` | Relation with one output and one or more inputs; binds the missing one | `Integers#add`/`#mult`, `Rationals#iir`, `Strings#string_concat`/`#integer_string` |
| **Comparison predicate** | `Predicate` | Two-arg relation that decides true/false when both sides are known | `Integers#gt` / `Rationals#gt`, `datetime.GreaterThan`, `Equal`, `Strings#string_length` |
| **Logical connective** | `BinaryPredicate` / `CompoundPredicate` | Combines sub-predicate results according to a truth table | `And`, `Or`, `Not` |
| **Quantifier** | `Quantifier` (extends `CompoundPredicate`) | Evaluates a lambda body under many bindings and aggregates | `ExistentialQuantifier`, `UniversalQuantifier`, `BuildSet` |
| **Container** | `Node` | Literal collection of elements | `NSet`, `NList` |

---

## `org.modelingvalue.nelumbo.logic`

### `NBoolean`

- Backs: `Boolean ::= true, false, unknown`
- Role: constant
- Value: a `Boolean` field (`true`, `false`, or `null` for `unknown`)
- Notes: singletons `TRUE`, `FALSE`, `UNKNOWN` are maintained as static fields and reused by connectives to produce compact results. The `infer` method returns `factCC()` / `falsehoodCC()` / `unknown()` based on the stored value.

### `Not`

- Backs: `! <Boolean>`
- Role: logical connective (unary)
- Base: `CompoundPredicate`
- Strategy: inspects the sub-predicate's result. If the sub is `isTrueCC()`, returns `NBoolean.FALSE.result()`. If `isFalseCC()`, returns `NBoolean.TRUE.result()`. Otherwise returns `predResult.flipComplete()` — swap the facts and falsehoods, and swap their closure flags. This is the formal three-valued negation.

### `And`, `Or`

- Back: `<Boolean> & <Boolean>` and `<Boolean> | <Boolean>`
- Role: logical connective (binary)
- Base: `BinaryPredicate`
- Strategy: each overrides four short-circuit predicates: `isTrue(one, i)`, `isFalse(one, i)`, `isTrue(pair)`, `isFalse(pair)`, plus `isLeft(pair)` and `isRight(pair)` for reduction.
  - `And`: returns `false` (reduced) if one operand is `isFalseCC()`; returns `true` only when both operands are `isTrueCC()`; reduces to the other operand when one is `isTrueCC()`.
  - `Or`: mirror image. Returns `true` if one operand is `isTrueCC()`; returns `false` only when both are `isFalseCC()`; reduces to the other operand when one is `isFalseCC()`.
- This is where the non-pessimistic three-valued behaviour of `unknown & false = false` and `unknown | true = true` is implemented.

### `NIs`

- Backs: `Boolean ::= <one Object> = <one Object> #30`
- Role: comparison predicate (public)
- Strategy: the general-purpose equality native. Handles equality between any two `Object` values, including variables and partially-bound expressions. Returns `factCC()` / `falsehoodCC()` when both sides are fully ground, and partial-information results otherwise.

### `Equal`

- Backs: `private Boolean ::= eq(<Literal>, <Literal>)`
- Role: comparison predicate (private — used only via the rules `l1 = l2 <=> eq(l1, l2)` inside `logic.nl`)
- Strategy: structural equality over literal `Node`s. Returns `factCC()` if both sides unify exactly, `falsehoodCC()` if they provably disagree.
- The `eq` predicate is the leaf primitive for comparing two `Literal` values; `NIs` builds on it for the general `Object`-equality case.

### `Lambda`

- Backs: all six `LambdaN<A1,…,AN,R> ::= [<{Variable,A1}>,…](<R#0>)` functors (N = 1…6) in `logic.nl`
- Role: container constant (an AST node that is data for other natives)
- Value: the list of bound `Variable`s plus the body expression. The body is not evaluated when the lambda is constructed; natives evaluate it on demand.
- API for natives: `localVars()` and `expression()` expose the parts; `test(Object… vals)` binds the variables to the given values and asks the reasoner whether the (Boolean) body is definitely true; `apply(Object… vals)` solves `body = r` for a fresh result variable and returns the value (or `null` when there is no definite single answer). Both record an *incomplete result* in the inference context when the reasoner could not decide, so the calling native can propagate it (`hasIncompleteResult()` / `incompleteResult()`). See [`lambdas.md`](../logic/lambdas.md).
- Users: the quantifiers (via their constructors), `BuildSet`, and `Collections#setFilter`/`listFilter`/`map`/`sort`.

### `ExistentialQuantifier`, `UniversalQuantifier`

- Back: `E<Lambda<Boolean>>` and `A<Lambda<Boolean>>` — the keyword followed by a [`Lambda`](#lambda), so `E[x,y](p)` is `E` plus a two-variable lambda
- Role: quantifier
- Base: `Quantifier` extends `CompoundPredicate`
- Strategy: evaluate the body under the current binding, then **strip the local variables** from each resulting binding and aggregate:
  - `ExistentialQuantifier` adds each body-fact to the facts side (with locals removed); body-falsehoods go to the falsehoods side unless they are already on the facts side (an existential witness overrides a matching falsehood).
  - `UniversalQuantifier` is the mirror: body-falsehoods go to the falsehoods side; body-facts go to the facts side unless they match a falsehood (a universal counterexample overrides a matching fact).
- Completeness is conservative: if the body's corresponding side was incomplete, the quantifier's side is marked incomplete.

---

## `org.modelingvalue.nelumbo.integers`

### `NInteger`

- Backs: `Integer ::= <NUMBER>`
- Role: constant
- Value: `BigInteger`
- Notes: parses decimal (`123`) and base-N (`36#xyz`) literals via the `#` separator. Values large enough to exceed `Long` range print in base 36.

### `Integers`

One class hosts all three integer primitives as `@NelumboMethod`s: `add`, `mult`, and `gt`.

- **`add`** — backs `private Boolean ::= add(<Integer>, <Integer>, <Integer>)`. Three-arg functional relation: if all three are bound, verify and return `factCC`/`falsehoodCC`; if two are bound, compute and return `set(i, computed).factCI()`; if more than one is unbound, return `unknown()`. The stdlib uses this single method for both addition and subtraction by the rule rewrite `a - b = c <=> add(c, b, a)`.
- **`mult`** — backs `private Boolean ::= mult(<Integer>, <Integer>, <Integer>)`. As `add`, with one extra subtlety for division. When the product is bound and a factor is bound, use `divideAndRemainder`: if the remainder is zero, return `set(other, quotient).factCI()`; otherwise return `falsehoodCI()` (no integer completes the equation). This is how `21 / 10 = a` yields `[]` on the facts side.
- **`gt`** — backs the private helper functor `gt(<Integer>, <Integer>)`, reached from the `>` operator via the rule `a>b <=> gt(a,b)` (`<`, `<=`, `>=` derive from it in `integers.nl`). Comparison predicate: when both sides are bound, compare and return `factCC()` or `falsehoodCC()`; when only one side is bound, use `set(i, get(1-i)).falsehoodsII()` — which records the specific falsehood "`x > x`" with both sides open, contributing partial information without overclaiming. (The named-helper indirection is what lets the comparison be a `@NelumboMethod`; an operator functor's name cannot bind one.)

---

## `org.modelingvalue.nelumbo.rationals`

### `Rational`

- Backs: `Rational ::= <(> - <)?> <[> <NUMBER> . <NUMBER> <]>`
- Role: constant
- Value: two `BigInteger`s — numerator and denominator, stored in reduced form via `gcd`.
- Notes: `Rational.of(num, den)` normalises. The `toString` method prints a decimal form with two fractional digits.

### `Rationals`

One class hosts the rational primitives as `@NelumboMethod`s: `add`, `mult`, `gt`, and `iir`.

- **`add`, `mult`** — back `private Boolean ::= add(...)` and `mult(...)` over `Rational`. Same three-way pattern as the integer versions, but the arithmetic goes via numerator-denominator crossed-multiplication. Both construct results with `Rational.of(num, den)` (which normalises).
- **`gt`** — backs the private helper `gt(<Rational>, <Rational>)`, reached from `>` via `a>b <=> gt(a,b)`. Cross-multiply before comparing: `ln*rd > rn*ld` iff `l > r` when both are positive-denominator rationals. Same `set(i, ...).falsehoodsII()` partial-falsehood strategy as the integer comparison.
- **`iir`** — backs `private Boolean ::= iir(<Integer>, <Integer>, <Rational>)`. The conversion bridge between integers and rationals (an unusual signature: two integers and a rational), used by `r(x)` and `r(x/y)` at the language level. When both integers are bound, construct the rational and either verify or bind the output. When the rational is bound and both integers are unbound, split it into numerator and denominator (this is how `r(x/y) = 0.5` binds `x, y`). When exactly one integer and the rational are bound, solve the missing integer by the cross-multiplication `in*rd == rn*id` (with a divisibility check — `falsehoodCI()` when no integer fits).

---

## `org.modelingvalue.nelumbo.strings`

### `NString`

- Backs: `String ::= <STRING>`
- Role: constant
- Value: Java `String`, with surrounding double quotes stripped on parse and re-added on print.

### `Strings`

One class hosts all three string primitives as `@NelumboMethod`s: `string_concat`, `string_length`, and `integer_string`.

- **`string_concat`** — backs `private Boolean ::= string_concat(<String>, <String>, <String>)`. Three-arg functional relation: all three bound, verify; two bound with the sum unbound, concatenate and return `set(2, ...).factCI()`. The clever cases are when the **sum and one addend** are bound: use `startsWith` / `endsWith` to compute the missing addend, or return `falsehoodCI()` if no addend completes the equation. This is what makes `a + "bar" = "foobar"` produce `(a="foo")` — the native splits "foobar" at the known suffix.
- **`string_length`** — backs `private Boolean ::= string_length(<String>, <Integer>)`. Two-arg relation whose output is the integer length: when the string is bound, compute its length and either verify the supplied integer or bind it. When only the integer is bound, return `unknown()` — the relation cannot enumerate all strings of a given length.
- **`integer_string`** — backs `private Boolean ::= integer_string(<Integer>, <String>)`. The `Integer <-> String` conversion bridge, used by both `int(...)` and `str(...)`. Parses the string as a `BigInteger` via `Integer.parseInt` (note: the current implementation uses the fixed-width `int` parser, which limits the range on the parse side). Handles `NumberFormatException` by returning `falsehoodCC()` (if the integer was also supplied) or `falsehoodCI()` (if not). The reverse direction formats an integer with `BigInteger.toString()` into the canonical decimal form.

---

## `org.modelingvalue.nelumbo.collections`

### `NSet`

- Backs: `Set<E> ::= { <(> <(> <E> <|> .. <)> <,> , <)*> }`
- Role: container constant
- Value: two args, the internal immutable `Set<T>` and a `Boolean` completeness flag (`complete()`). The `@NelumboConstructor` receives the parsed items; a `..` among them is removed and clears the flag. `args()` appends `".."` for an open set and `toString` renders it as `{1,2,..}`.

### `NList`

- Backs: `List<E> ::= [ <(> <(> <E> <|> .. <)> <,> , <)*> ]`
- Role: container constant
- Value: like `NSet`: the internal immutable `List<T>` plus the completeness flag (shared base class `NCollection`).
- Notes: `NList` supports an `elementsFlattened()` helper that recursively unwraps nested `NList` values. This is useful when a parse produces a tree of concatenated list fragments that you want to flatten.

### `BuildSet`

- Backs: `private Boolean ::= build(<Lambda1<E,Boolean>>, <Set<E>>)`, reached from the set-builder literal `{[e](c)}` through the rule `{leb} = s <=> build(leb, s)` (the `{ <Lambda1<E,Boolean>> }` pattern itself has no native; the former `SetBuilder` class is gone)
- Role: quantifier (extends `Quantifier`, like `ExistentialQuantifier`/`UniversalQuantifier`)
- Strategy:
  - **Aggregation:** evaluates the condition under every binding of the local element variable, then **strips** that variable and aggregates. Each group of facts sharing the rest of the binding produces one fact whose result slot is an `NSet` of the witnessing values; each falsehood produces an open singleton `NSet` of its non-member value on the falsehoods side.
  - **Validation:** the given result constrains every computed set with three-valued `same`: decided equality and difference produce facts and falsehoods, while an undecided comparison leaves both sides incomplete. An open singleton falsehood is a non-member constraint, so a given set that certainly contains its value is false even when the computed set is open.
  - **Completeness:** the condition facts' completeness becomes the set's own flag rather than the result's: incomplete facts give an open set (an open `{..}` when there are none), and a decided facts side is reported complete. For example, `{[i](|i|=10)}` yields `[(s={-10,10})][(s={0,..}),..]` — the two solutions as a fact, every set containing `0` as a falsehood, `..` for the open remainder — and a builder over open facts yields one open set such as `[(s={Juliana,..})][..]`.

### `Collections`

- Backs: the algebraic operations — `size` (`|c|`), `index` (`at i in l`), `firstIndex`/`lastIndex` (`e first index l`, `e last index l`), `first`/`last` (`first in l`, `last in l`), `elementOf` (`e in s`), `properSubset` (`<`, `>`), `subset` (`<=`, `>=`), `intersection` (`&&`), `union` (`||`), `diff` (`-`), `concat` (`+`) and `set` (`set e at i in l`) — and the lambda-based higher-order operations `setFilter`/`listFilter` (`where`), `map` and `sort`.
- Role: predicate (one `@NelumboMethod` per operation)
- Strategy: each method is **relational** — it computes the missing slot or checks a supplied one, returning a fact/falsehood accordingly. Computed collections carry a completeness flag derived from the operands (union, concatenation: open if either is; intersection: closed if both are, or if the open operand lists every element of the closed one; difference: `{..}` when the subtrahend is open; `where`/`map`/`sort`: as the input), and `elementOf` answers unknown instead of false for a non-member of an open set. `size` and `elementOf` accept either a `Set` or a `List` via `Collection`. A result that is checked against a given collection is unknown when either is open, unless the known elements already tell them apart. `subset` is non-strict (`containsAll`, so a set is a subset of itself); `properSubset` also needs the sets to differ, and is unknown when only the unlisted elements of an open set could tell (`{1,2}` in `{1,2,..}`). With an unbound result, `elementOf` enumerates a set's members and `index` enumerates one index fact per occurrence (so a duplicated list element yields several solutions); `firstIndex`/`lastIndex` give only the first/last occurrence. `set` computes only forward (list, index and element known, the list closed) and never splits a given result. An index outside the list is not checked: the `IndexOutOfBoundsException` is reported as an error on the query. When the operands needed to compute a result are unbound — or a collection itself is unbound — the method returns `unknown()` (e.g. `|s| = 4` for a free `s` gives `[..][..]`). The four lambda-based methods call `Lambda.test`/`Lambda.apply` once per element (`sort` uses `test` as the comparator, treating elements where neither precedes the other as equal) and return the lambda's incomplete result if any evaluation could not be decided. See [`packages/collections.md`](../packages/collections.md#operations).

---

## `org.modelingvalue.nelumbo.datetime`

### `NDate`, `NTime`, `NDateTime`, `NPeriod`

- Back: the `Date`, `Time`, `DateTime`, and `Period` literals
- Role: constant
- Values: `LocalDate`, `LocalTime`, `LocalDateTime`, and `IsoDuration` respectively
- Notes: each parses its connected-token (`<[> … <]>`) literal at construction time. Invalid input (`2024-13-08`, the period `P1D1Y`) is rejected with a `ParseException` carrying `file:line:col`, so it surfaces during parsing rather than as a query falsehood. `NDateTime` builds a zone-less `LocalDateTime`. `NPeriod` normalizes the time part on build (`P1YT90M` → `P1YT1H30M`).

### `IsoDuration`

- Backs: the value behind every `Period` (a `record(Period, Duration)`); not itself `@`-bound
- Role: value record
- Notes: pairs a calendar `java.time.Period` (Y/M/W/D) with an exact `Duration` (H/M/S). Equality is **field-based** (`P1M != P30D`, the correct ISO 8601 semantics); `plus`/`minus`/`multipliedBy` operate componentwise; `toString` renders the canonical `P…T…` form.

### `Add`

- Backs: `datetime_add` / `date_add` / `time_add` (via an `infer` override) **and** `period_add` (a `@NelumboMethod`) — all *(private)*, one class for all four
- Role: three-arg functional relation
- Strategy: the canonical relational shape applied to instants. With the two inputs bound it computes the third; with the sum and the duration bound it subtracts; with both instants bound it returns the duration *between* them. `date_add` only accepts a duration whose time part is zero and `time_add` one whose calendar part is zero (otherwise `unknown()`); `DateTime` accepts both. The `period_add` method adds two `IsoDuration`s, reversible — `a + b = c` binds whichever of the three is open via `plus`/`minus`.
- This class is the example of *mixing both styles*: the `datetime_add` / `date_add` / `time_add` functors share a single `infer` override (the body branches on the runtime instant type), while `period_add` is a standalone `@NelumboMethod` on the same class.

### `Multiply`

- Backs: `period_multiply` *(private)*, a `@NelumboMethod`
- Role: three-arg functional relation
- Strategy: scales an `IsoDuration` by an `Integer` (`P1D * 3 = P3D`).

### `GreaterThan`

- Backs: `>` on `DateTime`, `Date`, `Time`, and `Period`
- Role: comparison predicate
- Strategy: when both sides are bound, compares and returns `factCC()`/`falsehoodCC()`; with one side open it records the open falsehood via `set(i, …).falsehoodsII()`, mirroring the integer comparison. `Period` is compared by a **nominal** magnitude (months = 30 days, years = 365), an explicit convention because `P1M` vs `P30D` has no exact ordering.

---

## Cross-reference — by `.nl` binding site

This table lets you go from a line in an `.nl` file to the Java class that implements it.

| `.nl` file | Pattern | `@` binding |
|---|---|---|
| `lang.nl` | `Namespace ::= ...` and `RootNamespace ::= { ... }` | `nelumbo.lang.Namespace` |
| `lang.nl` | `Pattern ::= <NAME> \| <STRING> \| <OPERATOR> \| ...` (literal tokens) | `nelumbo.patterns.TokenTextPattern` |
| `lang.nl` | `Pattern ::= <(> ... <\|> ... <)>` | `nelumbo.patterns.AlternationPattern` |
| `lang.nl` | `Pattern ::= <(> ... <,> ... <)+/*>` | `nelumbo.patterns.RepetitionPattern` |
| `lang.nl` | `Pattern ::= <(> ... <)?>` | `nelumbo.patterns.OptionalPattern` |
| `lang.nl` | `Pattern ::= <LEFT> ... <RIGHT>` | `nelumbo.patterns.SequencePattern` |
| `lang.nl` | `Pattern ::= "<" (vis/hid)? (one)? <Type> (#N)? ">"` | `nelumbo.patterns.NodeTypePattern` |
| `lang.nl` | `Root ::= "import" ...` | `nelumbo.lang.Import` |
| `lang.nl` | `Root ::= <Root> ::> <RootNamespace>` | `nelumbo.lang.Transform` |
| `lang.nl` | `Root ::= (hidden)? <Type> <NAME>, ...` | `nelumbo.lang.Variable` |
| `lang.nl` | `Root ::= <NAME> ... :: <Type>, ...` | `nelumbo.lang.Type` |
| `lang.nl` | `Root ::= (private)? <Type> ::= <Pattern>+, ...` | `nelumbo.lang.Functor` |
| `lang.nl` | `P ::= (<P>)` (generic parenthesisation) | `nelumbo.lang.Parenthesized` |
| `logic.nl` | `true`, `false`, `unknown` | `NBoolean` |
| `logic.nl` | `!<Boolean>` | `Not` |
| `logic.nl` | `<Boolean> & <Boolean>` | `And` |
| `logic.nl` | `<Boolean> \| <Boolean>` | `Or` |
| `logic.nl` | `LambdaN<…> ::= [<{Variable,A1}>,…](<R#0>)` (N = 1…6) | `Lambda` |
| `logic.nl` | `E<Lambda<Boolean>>` | `ExistentialQuantifier` |
| `logic.nl` | `A<Lambda<Boolean>>` | `UniversalQuantifier` |
| `logic.nl` | `<one Object> = <one Object>` | `NIs` |
| `logic.nl` | `eq(<Literal>,<Literal>)` *(private)* | `Equal` |
| `logic.nl` | `Root ::= "fact" ...` | `nelumbo.logic.Fact` |
| `logic.nl` | `Root ::= <Boolean> "<=>" ...` | `nelumbo.logic.Rule` |
| `logic.nl` | `Root ::= <Boolean> ? (Binding Binding)?` | `nelumbo.logic.Query` |
| `integers.nl` | `<(> - <)?> <[> <NUMBER> <(> "#" ... <)?> <]>` | `NInteger` |
| `integers.nl` | `add(<Integer>,<Integer>,<Integer>)` *(private)* | `integers.Integers` (`add`) |
| `integers.nl` | `mult(<Integer>,<Integer>,<Integer>)` *(private)* | `integers.Integers` (`mult`) |
| `integers.nl` | `gt(<Integer>,<Integer>)` *(private)* | `integers.Integers` (`gt`) |
| `rationals.nl` | `<(> - <)?> <[> <NUMBER> . <NUMBER> <]>` | `rationals.Rational` |
| `rationals.nl` | `add(<Rational>,<Rational>,<Rational>)` *(private)* | `rationals.Rationals` (`add`) |
| `rationals.nl` | `mult(<Rational>,<Rational>,<Rational>)` *(private)* | `rationals.Rationals` (`mult`) |
| `rationals.nl` | `gt(<Rational>,<Rational>)` *(private)* | `rationals.Rationals` (`gt`) |
| `rationals.nl` | `iir(<Integer>,<Integer>,<Rational>)` *(private)* | `rationals.Rationals` (`iir`) |
| `strings.nl` | `<STRING>` | `NString` |
| `strings.nl` | `string_concat(<String>,<String>,<String>)` *(private)* | `strings.Strings` (`string_concat`) |
| `strings.nl` | `string_length(<String>,<Integer>)` *(private)* | `strings.Strings` (`string_length`) |
| `strings.nl` | `integer_string(<Integer>,<String>)` *(private)* | `strings.Strings` (`integer_string`) |
| `collections.nl` | `Set<E> ::= { ... }` | `NSet` |
| `collections.nl` | `build(<Lambda1<E,Boolean>>,<Set<E>>)` *(private)* | `BuildSet` |
| `collections.nl` | `setFilter`, `listFilter`, `map`, `sort` *(private)* | `Collections` |
| `collections.nl` | `List<E> ::= [ ... ]` | `NList` |
| `datetime.nl` | `Date ::= <[> <NUMBER> - <NUMBER> - <NUMBER> <]>` | `datetime.NDate` |
| `datetime.nl` | `Time ::= <[> <NUMBER> : <NUMBER> ... <]>` | `datetime.NTime` |
| `datetime.nl` | `DateTime ::= <[> <Date> T <Time> <]>` | `datetime.NDateTime` |
| `datetime.nl` | `Period ::= <[> P ... <]>` | `datetime.NPeriod` |
| `datetime.nl` | `datetime_add/date_add/time_add(...)` *(private)* | `datetime.Add` (`infer`) |
| `datetime.nl` | `period_add(<Period>,<Period>,<Period>)` *(private)* | `datetime.Add` (`period_add`) |
| `datetime.nl` | `period_multiply(<Period>,<Integer>,<Period>)` *(private)* | `datetime.Multiply` (`period_multiply`) |
| `datetime.nl` | `<DateTime\|Date\|Time\|Period> > <...>` | `datetime.GreaterThan` |

The natives back roughly twice as many language-level patterns once you count the Nelumbo-defined derivations (`<`, `<=`, `>=`, `-` unary, `-` binary, `/`, `|x|`, `->`, `<->`, `!=`, `str`, `int`, `len`, `r`).

---

## What is *not* native

A few constructs that might look like they should be native are actually pure Nelumbo definitions:

- `->` and `<->` — defined in `logic.nl` as rewrites using `!`, `|`, and `&`.
- `!=` — defined in `logic.nl` as `!(a = b)`.
- `<`, `<=`, `>=` on integers and rationals — defined in the respective modules as rewrites using `>` and `=`.
- `-` (binary subtraction) — defined as `a - b = c <=> add(c, b, a)`.
- `-` (unary) — defined as `-a = b <=> 0 - a = b`.
- `/` — defined as `a / b = c <=> mult(c, b, a)`.
- `|x|` — defined via a two-clause rule with mutually exclusive guards.
- `str`, `int`, `len`, `r(...)` — surface wrappers around the underlying string and rational primitives.

Looking at the stdlib with this lens — **what is native and what is not** — is one of the best ways to understand Nelumbo's design philosophy. The Java surface is deliberately minimal; the rest is the meta-language at work.

---

## See also

- [`native-api.md`](native-api.md) — the API surface: `infer`, `InferResult`, the helper methods, the completeness-flag convention
- [`../guides/native-cookbook.md`](../../guides/native-cookbook.md) — hands-on recipes for writing new natives
- [`../explanation/architecture.md`](../../explanation/architecture.md) — why the Java/Nelumbo split is drawn where it is
- [`stdlib/`](../stdlib/) — per-module reference for what each stdlib module exports
