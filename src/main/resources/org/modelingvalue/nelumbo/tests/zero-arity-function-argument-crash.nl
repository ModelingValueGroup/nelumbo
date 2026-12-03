// Regression test (fixed 2026-12-02; was bugs/zero-arity-function-argument-crash.nl).
// A 0-arity function passed directly as a native argument is evaluated before the
// native call, including natives whose reflected parameter is Node itself.
import nelumbo.collections

Integer       ::= five, otherFive, loopFiveA, loopFiveB
Set<Integer>  ::= ks
List<Integer> ::= lst, fl
Integer       ::= second(<List<Integer>>)

List<Integer> l
Integer       n, x

five == otherFive
otherFive == 5
loopFiveA == loopFiveB
loopFiveB == loopFiveA
ks   == {5}
lst  == [1,2,3]
fl   == [5,6]
second(l)=x <=> at 1 in l = x

second(lst) ? [(2)][..]
E[l](lst=l & second(l)=x) ? [(x=2)][..]
first in fl ? [(5)][..]
five in ks ? [()][]
first in fl = five ? [()][]
E[n](five=n & n in ks) ? [()][]
// Plain literals without a value rule keep their ordinary native behavior.
5 in {5} ? [()][]
first in [5,6] ? [(5)][..]
first in [5,6] = 5 ? [()][]

// A value may itself be another 0-arity literal with a value rule. Follow that chain,
// and let the existing cycle handling stop a cyclic chain without inventing falsehood.
five in ks ? [()][]
first in fl = five ? [()][]
loopFiveA in ks ? [..][..]
