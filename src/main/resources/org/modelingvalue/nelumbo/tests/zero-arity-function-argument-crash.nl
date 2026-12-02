// Regression test (fixed 2026-12-02; was bugs/zero-arity-function-argument-crash.nl).
// A 0-arity function passed directly as an argument is evaluated before the native
// call, equivalent to binding it first through E[l](lst=l & second(l)=x).
import nelumbo.collections

List<Integer> ::= lst
Integer       ::= second(<List<Integer>>)

List<Integer> l
Integer       x

lst         == [1,2,3]
second(l)=x <=> at 1 in l = x

second(lst) ? [(2)][..]
E[l](lst=l & second(l)=x) ? [(x=2)][..]
