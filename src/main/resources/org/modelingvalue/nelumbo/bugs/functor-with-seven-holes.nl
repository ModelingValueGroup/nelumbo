// Bug: a functor with more than 6 type holes cannot be declared: "Exception during
// construction", and every use of it is a parse error. With 6 holes, or with holes that take
// only literals (<{Integer,Literal}>), it works.
import nelumbo.integers

Boolean ::= row(<Integer>,<Integer>,<Integer>,<Integer>,<Integer>,<Integer>,<Integer>)

Integer n

fact row(1,2,3,4,5,6,7)

row(1,2,3,4,5,6,7) ? [()][]
row(1,2,3,4,5,6,n) ? [(n=7),..][..]
