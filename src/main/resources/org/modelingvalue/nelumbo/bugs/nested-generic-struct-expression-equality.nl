// Bug: equality between generic structs nested two levels deep, with an expression inside, is
// wrong: `box(box(1+2))=box(box(3))` is false (true when `box(box(1+2))=b` was asked before it),
// the same with the sides swapped and `box(box(1+2))!=box(box(3))` are unknown. One level deep
// (`box(1+2)=box(3)`), a result variable (`box(box(1+2))=b`) and non-generic structs
// (`outer(inner(1+2))=outer(inner(3))`) are correct.
import nelumbo.integers

Type T
Box<T>           :: Object
struct Box<T>    ::= box(<T>)
Inner            :: Object
struct Inner     ::= inner(<Integer>)
Outer            :: Object
struct Outer     ::= outer(<Inner>)

Box<Box<Integer>> b

box(box(1+2))=box(box(3))         ? [()][]
box(box(3))=box(box(1+2))         ? [()][]
box(box(1+2))=box(box(1+2))       ? [()][]
box(box(1+2))=box(box(4))         ? [][()]
box(box(1+2))!=box(box(3))        ? [][()]
box(box(1+2))!=box(box(4))        ? [()][]

box(1+2)=box(3)                   ? [()][]
outer(inner(1+2))=outer(inner(3)) ? [()][]
box(box(1+2))=b                   ? [(b=box(box(3)))][..]
