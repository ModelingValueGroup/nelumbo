// Regression test (fixed 2026-12-03; was bugs/nested-argument-variable-not-navigated.nl)
// Nested variables match fact literals through the same bindings as an explicit decomposition.
// Repeated variables reject unequal siblings; one shared variable can use the original-fact fallback.
import nelumbo.integers

Person     :: Object
Box        :: Object
Pair       :: Object
Nest       :: Object
Boolean    ::= owns(<Person>,<Box>)
Boolean    ::= holds(<Person>,<Pair>)
Boolean    ::= wraps(<Nest>,<Nest>)
Boolean    ::= fits(<Nest>,<one Nest>)
Boolean    ::= stores(<Person>,<one Pair>)
struct Box ::= box(<Integer>)
struct Pair ::= pair(<Box>,<Box>)
struct Nest ::= nest(<Nest>)
Nest       ::= unit
Person     ::= Piet
Person     ::= Jan

Integer n, m
Person  p
Box     b
Pair    v
Nest    x

fact owns(Piet, box(1))
fact owns(Jan, box(2))
fact holds(Piet, pair(box(1),box(2)))
fact holds(Piet, pair(box(3),box(4)))
fact holds(Piet, pair(box(5),box(5)))
fact wraps(unit, nest(unit))
fact fits(unit, nest(unit))
fact stores(Piet, pair(box(1),box(2)))

owns(Piet,box(n))                       ? [(n=1),..][..]
E[b](owns(Piet,b) & b=box(n))           ? [(n=1),..][..]
owns(Piet,box(2))                       ? [..][..]
E[b](owns(Piet,b) & b=box(2))           ? [..][..]
owns(Jan,box(1))                        ? [..][..]
holds(Piet,pair(box(n),box(2)))         ? [(n=1),..][..]
E[v](holds(Piet,v) & v=pair(box(n),box(2))) ? [(n=1),..][..]
holds(Piet,pair(box(1),box(m)))         ? [(m=2),..][..]
holds(Piet,pair(box(1),box(4)))         ? [..][..]
E[n](owns(Piet,box(n)))                 ? [()][]
wraps(x,nest(x))                        ? [(x=unit),..][..]
E[x](wraps(x,nest(x)))                  ? [()][]
fits(x,nest(x))                         ? [(x=unit)][..]
holds(Piet,pair(box(n),box(n)))         ? [(n=5),..][..]
holds(Piet,pair(box(n),box(4)))         ? [(n=3),..][..]
holds(Piet,pair(box(6),box(6)))         ? [..][..]
stores(Piet,pair(box(n),box(2)))        ? [(n=1)][..]
E[v](stores(Piet,v) & v=pair(box(n),box(2))) ? [(n=1)][..]
stores(Piet,v)                          ? [(v=pair(box(1),box(2)))][..]
stores(Piet,pair(box(9),box(2)))        ? [][()]
E[p](owns(p,box(n)))                    ? [..][..]
