// Regression test (fixed 2026-12-03; was bugs/nested-generic-struct-expression-equality.nl)
// Equality of these closed nested generic structs is independent of result and inner-only warm-up.
import nelumbo.integers

Type T
Box<T>           :: Object
struct Box<T>    ::= box(<T>)
Crate<T>         :: Object
struct Crate<T>  ::= crate(<T>)
Inner            :: Object
struct Inner     ::= inner(<Integer>)
Outer            :: Object
struct Outer     ::= outer(<Inner>)

Box<Box<Integer>> b

box(box(1+2))=box(box(3))         ? [()][]
box(box(1+2))=box(box(4))         ? [][()]

box(1+2)=box(3)                   ? [()][]
outer(inner(1+2))=outer(inner(3)) ? [()][]
box(box(1+2))=b                   ? [(b=box(box(3)))][..]
box(box(1+2))=box(box(3))         ? [()][]

box(1+2)=box(3)                   ? [()][]
box(box(1+2))=box(box(3))         ? [()][]

crate(box(1+2))=crate(box(3))     ? [()][]
crate(box(1+2))=crate(box(4))     ? [][()]

box(box(3))=box(box(1+2))               ? [()][]
box(box(1+2))=box(box(1+2))             ? [()][]
box(box(1+2))!=box(box(3))              ? [][()]
box(box(1+2))!=box(box(4))              ? [()][]

crate(box(3))=crate(box(1+2))           ? [()][]
crate(box(1+2))!=crate(box(3))          ? [][()]

box(box(box(1+2)))=box(box(box(3)))     ? [()][]
box(box(box(3)))=box(box(box(1+2)))     ? [()][]
box(box(box(1+2)))=box(box(box(1+2)))   ? [()][]
box(box(box(1+2)))=box(box(box(4)))     ? [][()]
box(box(box(1+2)))!=box(box(box(3)))    ? [][()]
box(box(box(1+2)))!=box(box(box(4)))    ? [()][]
